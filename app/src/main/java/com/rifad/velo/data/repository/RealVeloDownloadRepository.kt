package com.rifad.velo.data.repository

import android.content.Context
import android.media.MediaScannerConnection
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Environment
import com.rifad.velo.data.engine.RealMediaExtractor
import com.rifad.velo.data.engine.VeloEngineInitializer
import com.rifad.velo.domain.model.DownloadRequest
import com.rifad.velo.domain.model.DownloadStatus
import com.rifad.velo.domain.model.DownloadTask
import com.rifad.velo.domain.model.MediaMetadata
import com.rifad.velo.domain.model.VideoCodecPreference
import com.rifad.velo.domain.repository.ConverterRepository
import com.rifad.velo.domain.repository.DownloadManagerRepository
import com.rifad.velo.domain.repository.MediaExtractorRepository
import com.rifad.velo.service.VeloDownloadService
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
class RealVeloDownloadRepository(
    private val context: Context
) : MediaExtractorRepository, DownloadManagerRepository, ConverterRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val extractor = RealMediaExtractor(context)
    private val runningJobs = ConcurrentHashMap<String, Job>()
    private val activeWorkerCount = AtomicInteger(0)

    @Volatile
    private var wifiMaxConcurrent: Int = 3

    @Volatile
    private var mobileDataMaxConcurrent: Int = 1

    private val _activeTasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    override val activeTasks: StateFlow<List<DownloadTask>> = _activeTasks.asStateFlow()

    private val _completedTasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    override val completedTasks: StateFlow<List<DownloadTask>> = _completedTasks.asStateFlow()

    fun updateConcurrencyLimits(wifiLimit: Int, dataLimit: Int) {
        wifiMaxConcurrent = wifiLimit.coerceIn(1, 5)
        mobileDataMaxConcurrent = dataLimit.coerceIn(0, 3)
    }

    override suspend fun extractMetadata(
        url: String,
        buttonPhoneMode: Boolean
    ): Result<MediaMetadata> {
        return extractor.extract(url)
    }

    override suspend fun enqueueDownload(request: DownloadRequest) {
        val badge = when {
            request.isButtonPhoneMode -> "${request.selectedAudioFormat?.bitrateKbps ?: 32}kbps ${request.customAudioContainer.label} • Legacy"
            request.selectedAudioFormat != null -> "${request.selectedAudioFormat.bitrateKbps}kbps ${request.customAudioContainer.label}"
            request.selectedVideoFormat != null -> {
                val codecTag = if (request.customVideoCodec != VideoCodecPreference.AUTO) " • ${request.customVideoCodec.name}" else ""
                "${request.selectedVideoFormat.resolutionLabel}$codecTag • ${request.customVideoContainer.label}"
            }
            else -> request.customVideoContainer.label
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
            status = DownloadStatus.QUEUED,
            progress = 0.02f,
            speedText = "Queued...",
            etaText = "--:--",
            downloadedSizeText = "Waiting"
        )

        _activeTasks.update { listOf(initialTask) + it }
        runCatching { VeloDownloadService.start(context) }

        val job = scope.launch {
            waitForNetworkAndSlot(request.id)
            activeWorkerCount.incrementAndGet()
            try {
                _activeTasks.update { list ->
                    list.map {
                        if (it.id == request.id) it.copy(status = DownloadStatus.DOWNLOADING, speedText = "Starting...", downloadedSizeText = "3%")
                        else it
                    }
                }
                executeHighSpeedDownload(request, initialTask, isVideo)
            } finally {
                activeWorkerCount.decrementAndGet()
                runningJobs.remove(request.id)
            }
        }
        runningJobs[request.id] = job
    }
    private suspend fun waitForNetworkAndSlot(taskId: String) {
        while (true) {
            val isWifi = isWifiConnected()
            val allowedLimit = if (isWifi) wifiMaxConcurrent else mobileDataMaxConcurrent

            if (allowedLimit == 0) {
                _activeTasks.update { list ->
                    list.map {
                        if (it.id == taskId) it.copy(status = DownloadStatus.QUEUED, speedText = "Waiting for Wi-Fi...")
                        else it
                    }
                }
                delay(1500L)
                continue
            }

            if (activeWorkerCount.get() < allowedLimit) {
                break
            }

            _activeTasks.update { list ->
                list.map {
                    if (it.id == taskId && it.status == DownloadStatus.QUEUED) {
                        it.copy(speedText = if (isWifi) "Queued (Wi-Fi $allowedLimit max)" else "Queued (Data $allowedLimit max)")
                    } else it
                }
            }
            delay(800L)
        }
    }

    private fun isWifiConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    private suspend fun executeHighSpeedDownload(
        request: DownloadRequest,
        initialTask: DownloadTask,
        isVideo: Boolean
    ) {
        val baseDir = getVeloOutputDirectory(isVideo = isVideo, subFolder = request.playlistFolderName)
        val safeTitle = sanitizeFileName(request.title)

        val initRes = VeloEngineInitializer.ensureInitialized(context)
        if (initRes.isFailure) {
            markTaskFailed(request.id, "Engine init failed")
            return
        }

        val directSocialUrl = if (
            request.sourceUrl.contains("instagram.com", ignoreCase = true) ||
            request.sourceUrl.contains("tiktok.com", ignoreCase = true)
        ) {
            if (isVideo) request.selectedVideoFormat?.directStreamUrl else request.selectedAudioFormat?.directStreamUrl
        } else null

        val effectiveRequest = if (!directSocialUrl.isNullOrBlank()) {
            request.copy(sourceUrl = directSocialUrl)
        } else {
            request
        }

        val isYouTube = effectiveRequest.sourceUrl.contains("youtu", ignoreCase = true)
        val clientList = if (isYouTube) listOf("android_vr", "tv_embedded", "ios", "default") else listOf("default")

        var lastErr = "Stream unavailable"
        for (client in clientList) {
            val attempt = runCatching {
                runYtDlpDirect(effectiveRequest, baseDir, safeTitle, isVideo, client)
            }
            if (attempt.isSuccess) {
                markTaskCompleted(initialTask, attempt.getOrNull(), baseDir, safeTitle, isVideo)
                return
            } else {
                lastErr = attempt.exceptionOrNull()?.message ?: lastErr
            }
        }

        markTaskFailed(request.id, lastErr)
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
            addOption("--add-metadata")
            addOption("--concurrent-fragments", "16")
            addOption("--http-chunk-size", "10M")

            val cookieFile = File(context.filesDir, "cookies.txt")
            if (cookieFile.exists() && cookieFile.length() > 0L) {
                addOption("--cookies", cookieFile.absolutePath)
            } else if (playerClient.isNotBlank() && playerClient != "default") {
                addOption("--extractor-args", "youtube:player_client=$playerClient")
            }

            if (isVideo) {
                val vid = request.selectedVideoFormat
                val h = vid?.height ?: 1080
                val codecPref = request.customVideoCodec
                val targetExt = request.customVideoContainer.ext

                if (codecPref.ytdlpSort.isNotBlank()) {
                    addOption("-S", codecPref.ytdlpSort)
                }

                val formatExpr = if (h <= 240) {
                    "bestvideo[height<=$h]+bestaudio/best[height<=$h]/worst"
                } else {
                    "bestvideo[height<=$h]+bestaudio/best[height<=$h]/best"
                }
                addOption("-f", formatExpr)

                if (targetExt in listOf("mp4", "mkv", "webm")) {
                    addOption("--merge-output-format", targetExt)
                } else {
                    addOption("--recode-video", targetExt)
                }
            } else {
                val aud = request.selectedAudioFormat
                val bitrate = aud?.bitrateKbps ?: 128
                val ext = request.customAudioContainer.ext
                addOption("-f", "bestaudio/best")
                addOption("-x")
                addOption("--audio-format", ext)
                if (ext !in listOf("flac", "wav", "alac")) {
                    addOption("--audio-quality", "${bitrate}K")
                }
                if (ext in listOf("mp3", "m4a")) {
                    addOption("--embed-thumbnail")
                }
                if (request.isButtonPhoneMode || bitrate <= 32) {
                    addOption("--postprocessor-args", "ffmpeg:-threads 0 -ac 1 -ar 22050 -compression_level 9")
                } else {
                    addOption("--postprocessor-args", "ffmpeg:-threads 0 -compression_level 7")
                }
            }
        }

        YoutubeDL.getInstance().execute(ytdlRequest, request.id) { progress, etaInSeconds, line ->
            if (progress < 0f) return@execute
            val clampedPercent = progress.coerceIn(0f, 100f)
            val fraction = (clampedPercent / 100f).coerceIn(0.02f, 0.99f)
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
                            speedText = extractSpeedFromLine(line),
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

    override suspend fun cancelMultipleDownloads(taskIds: Set<String>) {
        taskIds.forEach { cancelDownload(it) }
    }

    override suspend fun removeCompletedTask(taskId: String, deleteFile: Boolean) {
        val target = _completedTasks.value.find { it.id == taskId }
        if (deleteFile && target?.outputFilePath != null) {
            runCatching { File(target.outputFilePath).delete() }
        }
        _completedTasks.update { list -> list.filterNot { it.id == taskId } }
    }

    override suspend fun removeMultipleCompletedTasks(taskIds: Set<String>, deleteFiles: Boolean) {
        if (deleteFiles) {
            _completedTasks.value.filter { it.id in taskIds }.forEach { item ->
                item.outputFilePath?.let { path -> runCatching { File(path).delete() } }
            }
        }
        _completedTasks.update { list -> list.filterNot { it.id in taskIds } }
    }

    override suspend fun renameCompletedTask(taskId: String, newTitle: String) {
        val cleanNew = sanitizeFileName(newTitle)
        if (cleanNew.isBlank()) return

        _completedTasks.update { list ->
            list.map { item ->
                if (item.id == taskId) {
                    var updatedPath = item.outputFilePath
                    if (updatedPath != null) {
                        val oldFile = File(updatedPath)
                        if (oldFile.exists()) {
                            val ext = oldFile.extension.ifBlank { if (item.isVideo) "mp4" else "mp3" }
                            val newFile = File(oldFile.parentFile, "$cleanNew.$ext")
                            if (oldFile.renameTo(newFile)) {
                                updatedPath = newFile.absolutePath
                                MediaScannerConnection.scanFile(context, arrayOf(newFile.absolutePath), null, null)
                            }
                        }
                    }
                    item.copy(title = cleanNew, outputFilePath = updatedPath)
                } else item
            }
        }
    }

    override suspend fun convertToButtonPhoneVoice(inputPath: String, outputPath: String): Result<String> = withContext(Dispatchers.IO) {
        VeloEngineInitializer.ensureInitialized(context)
        runCatching {
            val ffmpegBin = File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so")
            val process = ProcessBuilder(ffmpegBin.absolutePath, "-y", "-threads", "0", "-i", inputPath, "-vn", "-ac", "1", "-ar", "22050", "-b:a", "32k", "-compression_level", "9", "-f", "mp3", outputPath)
                .redirectErrorStream(true).start()
            val exitCode = process.waitFor()
            if (exitCode != 0) throw IllegalStateException("FFmpeg exited with code $exitCode")
            outputPath
        }
    }

    private fun getVeloOutputDirectory(isVideo: Boolean, subFolder: String?): File {
        val downloadsRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val mediaTypeDir = File(File(downloadsRoot, "Velo"), if (isVideo) "Video" else "Audio")
        val targetDir = if (!subFolder.isNullOrBlank()) {
            File(mediaTypeDir, sanitizeFileName(subFolder))
        } else {
            mediaTypeDir
        }
        if (!targetDir.exists()) targetDir.mkdirs()
        return targetDir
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
