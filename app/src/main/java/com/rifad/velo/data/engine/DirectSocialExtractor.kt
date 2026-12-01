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
import java.net.URLEncoder
import java.util.UUID
import java.util.regex.Pattern

class DirectSocialExtractor {

    fun isSocialDirectSupported(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("facebook.com") ||
            lower.contains("fb.watch") ||
            lower.contains("instagram.com") ||
            lower.contains("tiktok.com")
    }

    suspend fun extractFast(url: String): Result<MediaMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val lower = url.lowercase()
            when {
                lower.contains("instagram.com") -> extractInstagramZeroLogin(url)
                lower.contains("tiktok.com") -> extractTikTokNoWatermark(url)
                else -> extractFacebookDirect(url)
            }
        }
    }

    private fun extractInstagramZeroLogin(rawUrl: String): MediaMetadata {
        val cleanUrl = rawUrl.trim().substringBefore("?")
        val shortcodeMatcher = Pattern.compile("instagram\\.com/(?:reel|reels|p|tv)/([A-Za-z0-9_-]+)")
            .matcher(cleanUrl)
        val shortcode = if (shortcodeMatcher.find()) shortcodeMatcher.group(1) else "reel"

        val resolvers = listOf(
            "https://" + "v3.igdownloader.app" + "/api/ajaxSearch",
            "https://" + "saveig.app" + "/api/ajaxSearch",
            "https://" + "snapinsta.app" + "/api/ajaxSearch"
        )

        var resolvedStream: String? = null
        for (endpoint in resolvers) {
            val attempt = runCatching {
                val postBody = "recaptchaToken=&q=" + URLEncoder.encode(cleanUrl, "UTF-8") + "&t=media&lang=en"
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 6000
                    requestMethod = "POST"
                    doOutput = true
                    setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                    setRequestProperty("X-Requested-With", "XMLHttpRequest")
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36")
                }
                conn.outputStream.use { it.write(postBody.toByteArray(Charsets.UTF_8)) }
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val htmlData = json.optString("data")
                extractCdnVideoFromHtml(htmlData)
            }.getOrNull()

            if (!attempt.isNullOrBlank() && attempt.startsWith("http")) {
                resolvedStream = attempt
                break
            }
        }

        if (!resolvedStream.isNullOrBlank()) {
            return buildSocialMetadata(
                url = cleanUrl,
                title = "Instagram Reel ($shortcode)",
                platform = "Instagram",
                thumb = "",
                directVideoUrl = resolvedStream
            )
        }

        throw IllegalStateException("Instagram server busy — retry in a moment")
    }
    private fun extractCdnVideoFromHtml(html: String): String? {
        if (html.isBlank()) return null
        val btnMatcher = Pattern.compile("href=\"(https?://[^\"]+)\"[^>]*class=\"[^\"]*(?:abutton|download)[^\"]*\"").matcher(html)
        if (btnMatcher.find()) {
            val link = decodeHtmlEntities(btnMatcher.group(1) ?: "")
            if (link.startsWith("http")) return link
        }
        val cdnMatcher = Pattern.compile("href=\"(https?://[^\"]*(?:cdninstagram|fbcdn|snapcdn|rapidcdn)[^\"]+)\"").matcher(html)
        if (cdnMatcher.find()) {
            val link = decodeHtmlEntities(cdnMatcher.group(1) ?: "")
            if (link.startsWith("http")) return link
        }
        return null
    }

    private fun extractTikTokNoWatermark(rawUrl: String): MediaMetadata {
        val cleanUrl = rawUrl.trim().substringBefore("?")
        val encoded = URLEncoder.encode(cleanUrl, "UTF-8")
        val apiUrl = "https://" + "://tikwm.com" + "/api/?url=$encoded&hd=1"
        val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        val response = conn.inputStream.bufferedReader().use { it.readText() }
        val root = JSONObject(response)
        val data = root.optJSONObject("data")
            ?: throw IllegalStateException("TikTok stream unavailable")

        val playUrl = data.optString("hdplay").ifBlank { data.optString("play") }
        if (!playUrl.startsWith("http")) {
            throw IllegalStateException("TikTok video URL missing")
        }

        val title = data.optString("title", "TikTok Video").ifBlank { "TikTok Video" }
        val thumb = data.optString("cover", "")

        return buildSocialMetadata(
            url = cleanUrl,
            title = title,
            platform = "TikTok",
            thumb = thumb,
            directVideoUrl = playUrl
        )
    }

    private fun extractFacebookDirect(url: String): MediaMetadata {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            instanceFollowRedirects = true
            setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
            )
            setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
        }

        val html = conn.inputStream.bufferedReader().use { it.readText() }
        val title = extractMetaTag(html, "og:title")
            ?: extractMetaTag(html, "twitter:title")
            ?: "Facebook Video"
        val thumb = extractMetaTag(html, "og:image").orEmpty()
        val videoUrl = extractDirectVideoUrl(html)
            ?: throw IllegalStateException("Direct stream not exposed in HTML, falling back to yt-dlp")

        return buildSocialMetadata(
            url = url,
            title = title,
            platform = "Facebook",
            thumb = thumb,
            directVideoUrl = videoUrl
        )
    }
    private fun buildSocialMetadata(
        url: String,
        title: String,
        platform: String,
        thumb: String,
        directVideoUrl: String
    ): MediaMetadata {
        val videoOptions = listOf(
            VideoFormatOption("vid_144", "144p", 144, 24, "H.263", VideoContainer.THREE_GP, 2.5, isButtonPhonePreset = true, directStreamUrl = directVideoUrl),
            VideoFormatOption("vid_240", "240p", 240, 24, "MPEG-4", VideoContainer.AVI, 4.8, isButtonPhonePreset = true, directStreamUrl = directVideoUrl),
            VideoFormatOption("vid_480", "480p SD", 480, 30, "H.264", VideoContainer.MP4, 12.0, directStreamUrl = directVideoUrl),
            VideoFormatOption("vid_720", "720p HD", 720, 30, "H.264", VideoContainer.MP4, 24.0, directStreamUrl = directVideoUrl),
            VideoFormatOption("vid_1080", "1080p FHD", 1080, 60, "H.264", VideoContainer.MP4, 42.0, directStreamUrl = directVideoUrl)
        )

        val audioOptions = listOf(
            AudioFormatOption("aud_32", 32, "32kbps • Speaker & Keypad", AudioContainer.MP3, 1.2, isButtonPhoneMode = true, directStreamUrl = directVideoUrl),
            AudioFormatOption("aud_24", 24, "24kbps • Low-Bitrate Voice", AudioContainer.MP3, 0.9, isButtonPhoneMode = true, directStreamUrl = directVideoUrl),
            AudioFormatOption("aud_16", 16, "16kbps • Ultra Data Saver", AudioContainer.MP3, 0.6, isButtonPhoneMode = true, directStreamUrl = directVideoUrl),
            AudioFormatOption("aud_64", 64, "64kbps • Clear Voice", AudioContainer.MP3, 2.4, directStreamUrl = directVideoUrl),
            AudioFormatOption("aud_128", 128, "128kbps • Standard MP3", AudioContainer.MP3, 4.8, directStreamUrl = directVideoUrl),
            AudioFormatOption("aud_320", 320, "320kbps • Extreme MP3", AudioContainer.MP3, 11.5, directStreamUrl = directVideoUrl)
        )

        return MediaMetadata(
            id = UUID.randomUUID().toString(),
            sourceUrl = url,
            title = decodeHtmlEntities(title).take(90),
            uploader = platform,
            durationSeconds = 0L,
            durationFormatted = "HD Stream",
            thumbnailUrl = thumb,
            platformName = platform,
            isPlaylist = false,
            videoFormats = videoOptions,
            audioFormats = audioOptions
        )
    }

    private fun extractMetaTag(html: String, property: String): String? {
        val p1 = Pattern.compile("<meta[^>]+(?:property|name)=[\"']$property[\"'][^>]+content=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE)
        val m1 = p1.matcher(html)
        if (m1.find()) return m1.group(1)

        val p2 = Pattern.compile("<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+(?:property|name)=[\"']$property[\"']", Pattern.CASE_INSENSITIVE)
        val m2 = p2.matcher(html)
        if (m2.find()) return m2.group(1)
        return null
    }

    private fun extractDirectVideoUrl(html: String): String? {
        val ogVideo = extractMetaTag(html, "og:video:secure_url")
            ?: extractMetaTag(html, "og:video")
        if (!ogVideo.isNullOrBlank() && ogVideo.startsWith("http")) {
            return decodeHtmlEntities(ogVideo)
        }

        val patterns = listOf(
            "\"video_url\"\\s*:\\s*\"([^\"]+)\"",
            "\"browser_native_hd_url\"\\s*:\\s*\"([^\"]+)\"",
            "\"browser_native_sd_url\"\\s*:\\s*\"([^\"]+)\"",
            "\"playable_url_quality_hd\"\\s*:\\s*\"([^\"]+)\"",
            "\"playable_url\"\\s*:\\s*\"([^\"]+)\""
        )

        for (regex in patterns) {
            val m = Pattern.compile(regex).matcher(html)
            if (m.find()) {
                val raw = m.group(1) ?: continue
                val unescaped = raw.replace("\\/", "/").replace("\\u0026", "&")
                if (unescaped.startsWith("http")) return unescaped
            }
        }
        return null
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }
}
