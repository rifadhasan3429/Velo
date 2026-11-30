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
import kotlin.math.roundToInt

class RealMediaExtractor(
    private val context: Context,
    private val innerTubeExtractor: InnerTubeYouTubeExtractor = InnerTubeYouTubeExtractor(),
    private val directSocialExtractor: DirectSocialExtractor = DirectSocialExtractor(),
    private val pipedFallback: PipedFallbackExtractor = PipedFallbackExtractor()
) {
    suspend fun extract(url: String): Result<MediaMetadata> = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid media URL."))
        }

        if (innerTubeExtractor.isYouTubeUrl(cleanUrl) && !cleanUrl.contains("list=", ignoreCase = true)) {
            val fastYt = innerTubeExtractor.extractUltraFast(cleanUrl)
            if (fastYt.isSuccess) {
                return@withContext fastYt
            }
        }

        if (directSocialExtractor.isSocialDirectSupported(cleanUrl)) {
            val fastSocial = directSocialExtractor.extractFast(cleanUrl)
            if (fastSocial.isSuccess) {
                return@withContext fastSocial
            }
        }

        val initResult = VeloEngineInitializer.ensureInitialized(context)
        if (initResult.isFailure) {
            val initErr = initResult.exceptionOrNull()?.message ?: "Engine init error"
            return@withContext Result.failure(IllegalStateException("Engine Init: $initErr"))
        }

        val isYouTube = cleanUrl.contains("youtu", ignoreCase = true)

        val primaryAttempt = runCatching {
            runYtDlpJsonDump(cleanUrl, if (isYouTube) "tv_embedded" else "")
        }
        if (primaryAttempt.isSuccess) {
            return@withContext primaryAttempt
        }

        if (isYouTube) {
            val fallbackAttempt = runCatching {
                runYtDlpJsonDump(cleanUrl, "ios")
            }
            if (fallbackAttempt.isSuccess) {
                return@withContext fallbackAttempt
            }

            val emergency = pipedFallback.fetchFromPiped(cleanUrl)
            if (emergency.isSuccess) return@withContext emergency
        }

        Result.failure(
            primaryAttempt.exceptionOrNull()
                ?: IllegalStateException("Unable to extract media metadata.")
        )
    }
    private fun runYtDlpJsonDump(url: String, playerClient: String): MediaMetadata {
        val request = YoutubeDLRequest(url).apply {
            addOption("--dump-single-json")
            addOption("--ignore-no-formats-error")
            addOption("--no-warnings")
            addOption("--skip-download")
            addOption("--no-check-certificates")
            addOption("--flat-playlist")
            addOption("--socket-timeout", "6")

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
        val audioOptions = buildAudioOptions(formatsArray, durationSec)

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
        val detectedHeights = mutableMapOf<Int, Triple<Int, Double, String?>>()
        var lowestMuxedUrl: String? = null

        if (formats != null) {
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val vcodec = f.optString("vcodec", "none")
                if (vcodec == "none" || vcodec.isBlank()) continue

                val acodec = f.optString("acodec", "none")
                val hasAudio = acodec != "none" && acodec.isNotBlank()
                val rawUrl = f.optString("url", "").takeIf { it.startsWith("http") }

                val height = f.optInt("height", 0)
                if (height < 144) continue

                if (hasAudio && rawUrl != null && lowestMuxedUrl == null) {
                    lowestMuxedUrl = rawUrl
                }

                val fps = f.optDouble("fps", 30.0).roundToInt().coerceAtLeast(24)
                val filesize = f.optLong("filesize", f.optLong("filesize_approx", 0L))
                val sizeMb = if (filesize > 0L) filesize / (1024.0 * 1024.0) else estimateVideoMb(height, safeDuration)

                val existing = detectedHeights[height]
                val muxedUrl = if (hasAudio) rawUrl else existing?.third
                if (existing == null || fps > existing.first || (muxedUrl != null && existing.third == null)) {
                    detectedHeights[height] = Triple(fps, sizeMb, muxedUrl)
                }
            }
        }

        val results = mutableListOf<VideoFormatOption>()

        results.add(
            VideoFormatOption(
                formatId = "vid_144",
                resolutionLabel = "144p",
                height = 144,
                fps = 24,
                codec = "H.263",
                container = VideoContainer.THREE_GP,
                estimatedSizeMb = estimateVideoMb(144, safeDuration),
                isButtonPhonePreset = true,
                directStreamUrl = lowestMuxedUrl
            )
        )
        results.add(
            VideoFormatOption(
                formatId = "vid_240",
                resolutionLabel = "240p",
                height = 240,
                fps = 24,
                codec = "MPEG-4",
                container = VideoContainer.AVI,
                estimatedSizeMb = estimateVideoMb(240, safeDuration),
                isButtonPhonePreset = true,
                directStreamUrl = lowestMuxedUrl
            )
        )

        val availableHeights = if (detectedHeights.isNotEmpty()) {
            detectedHeights.keys.sorted()
        } else {
            listOf(360, 480, 720, 1080)
        }

        for (h in availableHeights) {
            if (h <= 240) continue
            val (fps, sizeMb, muxedUrl) = detectedHeights[h] ?: Triple(30, estimateVideoMb(h, safeDuration), null)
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
                    formatId = "vid_$h",
                    resolutionLabel = label,
                    height = h,
                    fps = fps,
                    codec = codec,
                    container = container,
                    estimatedSizeMb = sizeMb,
                    isButtonPhonePreset = false,
                    directStreamUrl = muxedUrl
                )
            )
        }

        return results.distinctBy { it.resolutionLabel }
    }
    private fun buildAudioOptions(formats: JSONArray?, durationSec: Long): List<AudioFormatOption> {
        val safeDuration = if (durationSec > 0) durationSec else 180L
        fun calcMb(kbps: Int): Double = ((kbps * 1000.0 / 8.0) * safeDuration) / (1024.0 * 1024.0)

        var bestDirectAudioUrl: String? = null
        if (formats != null) {
            for (i in 0 until formats.length()) {
                val f = formats.optJSONObject(i) ?: continue
                val vcodec = f.optString("vcodec", "none")
                val acodec = f.optString("acodec", "none")
                val rawUrl = f.optString("url", "")
                if ((vcodec == "none" || vcodec.isBlank()) && acodec != "none" && rawUrl.startsWith("http")) {
                    bestDirectAudioUrl = rawUrl
                    break
                }
            }
            if (bestDirectAudioUrl == null) {
                for (i in 0 until formats.length()) {
                    val f = formats.optJSONObject(i) ?: continue
                    val acodec = f.optString("acodec", "none")
                    val rawUrl = f.optString("url", "")
                    if (acodec != "none" && rawUrl.startsWith("http")) {
                        bestDirectAudioUrl = rawUrl
                        break
                    }
                }
            }
        }

        return listOf(
            AudioFormatOption("aud_32", 32, "32kbps • Speaker & Keypad", AudioContainer.MP3, calcMb(32), isButtonPhoneMode = true, directStreamUrl = bestDirectAudioUrl),
            AudioFormatOption("aud_24", 24, "24kbps • Low-Bitrate Voice", AudioContainer.MP3, calcMb(24), isButtonPhoneMode = true, directStreamUrl = bestDirectAudioUrl),
            AudioFormatOption("aud_16", 16, "16kbps • Ultra Data Saver", AudioContainer.MP3, calcMb(16), isButtonPhoneMode = true, directStreamUrl = bestDirectAudioUrl),
            AudioFormatOption("aud_64", 64, "64kbps • Clear Voice", AudioContainer.MP3, calcMb(64), directStreamUrl = bestDirectAudioUrl),
            AudioFormatOption("aud_128", 128, "128kbps • Standard MP3", AudioContainer.MP3, calcMb(128), directStreamUrl = bestDirectAudioUrl),
            AudioFormatOption("aud_192", 192, "192kbps • High AAC", AudioContainer.M4A, calcMb(192), directStreamUrl = bestDirectAudioUrl),
            AudioFormatOption("aud_320", 320, "320kbps • Extreme MP3", AudioContainer.MP3, calcMb(320), directStreamUrl = bestDirectAudioUrl),
            AudioFormatOption("aud_flac", 1411, "Lossless • Studio FLAC", AudioContainer.FLAC, calcMb(950), directStreamUrl = bestDirectAudioUrl)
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
