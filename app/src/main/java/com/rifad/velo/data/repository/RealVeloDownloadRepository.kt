package com.rifad.velo.data.repository

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Environment
import com.rifad.velo.data.engine.RealMediaExtractor
import com.rifad.velo.data.engine.VeloEngineInitializer
import com.rifad.velo.domain.model.DownloadRequest
import com.rifad.velo.domain.model.DownloadStatus
import com.rifad.velo.domain.model.DownloadTask
import com.rifad.velo.domain.model.MediaMetadata
import com.rifad.velo.domain.repository.ConverterRepository
import com.rifad.velo.domain.repository.DownloadManagerRepository
import com.rifad.velo.domain.repository.MediaExtractorRepository
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.regex.Pattern
class RealVeloDownloadRepository(
    private val context: Context
) : MediaExtractorRepository, DownloadManagerRepository, ConverterRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val extractor = RealMediaExtractor(context)
    private val runningJobs = ConcurrentHashMap<String, Job>()

    private val _activeTasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    override val activeTasks: StateFlow<List<DownloadTask>> = _activeTasks.asStateFlow()

    private val _completedTasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    override val completedTasks: StateFlow<List<DownloadTask>> = _completedTasks.asStateFlow()

    override suspend fun extractMetadata(
        url: String,
        buttonPhoneMode: Boolean
    ): Result<MediaMetadata> {
        return extractor.extract(url)
    }

    override suspend fun enqueueDownload(request: DownloadRequest) {
        val badge = when {
            request.isButtonPhoneMode -> "${request.selectedAudioFormat?.bitrateKbps ?: 32}kbps MP3 • Legacy/Speaker"
            request.selectedAudioFormat != null -> "${request.selectedAudioFormat.bitrateKbps}kbps ${request.selectedAudioFormat.container.ext.uppercase()}"
            request.selectedVideoFormat != null -> "${request.selectedVideoFormat.resolutionLabel} ${request.selectedVideoFormat.container.ext.uppercase()}"
            else -> "MP4"
        }

        val isVideo = request.selectedVideoFormat != null && !request.isButtonPhoneMode

        val initialTask = DownloadTask(
            id = request.id,
            title = request.title,
            uploader = request.uploader,
            thumbnailUrl = request.thumbnailUrl,
            formatBadge = badge,
            isVideo = isVideo,
            isButtonPhoneMode = request.isButtonPhoneMode,
            status = DownloadStatus.FETCHING,
            progress = 0.02f,
            speedText = "Connecting...",
            etaText = "--:--",
            downloadedSizeText = "0%"
        )

        _activeTasks.update { listOf(initialTask) + it }

        val job = scope.launch {
            executeRealDownload(request, initialTask, isVideo)
        }
        runningJobs[request.id] = job
    }
    private suspend fun executeRealDownload(
        request: DownloadRequest,
        initialTask: DownloadTask,
        isVideo: Boolean
    ) {
        val initRes = VeloEngineInitializer.ensureInitialized(context)
        if (initRes.isFailure) {
            markTaskFailed(request.id, "Engine init failed")
            return
        }

        val baseDir = getVeloOutputDirectory(request.playlistFolderName)
        val safeTitle = sanitizeFileName(request.title)
        val isYouTube = request.sourceUrl.contains("youtu", ignoreCase = true)

        val clientList = if (isYouTube) {
            listOf("android_vr", "ios", "tv_embedded", "mweb", "default")
        } else {
            listOf("default")
        }

        var lastErr = "Stream blocked"
        for (client in clientList) {
            val attempt = runCatching {
                runYtDlpDirect(
                    request = request,
                    outputDir = baseDir,
                    safeTitle = safeTitle,
                    isVideo = isVideo,
                    playerClient = client
                )
            }
            if (attempt.isSuccess) {
                markTaskCompleted(initialTask, attempt.getOrNull(), baseDir, safeTitle, isVideo)
                runningJobs.remove(request.id)
                return
            } else {
                lastErr = attempt.exceptionOrNull()?.message ?: lastErr
            }
        }

        // Emergency Direct Piped Stream + FFmpeg fallback for YouTube
        if (isYouTube) {
            val pipedAttempt = runCatching {
                downloadViaPipedFallback(request, baseDir, safeTitle, isVideo)
            }
            if (pipedAttempt.isSuccess) {
                markTaskCompleted(initialTask, pipedAttempt.getOrNull(), baseDir, safeTitle, isVideo)
                runningJobs.remove(request.id)
                return
            }
        }

        markTaskFailed(request.id, lastErr)
        runningJobs.remove(request.id)
    }

    private fun runYtDlpDirect(
        request: DownloadRequest,
        outputDir: File,
        safeTitle: String,
        isVideo: Boolean,
        playerClient: String
    ): File? {
        val outputTemplate = File(outputDir, "$safeTitle.%(ext)s").absolutePath
        val ytdlRequest = YoutubeDLRequest(request.sourceUrl).apply {
            addOption("-o", outputTemplate)
            addOption("--no-playlist")
            addOption("--no-check-certificates")
            addOption("--no-mtime")
            addOption("--concurrent-fragments", "8")

            val cookieFile = File(context.filesDir, "cookies.txt")
            if (cookieFile.exists() && cookieFile.length() > 0L) {
                addOption("--cookies", cookieFile.absolutePath)
            } else if (playerClient.isNotBlank() && playerClient != "default") {
                addOption("--extractor-args", "youtube:player_client=$playerClient")
            }

            if (isVideo) {
                val vid = request.selectedVideoFormat
                val h = vid?.height ?: 720
                val formatExpr = "bestvideo[height<=$h]+bestaudio/best[height<=$h]/best"
                val targetExt = vid?.container?.ext ?: "mp4"
                addOption("-f", formatExpr)
                addOption("--merge-output-format", targetExt)
            } else {
                val aud = request.selectedAudioFormat
                val bitrate = aud?.bitrateKbps ?: 128
                val ext = aud?.container?.ext ?: "mp3"
                addOption("-f", "bestaudio/best")
                addOption("-x")
                addOption("--audio-format", ext)
                if (ext != "flac" && ext != "wav") {
                    addOption("--audio-quality", "${bitrate}K")
                }
                if (request.isButtonPhoneMode || bitrate <= 32) {
                    addOption("--postprocessor-args", "ffmpeg:-ac 1 -ar 22050")
                }
            }
        }

        YoutubeDL.getInstance().execute(ytdlRequest, request.id) { progress, etaInSeconds, line ->
            if (progress < 0f) return@execute

            val clampedPercent = progress.coerceIn(0f, 100f)
            val fraction = (clampedPercent / 100f).coerceIn(0.02f, 0.99f)
            val speedParsed = extractSpeedFromLine(line)
            val etaFormatted = if (etaInSeconds > 0) {
                String.format(Locale.US, "%02d:%02d", etaInSeconds / 60, etaInSeconds % 60)
            } else {
                "00:01"
            }

            _activeTasks.update { list ->
                list.map { task ->
                    if (task.id == request.id && task.status != DownloadStatus.PAUSED) {
                        task.copy(
                            status = if (clampedPercent >= 99f) DownloadStatus.CONVERTING_FFMPEG else DownloadStatus.DOWNLOADING,
                            progress = fraction,
                            speedText = speedParsed,
                            etaText = etaFormatted,
                            downloadedSizeText = "${clampedPercent.toInt()}%"
                        )
                    } else task
                }
            }
        }

        return outputDir.listFiles()
            ?.filter { it.name.startsWith(safeTitle) }
            ?.maxByOrNull { it.lastModified() }
    }
    private fun downloadViaPipedFallback(
        request: DownloadRequest,
        outputDir: File,
        safeTitle: String,
        isVideo: Boolean
    ): File {
        val matcher = Pattern.compile("(?:youtu\\.be/|youtube\\.com/(?:watch\\?v=|embed/|v/|shorts/))([a-zA-Z0-9_-]{11})")
            .matcher(request.sourceUrl)
        val videoId = if (matcher.find()) matcher.group(1) else throw IllegalArgumentException("Invalid ID")

        val instances = listOf(
            "https://pipedapi.kavin.rocks",
            "https://pipedapi.adminforge.de",
            "https://api.piped.private.coffee"
        )

        var streamUrl: String? = null
        for (inst in instances) {
            val res = runCatching {
                val conn = (URL("$inst/streams/$videoId").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 7000
                    readTimeout = 7000
                }
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                if (isVideo) {
                    val vids = json.optJSONArray("videoStreams")
                    var chosen: String? = null
                    if (vids != null) {
                        for (i in 0 until vids.length()) {
                            val obj = vids.optJSONObject(i) ?: continue
                            if (!obj.optBoolean("videoOnly", true)) {
                                chosen = obj.optString("url")
                                break
                            }
                        }
                    }
                    chosen
                } else {
                    val auds = json.optJSONArray("audioStreams")
                    auds?.optJSONObject(0)?.optString("url")
                }
            }.getOrNull()

            if (!res.isNullOrBlank()) {
                streamUrl = res
                break
            }
        }

        val finalUrl = streamUrl ?: throw IllegalStateException("YouTube blocked stream extraction")
        val tempFile = File(context.cacheDir, "${safeTitle}_temp.m4a")
        val targetExt = if (isVideo) (request.selectedVideoFormat?.container?.ext ?: "mp4") else (request.selectedAudioFormat?.container?.ext ?: "mp3")
        val outFile = File(outputDir, "$safeTitle.$targetExt")

        val conn = (URL(finalUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 15000
        }
        val totalBytes = conn.contentLengthLong.coerceAtLeast(1L)
        var downloaded = 0L

        conn.inputStream.use { input ->
            FileOutputStream(if (isVideo) outFile else tempFile).use { output ->
                val buf = ByteArray(16384)
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    output.write(buf, 0, read)
                    downloaded += read
                    val pct = ((downloaded * 100) / totalBytes).toInt().coerceIn(5, 95)
                    _activeTasks.update { list ->
                        list.map {
                            if (it.id == request.id) {
                                it.copy(
                                    status = DownloadStatus.DOWNLOADING,
                                    progress = pct / 100f,
                                    speedText = "Direct Stream",
                                    downloadedSizeText = "$pct%"
                                )
                            } else it
                        }
                    }
                }
            }
        }

        if (!isVideo) {
            val bitrate = request.selectedAudioFormat?.bitrateKbps ?: 128
            val ffmpegBin = File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so")
            val args = if (request.isButtonPhoneMode || bitrate <= 32) {
                listOf(ffmpegBin.absolutePath, "-y", "-i", tempFile.absolutePath, "-vn", "-ac", "1", "-ar", "22050", "-b:a", "${bitrate}k", outFile.absolutePath)
            } else {
                listOf(ffmpegBin.absolutePath, "-y", "-i", tempFile.absolutePath, "-vn", "-b:a", "${bitrate}k", outFile.absolutePath)
            }
            ProcessBuilder(args).redirectErrorStream(true).start().waitFor()
            tempFile.delete()
        }

        return outFile
    }

    private fun markTaskCompleted(
        initialTask: DownloadTask,
        outputFile: File?,
        outputDir: File,
        safeTitle: String,
        isVideo: Boolean
    ) {
        val resolvedFile = outputFile ?: File(outputDir, "$safeTitle.${if (isVideo) "mp4" else "mp3"}")
        val sizeMb = if (resolvedFile.exists()) {
            String.format(Locale.US, "%.1f MB", resolvedFile.length() / (1024.0 * 1024.0))
        } else {
            "Saved"
        }

        if (resolvedFile.exists()) {
            MediaScannerConnection.scanFile(context, arrayOf(resolvedFile.absolutePath), null, null)
        }

        val completed = initialTask.copy(
            status = DownloadStatus.COMPLETED,
            progress = 1.0f,
            speedText = "Completed",
            etaText = "00:00",
            downloadedSizeText = sizeMb,
            outputFilePath = resolvedFile.absolutePath
        )

        _activeTasks.update { list -> list.filterNot { it.id == initialTask.id } }
        _completedTasks.update { listOf(completed) + it }
    }

    private fun markTaskFailed(taskId: String, reason: String) {
        val cleanReason = reason.replace("\n", " ").replace("ERROR:", "").trim().take(55).ifBlank { "Stream unavailable" }
        _activeTasks.update { list ->
            list.map {
                if (it.id == taskId) {
                    it.copy(status = DownloadStatus.FAILED, progress = 0f, speedText = "Failed", downloadedSizeText = cleanReason, errorMessage = cleanReason)
                } else it
            }
        }
    }

    override suspend fun enqueueBatchDownloads(requests: List<DownloadRequest>) {
        requests.forEach { enqueueDownload(it) }
    }

    override suspend fun pauseDownload(taskId: String) {
        runCatching { YoutubeDL.getInstance().destroyProcessById(taskId) }
        runningJobs[taskId]?.cancel()
        _activeTasks.update { list ->
            list.map { if (it.id == taskId) it.copy(status = DownloadStatus.PAUSED, speedText = "Paused") else it }
        }
    }

    override suspend fun resumeDownload(taskId: String) {
        _activeTasks.update { list ->
            list.map { if (it.id == taskId) it.copy(status = DownloadStatus.DOWNLOADING, speedText = "Resuming...") else it }
        }
    }

    override suspend fun cancelDownload(taskId: String) {
        runCatching { YoutubeDL.getInstance().destroyProcessById(taskId) }
        runningJobs[taskId]?.cancel()
        runningJobs.remove(taskId)
        _activeTasks.update { list -> list.filterNot { it.id == taskId } }
    }

    override suspend fun removeCompletedTask(taskId: String, deleteFile: Boolean) {
        val target = _completedTasks.value.find { it.id == taskId }
        if (deleteFile && target?.outputFilePath != null) {
            runCatching { File(target.outputFilePath).delete() }
        }
        _completedTasks.update { list -> list.filterNot { it.id == taskId } }
    }

    override suspend fun convertToButtonPhoneVoice(inputPath: String, outputPath: String): Result<String> = withContext(Dispatchers.IO) {
        VeloEngineInitializer.ensureInitialized(context)
        runCatching {
            val ffmpegBin = File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so")
            val process = ProcessBuilder(ffmpegBin.absolutePath, "-y", "-i", inputPath, "-vn", "-ac", "1", "-ar", "22050", "-b:a", "32k", "-f", "mp3", outputPath)
                .redirectErrorStream(true).start()
            val exitCode = process.waitFor()
            if (exitCode != 0) throw IllegalStateException("FFmpeg exited with code $exitCode")
            outputPath
        }
    }

    private fun getVeloOutputDirectory(subFolder: String?): File {
        val downloadsRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val veloDir = if (!subFolder.isNullOrBlank()) File(File(downloadsRoot, "Velo"), sanitizeFileName(subFolder)) else File(downloadsRoot, "Velo")
        if (!veloDir.exists()) veloDir.mkdirs()
        return veloDir
    }

    private fun sanitizeFileName(raw: String): String {
        return raw.trim().replace(Regex("[\\\\/:*?\"<>|]"), "_").replace(Regex("\\s+"), " ").take(65)
            .ifBlank { "Velo_Media_${System.currentTimeMillis()}" }
    }

    private fun extractSpeedFromLine(line: String): String {
        val regex = Regex("([0-9.]+\\s*[KMG]i?B/s)")
        return regex.find(line)?.groupValues?.getOrNull(1) ?: "Fast Stream"
    }
}
