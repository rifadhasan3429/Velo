package com.rifad.velo.data.engine

import com.rifad.velo.domain.model.AudioContainer
import com.rifad.velo.domain.model.AudioFormatOption
import com.rifad.velo.domain.model.MediaMetadata
import com.rifad.velo.domain.model.VideoContainer
import com.rifad.velo.domain.model.VideoFormatOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.regex.Pattern

class InnerTubeYouTubeExtractor {

    fun isYouTubeUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("youtube.com") || lower.contains("youtu.be")
    }

    suspend fun extractUltraFast(youtubeUrl: String): Result<MediaMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val videoId = extractVideoId(youtubeUrl)
                ?: throw IllegalArgumentException("Invalid YouTube link")

            // ANDROID_VR client responds in ~0.8-1.5s with full adaptive streams & zero Python overhead
            val payload = JSONObject().apply {
                put("videoId", videoId)
                put("context", JSONObject().apply {
                    put("client", JSONObject().apply {
                        put("clientName", "ANDROID_VR")
                        put("clientVersion", "1.60.19")
                        put("deviceMake", "Oculus")
                        put("deviceModel", "Quest 3")
                        put("osName", "Android")
                        put("osVersion", "12L")
                        put("androidSdkVersion", 32)
                        put("hl", "en")
                        put("gl", "US")
                    })
                })
            }

            val conn = (URL("https://youtube.com/youtubei/v1/player?prettyPrint=false ").openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 3500
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("User-Agent", "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; en_US; Quest 3; Build/SQ3A.220605.009.A1) gzip")
                setRequestProperty("X-YouTube-Client-Name", "28")
                setRequestProperty("X-YouTube-Client-Version", "1.60.19")
            }

            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val responseText = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(responseText)

            val videoDetails = root.optJSONObject("videoDetails")
                ?: throw IllegalStateException("No video details returned")

            val title = videoDetails.optString("title", "YouTube Video")
            val author = videoDetails.optString("author", "YouTube Creator")
            val durationSec = videoDetails.optString("lengthSeconds", "180").toLongOrNull() ?: 180L
            val thumb = "https://ytimg.com/vi/$videoId/hqdefault.jpg"

            val streamingData = root.optJSONObject("streamingData")
                ?: throw IllegalStateException("Streaming data locked")

            val adaptiveFormats = streamingData.optJSONArray("adaptiveFormats") ?: JSONArray()
            val regularFormats = streamingData.optJSONArray("formats") ?: JSONArray()

            val videoOptions = parseVideoStreams(regularFormats, adaptiveFormats, durationSec)
            val audioOptions = parseAudioStreams(adaptiveFormats, regularFormats, durationSec)

            if (videoOptions.size <= 2) {
                throw IllegalStateException("Fallback to yt-dlp")
            }

            MediaMetadata(
                id = videoId,
                sourceUrl = youtubeUrl,
                title = title,
                uploader = author,
                durationSeconds = durationSec,
                durationFormatted = formatDuration(durationSec),
                thumbnailUrl = thumb,
                platformName = "YouTube",
                isPlaylist = false,
                videoFormats = videoOptions,
                audioFormats = audioOptions
            )
        }
    }
    private fun parseVideoStreams(
        regular: JSONArray,
        adaptive: JSONArray,
        durationSec: Long
    ): List<VideoFormatOption> {
        val safeDur = if (durationSec > 0) durationSec else 180L
        val bestByHeight = mutableMapOf<Int, VideoFormatOption>()
        var lowestMuxedUrl: String? = null

        for (i in 0 until regular.length()) {
            val f = regular.optJSONObject(i) ?: continue
            val url = f.optString("url", "").takeIf { it.startsWith("http") }
            val h = f.optInt("height", 0)
            if (url != null && lowestMuxedUrl == null) lowestMuxedUrl = url
            if (h >= 144) {
                val fps = f.optInt("fps", 30)
                val sizeMb = parseSizeMb(f, h, safeDur)
                bestByHeight[h] = VideoFormatOption(
                    formatId = "vid_$h",
                    resolutionLabel = labelForHeight(h),
                    height = h,
                    fps = fps,
                    codec = "H.264",
                    container = VideoContainer.MP4,
                    estimatedSizeMb = sizeMb,
                    directStreamUrl = url
                )
            }
        }

        for (i in 0 until adaptive.length()) {
            val f = adaptive.optJSONObject(i) ?: continue
            val mime = f.optString("mimeType", "")
            if (!mime.startsWith("video/")) continue

            val h = f.optInt("height", 0)
            if (h < 144) continue

            val fps = f.optInt("fps", 30)
            val codec = when {
                mime.contains("av01", ignoreCase = true) -> "AV1"
                mime.contains("vp9", ignoreCase = true) -> "VP9"
                else -> "H.264"
            }
            val container = if (h >= 2160) VideoContainer.MKV else VideoContainer.MP4
            val sizeMb = parseSizeMb(f, h, safeDur)

            val existing = bestByHeight[h]
            val shouldReplace = existing == null ||
                fps > existing.fps ||
                (fps == existing.fps && (codec == "AV1" || codec == "VP9") && existing.codec == "H.264")

            if (shouldReplace) {
                bestByHeight[h] = VideoFormatOption(
                    formatId = "vid_$h",
                    resolutionLabel = labelForHeight(h),
                    height = h,
                    fps = fps,
                    codec = codec,
                    container = container,
                    estimatedSizeMb = sizeMb,
                    directStreamUrl = existing?.directStreamUrl
                )
            }
        }

        val finalResults = mutableListOf<VideoFormatOption>()
        finalResults.add(
            VideoFormatOption("vid_144", "144p", 144, 24, "H.263", VideoContainer.THREE_GP, estimateVideoMb(144, safeDur), isButtonPhonePreset = true, directStreamUrl = lowestMuxedUrl)
        )
        finalResults.add(
            VideoFormatOption("vid_240", "240p", 240, 24, "MPEG-4", VideoContainer.AVI, estimateVideoMb(240, safeDur), isButtonPhonePreset = true, directStreamUrl = lowestMuxedUrl)
        )

        bestByHeight.keys.sorted().forEach { h ->
            if (h > 240) {
                bestByHeight[h]?.let { finalResults.add(it) }
            }
        }

        return finalResults.distinctBy { it.resolutionLabel }
    }
    private fun parseAudioStreams(
        adaptive: JSONArray,
        regular: JSONArray,
        durationSec: Long
    ): List<AudioFormatOption> {
        val safeDur = if (durationSec > 0) durationSec else 180L
        fun calcMb(kbps: Int): Double = ((kbps * 1000.0 / 8.0) * safeDur) / (1024.0 * 1024.0)

        var directAudioUrl: String? = null
        for (i in 0 until adaptive.length()) {
            val f = adaptive.optJSONObject(i) ?: continue
            val mime = f.optString("mimeType", "")
            val url = f.optString("url", "")
            if (mime.startsWith("audio/") && url.startsWith("http")) {
                directAudioUrl = url
                break
            }
        }
        if (directAudioUrl == null && regular.length() > 0) {
            directAudioUrl = regular.optJSONObject(0)?.optString("url")?.takeIf { it.startsWith("http") }
        }

        return listOf(
            AudioFormatOption("aud_32", 32, "32kbps • Speaker & Keypad", AudioContainer.MP3, calcMb(32), isButtonPhoneMode = true, directStreamUrl = directAudioUrl),
            AudioFormatOption("aud_24", 24, "24kbps • Low-Bitrate Voice", AudioContainer.MP3, calcMb(24), isButtonPhoneMode = true, directStreamUrl = directAudioUrl),
            AudioFormatOption("aud_16", 16, "16kbps • Ultra Data Saver", AudioContainer.MP3, calcMb(16), isButtonPhoneMode = true, directStreamUrl = directAudioUrl),
            AudioFormatOption("aud_64", 64, "64kbps • Clear Voice", AudioContainer.MP3, calcMb(64), directStreamUrl = directAudioUrl),
            AudioFormatOption("aud_128", 128, "128kbps • Standard MP3", AudioContainer.MP3, calcMb(128), directStreamUrl = directAudioUrl),
            AudioFormatOption("aud_192", 192, "192kbps • High AAC", AudioContainer.M4A, calcMb(192), directStreamUrl = directAudioUrl),
            AudioFormatOption("aud_320", 320, "320kbps • Extreme MP3", AudioContainer.MP3, calcMb(320), directStreamUrl = directAudioUrl),
            AudioFormatOption("aud_flac", 1411, "Lossless • Studio FLAC", AudioContainer.FLAC, calcMb(950), directStreamUrl = directAudioUrl)
        )
    }

    private fun parseSizeMb(f: JSONObject, height: Int, durationSec: Long): Double {
        val bytes = f.optString("contentLength", "0").toLongOrNull() ?: 0L
        return if (bytes > 0L) bytes / (1024.0 * 1024.0) else estimateVideoMb(height, durationSec)
    }

    private fun labelForHeight(h: Int): String = when {
        h >= 4320 -> "8K HDR"
        h >= 2160 -> "4K UHD"
        h >= 1440 -> "2K QHD"
        h >= 1080 -> "1080p FHD"
        h >= 720 -> "720p HD"
        else -> "${h}p"
    }

    private fun estimateVideoMb(height: Int, durationSec: Long): Double {
        val approxBitrateKbps = when {
            height <= 144 -> 110
            height <= 240 -> 240
            height <= 360 -> 550
            height <= 480 -> 950
            height <= 720 -> 2500
            height <= 1080 -> 5000
            height <= 1440 -> 10000
            height <= 2160 -> 20000
            else -> 38000
        }
        return ((approxBitrateKbps * 1000.0 / 8.0) * durationSec) / (1024.0 * 1024.0)
    }

    private fun extractVideoId(url: String): String? {
        val matcher = Pattern.compile("(?:youtu\\.be/|youtube\\.com/(?:watch\\?v=|embed/|v/|shorts/))([a-zA-Z0-9_-]{11})")
            .matcher(url)
        return if (matcher.find()) matcher.group(1) else null
    }

    private fun formatDuration(totalSeconds: Long): String {
        if (totalSeconds <= 0L) return "Live / Stream"
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        else String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
