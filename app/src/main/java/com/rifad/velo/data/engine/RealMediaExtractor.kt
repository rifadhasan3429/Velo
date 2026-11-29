package com.rifad.velo.data.engine

import android.content.Context
import com.rifad.velo.domain.model.AudioContainer
import com.rifad.velo.domain.model.AudioFormatOption
import com.rifad.velo.domain.model.MediaMetadata
import com.rifad.velo.domain.model.PlaylistEntry
import com.rifad.velo.domain.model.VideoContainer
import com.rifad.velo.domain.model.VideoFormatOption
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import java.util.UUID
class RealMediaExtractor(
    private val context: Context,
    private val pipedFallback: PipedFallbackExtractor = PipedFallbackExtractor()
) {
    // Smart multi-client fallback chain to bypass bot/403 blocks without login
    private val playerClientChain = listOf(
        "android_vr",
        "ios",
        "tv_embedded",
        "mweb"
    )

    suspend fun extract(url: String): Result<MediaMetadata> = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid media URL."))
        }

        val initResult = VeloEngineInitializer.ensureInitialized(context)
        if (initResult.isFailure) {
            return@withContext pipedFallback.fetchFromPiped(cleanUrl)
        }

        val isYouTube = cleanUrl.contains("youtu", ignoreCase = true)
        var lastError: Throwable? = null

        val clientsToTry = if (isYouTube) playerClientChain else listOf("")

        for (client in clientsToTry) {
            val attempt = runCatching {
                runYtDlpJsonDump(cleanUrl, client)
            }
            if (attempt.isSuccess) {
                return@withContext attempt
            } else {
                lastError = attempt.exceptionOrNull()
            }
        }

        // Emergency fallback to open-source Piped API if YouTube blocks all clients
        if (isYouTube) {
            val emergency = pipedFallback.fetchFromPiped(cleanUrl)
            if (emergency.isSuccess) return@withContext emergency
        }

        Result.failure(
            lastError ?: IllegalStateException("Unable to extract media metadata. Check link or network.")
        )
    }
    private fun runYtDlpJsonDump(url: String, playerClient: String): MediaMetadata {
        val request = YoutubeDLRequest(url).apply {
            addOption("--dump-single-json")
            addOption("--no-warnings")
            addOption("--skip-download")
            addOption("--no-check-certificates")
            addOption("--flat-playlist")
            addOption("--socket-timeout", "10")

            val cookieFile = File(context.filesDir, "cookies.txt")
            if (cookieFile.exists() && cookieFile.length() > 0L) {
                addOption("--cookies", cookieFile.absolutePath)
            } else if (playerClient.isNotBlank()) {
                addOption("--extractor-args", "youtube:player_client=$playerClient")
            }
        }

        val response = YoutubeDL.getInstance().execute(request)
        val rawJson = response.out.trim()
        if (rawJson.isBlank()) {
            throw IllegalStateException("Empty metadata response from extractor.")
        }

        val json = JSONObject(rawJson)
        return parseMetadataJson(url, json)
    }
    private fun parseMetadataJson(sourceUrl: String, json: JSONObject): MediaMetadata {
        val id = json.optString("id", UUID.randomUUID().toString())
        val title = json.optString("title", "Untitled Media").ifBlank { "Untitled Media" }
        val uploader = json.optString("uploader", json.optString("channel", "Unknown Creator"))
        val durationSec = json.optLong("duration", 0L)
        val thumbnail = json.optString("thumbnail", "")
        val extractorKey = json.optString("extractor_key", "Universal")
        val type = json.optString("_type", "video")

        val entriesArray = json.optJSONArray("entries")
        val isPlaylist = type.equals("playlist", ignoreCase = true) ||
            (entriesArray != null && entriesArray.length() > 1)

        val playlistEntries = if (isPlaylist && entriesArray != null) {
            parsePlaylistEntries(entriesArray, sourceUrl)
        } else {
            emptyList()
        }

        val formatsArray = json.optJSONArray("formats")
        val videoOptions = buildVideoOptions(formatsArray, durationSec)
        val audioOptions = buildAudioOptions(durationSec)

        return MediaMetadata(
            id = id,
            sourceUrl = sourceUrl,
            title = title,
            uploader = uploader,
            durationSeconds = durationSec,
            durationFormatted = formatDuration(durationSec),
            thumbnailUrl = thumbnail,
            platformName = extractorKey,
            isPlaylist = isPlaylist,
            videoFormats = videoOptions,
            audioFormats = audioOptions,
            playlistEntries = playlistEntries
        )
    }
    private fun parsePlaylistEntries(entries: JSONArray, fallbackUrl: String): List<PlaylistEntry> {
        val list = mutableListOf<PlaylistEntry>()
        val maxItems = entries.length().coerceAtMost(150)
        for (i in 0 until maxItems) {
            val item = entries.optJSONObject(i) ?: continue
            val entryId = item.optString("id", "item_$i")
            val entryTitle = item.optString("title", "Track ${i + 1}")
            val entryUrl = item.optString("url", item.optString("webpage_url", fallbackUrl))
            val entryDur = item.optLong("duration", 0L)
            val entryThumb = item.optString("thumbnail", "")

            list.add(
                PlaylistEntry(
                    id = entryId,
                    index = i + 1,
                    title = entryTitle,
                    durationFormatted = formatDuration(entryDur),
                    url = entryUrl,
                    thumbnailUrl = entryThumb,
                    isSelected = true
                )
            )
        }
        return list
    }
    private fun buildVideoOptions(formats: JSONArray?, durationSec: Long): List<VideoFormatOption> {
        val safeDuration = if (durationSec > 0) durationSec else 180L
        val detectedHeights = mutableMapOf<Int, Pair<Int, Double>>() // height -> (fps, sizeMb)

        if (formats != null) {
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val vcodec = f.optString("vcodec", "none")
                if (vcodec == "none" || vcodec.isBlank()) continue

                val height = f.optInt("height", 0)
                if (height < 144) continue

                val fps = f.optInt("fps", 30).coerceAtLeast(24)
                val filesize = f.optLong("filesize", f.optLong("filesize_approx", 0L))
                val sizeMb = if (filesize > 0L) filesize / (1024.0 * 1024.0) else estimateVideoMb(height, safeDuration)

                val existing = detectedHeights[height]
                if (existing == null || fps > existing.first) {
                    detectedHeights[height] = fps to sizeMb
                }
            }
        }

        val results = mutableListOf<VideoFormatOption>()

        // Always include Legacy / Keypad / Low-Bitrate presets at the top
        results.add(
            VideoFormatOption(
                formatId = "bestvideo[height<=144]+bestaudio/worst",
                resolutionLabel = "144p",
                height = 144,
                fps = 24,
                codec = "H.263",
                container = VideoContainer.THREE_GP,
                estimatedSizeMb = estimateVideoMb(144, safeDuration),
                isButtonPhonePreset = true
            )
        )
        results.add(
            VideoFormatOption(
                formatId = "bestvideo[height<=240]+bestaudio/worst",
                resolutionLabel = "240p",
                height = 240,
                fps = 24,
                codec = "MPEG-4",
                container = VideoContainer.AVI,
                estimatedSizeMb = estimateVideoMb(240, safeDuration),
                isButtonPhonePreset = true
            )
        )

        val standardResolutions = listOf(360, 480, 720, 1080, 1440, 2160, 4320)
        val availableHeights = if (detectedHeights.isNotEmpty()) {
            detectedHeights.keys.sorted()
        } else {
            listOf(360, 480, 720, 1080)
        }

        for (h in availableHeights) {
            if (h <= 240) continue
            val (fps, sizeMb) = detectedHeights[h] ?: (30 to estimateVideoMb(h, safeDuration))
            val label = when {
                h >= 4320 -> "8K HDR"
                h >= 2160 -> "4K UHD"
                h >= 1440 -> "2K QHD"
                h >= 1080 -> "1080p FHD"
                h >= 720 -> "720p HD"
                else -> "${h}p"
            }
            val container = if (h >= 2160) VideoContainer.MKV else VideoContainer.MP4
            val codec = if (h >= 1440) "VP9/AV1" else "H.264"

            results.add(
                VideoFormatOption(
                    formatId = "bestvideo[height<=$h]+bestaudio/best[height<=$h]",
                    resolutionLabel = label,
                    height = h,
                    fps = fps,
                    codec = codec,
                    container = container,
                    estimatedSizeMb = sizeMb,
                    isButtonPhonePreset = false
                )
            )
        }

        if (results.size <= 2) {
            for (h in standardResolutions.take(4)) {
                results.add(
                    VideoFormatOption(
                        formatId = "bestvideo[height<=$h]+bestaudio/best[height<=$h]",
                        resolutionLabel = "${h}p",
                        height = h,
                        fps = 30,
                        codec = "H.264",
                        container = VideoContainer.MP4,
                        estimatedSizeMb = estimateVideoMb(h, safeDuration)
                    )
                )
            }
        }

        return results.distinctBy { it.resolutionLabel }
    }
    private fun buildAudioOptions(durationSec: Long): List<AudioFormatOption> {
        val safeDuration = if (durationSec > 0) durationSec else 180L
        fun calcMb(kbps: Int): Double = ((kbps * 1000.0 / 8.0) * safeDuration) / (1024.0 * 1024.0)

        return listOf(
            AudioFormatOption(
                formatId = "bestaudio/best",
                bitrateKbps = 32,
                label = "32kbps • Speaker & Keypad",
                container = AudioContainer.MP3,
                estimatedSizeMb = calcMb(32),
                isButtonPhoneMode = true
            ),
            AudioFormatOption(
                formatId = "bestaudio/best",
                bitrateKbps = 24,
                label = "24kbps • Low-Bitrate Voice",
                container = AudioContainer.MP3,
                estimatedSizeMb = calcMb(24),
                isButtonPhoneMode = true
            ),
            AudioFormatOption(
                formatId = "bestaudio/best",
                bitrateKbps = 16,
                label = "16kbps • Ultra Data Saver",
                container = AudioContainer.MP3,
                estimatedSizeMb = calcMb(16),
                isButtonPhoneMode = true
            ),
            AudioFormatOption(
                formatId = "bestaudio/best",
                bitrateKbps = 64,
                label = "64kbps • Clear Voice",
                container = AudioContainer.MP3,
                estimatedSizeMb = calcMb(64)
            ),
            AudioFormatOption(
                formatId = "bestaudio/best",
                bitrateKbps = 128,
                label = "128kbps • Standard MP3",
                container = AudioContainer.MP3,
                estimatedSizeMb = calcMb(128)
            ),
            AudioFormatOption(
                formatId = "bestaudio/best",
                bitrateKbps = 192,
                label = "192kbps • High AAC",
                container = AudioContainer.M4A,
                estimatedSizeMb = calcMb(192)
            ),
            AudioFormatOption(
                formatId = "bestaudio/best",
                bitrateKbps = 320,
                label = "320kbps • Extreme MP3",
                container = AudioContainer.MP3,
                estimatedSizeMb = calcMb(320)
            ),
            AudioFormatOption(
                formatId = "bestaudio/best",
                bitrateKbps = 1411,
                label = "Lossless • Studio FLAC",
                container = AudioContainer.FLAC,
                estimatedSizeMb = calcMb(950)
            )
        )
    }
    private fun estimateVideoMb(height: Int, durationSec: Long): Double {
        val approxBitrateKbps = when {
            height <= 144 -> 110
            height <= 240 -> 240
            height <= 360 -> 550
            height <= 480 -> 950
            height <= 720 -> 2200
            height <= 1080 -> 4500
            height <= 1440 -> 9000
            height <= 2160 -> 18000
            else -> 35000
        }
        return ((approxBitrateKbps * 1000.0 / 8.0) * durationSec) / (1024.0 * 1024.0)
    }

    private fun formatDuration(totalSeconds: Long): String {
        if (totalSeconds <= 0L) return "Live / Stream"
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }
}
