package com.rifad.velo.data.engine

import com.rifad.velo.domain.model.AudioContainer
import com.rifad.velo.domain.model.AudioFormatOption
import com.rifad.velo.domain.model.MediaMetadata
import com.rifad.velo.domain.model.VideoContainer
import com.rifad.velo.domain.model.VideoFormatOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.regex.Pattern
class PipedFallbackExtractor {

    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.adminforge.de",
        "https://api.piped.private.coffee"
    )

    suspend fun fetchFromPiped(youtubeUrl: String): Result<MediaMetadata> = withContext(Dispatchers.IO) {
        val videoId = extractYouTubeVideoId(youtubeUrl)
            ?: return@withContext Result.failure(IllegalArgumentException("Could not parse YouTube video ID."))

        for (instance in pipedInstances) {
            val attempt = runCatching {
                val connection = (URL("$instance/streams/$videoId").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 7000
                    readTimeout = 7000
                    requestMethod = "GET"
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                parsePipedResponse(youtubeUrl, videoId, json)
            }
            if (attempt.isSuccess) return@withContext attempt
        }

        Result.failure(IllegalStateException("All fallback servers are temporarily busy."))
    }
    private fun parsePipedResponse(sourceUrl: String, videoId: String, json: JSONObject): MediaMetadata {
        val title = json.optString("title", "YouTube Media")
        val uploader = json.optString("uploader", "YouTube Creator")
        val durationSec = json.optLong("duration", 180L)
        val thumbnail = json.optString("thumbnailUrl", "")

        val videoOptions = listOf(
            VideoFormatOption("bestvideo[height<=144]+bestaudio/worst", "144p", 144, 24, "H.263", VideoContainer.THREE_GP, 5.2, isButtonPhonePreset = true),
            VideoFormatOption("bestvideo[height<=240]+bestaudio/worst", "240p", 240, 24, "MPEG-4", VideoContainer.AVI, 10.5, isButtonPhonePreset = true),
            VideoFormatOption("bestvideo[height<=360]+bestaudio/best", "360p", 360, 30, "H.264", VideoContainer.MP4, 22.0),
            VideoFormatOption("bestvideo[height<=720]+bestaudio/best", "720p HD", 720, 60, "H.264", VideoContainer.MP4, 65.0),
            VideoFormatOption("bestvideo[height<=1080]+bestaudio/best", "1080p FHD", 1080, 60, "VP9", VideoContainer.MP4, 130.0)
        )

        val safeDur = if (durationSec > 0) durationSec else 180L
        fun calcMb(kbps: Int): Double = ((kbps * 1000.0 / 8.0) * safeDur) / (1024.0 * 1024.0)

        val audioOptions = listOf(
            AudioFormatOption("bestaudio/best", 32, "32kbps • Speaker & Keypad", AudioContainer.MP3, calcMb(32), isButtonPhoneMode = true),
            AudioFormatOption("bestaudio/best", 64, "64kbps • Clear Voice", AudioContainer.MP3, calcMb(64)),
            AudioFormatOption("bestaudio/best", 128, "128kbps • Standard MP3", AudioContainer.MP3, calcMb(128)),
            AudioFormatOption("bestaudio/best", 320, "320kbps • Extreme MP3", AudioContainer.MP3, calcMb(320))
        )

        val mins = durationSec / 60
        val secs = durationSec % 60
        val formattedDur = String.format(Locale.US, "%02d:%02d", mins, secs)

        return MediaMetadata(
            id = videoId,
            sourceUrl = sourceUrl,
            title = title,
            uploader = uploader,
            durationSeconds = durationSec,
            durationFormatted = formattedDur,
            thumbnailUrl = thumbnail,
            platformName = "YouTube (Fallback)",
            isPlaylist = false,
            videoFormats = videoOptions,
            audioFormats = audioOptions
        )
    }
    private fun extractYouTubeVideoId(url: String): String? {
        val pattern = Pattern.compile(
            "(?:youtu\\.be/|youtube\\.com/(?:watch\\?v=|embed/|v/|shorts/))([a-zA-Z0-9_-]{11})"
        )
        val matcher = pattern.matcher(url)
        return if (matcher.find()) matcher.group(1) else null
    }
}
