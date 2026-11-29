package com.rifad.velo.data.repository

import com.rifad.velo.domain.model.AudioContainer
import com.rifad.velo.domain.model.AudioFormatOption
import com.rifad.velo.domain.model.DownloadRequest
import com.rifad.velo.domain.model.DownloadStatus
import com.rifad.velo.domain.model.DownloadTask
import com.rifad.velo.domain.model.MediaMetadata
import com.rifad.velo.domain.model.PlaylistEntry
import com.rifad.velo.domain.model.VideoContainer
import com.rifad.velo.domain.model.VideoFormatOption
import com.rifad.velo.domain.repository.ConverterRepository
import com.rifad.velo.domain.repository.DownloadManagerRepository
import com.rifad.velo.domain.repository.MediaExtractorRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class Phase1PreviewRepository :
    MediaExtractorRepository,
    DownloadManagerRepository,
    ConverterRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _activeTasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    override val activeTasks: StateFlow<List<DownloadTask>> = _activeTasks.asStateFlow()

    private val _completedTasks = MutableStateFlow<List<DownloadTask>>(
        listOf(
            DownloadTask(
                id = "sample-waz-1",
                title = "Jummah Bayan - Importance of Sabr & Dua (Full 52 Min Waz)",
                uploader = "Islamic Lecture Archive",
                thumbnailUrl = "",
                formatBadge = "32kbps MP3 • Button Phone",
                isVideo = false,
                isButtonPhoneMode = true,
                status = DownloadStatus.COMPLETED,
                progress = 1.0f,
                speedText = "Done in 3.8s",
                etaText = "00:00",
                downloadedSizeText = "11.8 MB",
                outputFilePath = "/storage/emulated/0/Download/Velo/Jummah_Bayan_32kbps.mp3"
            )
        )
    )
    override val completedTasks: StateFlow<List<DownloadTask>> = _completedTasks.asStateFlow()

    override suspend fun extractMetadata(
        url: String,
        buttonPhoneMode: Boolean
    ): Result<MediaMetadata> {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a valid media link."))
        }

        // Simulate ultra-fast 1.2s metadata parsing
        delay(1200)

        val isPlaylist = cleanUrl.contains("list=", ignoreCase = true) ||
            cleanUrl.contains("playlist", ignoreCase = true)

        val platform = when {
            cleanUrl.contains("youtu", ignoreCase = true) -> "YouTube"
            cleanUrl.contains("facebook", ignoreCase = true) || cleanUrl.contains("fb.", ignoreCase = true) -> "Facebook"
            cleanUrl.contains("instagram", ignoreCase = true) -> "Instagram"
            cleanUrl.contains("tiktok", ignoreCase = true) -> "TikTok"
            else -> "Universal Web Media"
        }

        val videoOptions = listOf(
            VideoFormatOption("v_144_3gp", "144p", 144, 24, "H.263", VideoContainer.THREE_GP, 6.4, isButtonPhonePreset = true),
            VideoFormatOption("v_240_avi", "240p", 240, 24, "MPEG-4", VideoContainer.AVI, 12.8, isButtonPhonePreset = true),
            VideoFormatOption("v_360_mp4", "360p", 360, 30, "H.264", VideoContainer.MP4, 24.5),
            VideoFormatOption("v_480_mp4", "480p", 480, 30, "H.264", VideoContainer.MP4, 42.0),
            VideoFormatOption("v_720_60", "720p HD", 720, 60, "H.264", VideoContainer.MP4, 98.5),
            VideoFormatOption("v_1080_60", "1080p FHD", 1080, 60, "VP9", VideoContainer.MP4, 185.0),
            VideoFormatOption("v_1440_60", "2K QHD", 1440, 60, "VP9", VideoContainer.MP4, 340.0),
            VideoFormatOption("v_2160_60", "4K UHD", 2160, 60, "AV1", VideoContainer.MKV, 690.0),
            VideoFormatOption("v_4320_120", "8K HDR", 4320, 120, "AV1", VideoContainer.MKV, 1450.0)
        )

        val audioOptions = listOf(
            AudioFormatOption("a_32_bp", 32, "32kbps • Button Phone Voice Saver", AudioContainer.MP3, 11.4, isButtonPhoneMode = true),
            AudioFormatOption("a_16_mp3", 16, "16kbps • Ultra Data Saver", AudioContainer.MP3, 5.7, isButtonPhoneMode = true),
            AudioFormatOption("a_24_mp3", 24, "24kbps • Keypad Clear Voice", AudioContainer.MP3, 8.5, isButtonPhoneMode = true),
            AudioFormatOption("a_64_mp3", 64, "64kbps • Standard Voice", AudioContainer.MP3, 22.8),
            AudioFormatOption("a_128_mp3", 128, "128kbps • Good Music", AudioContainer.MP3, 45.6),
            AudioFormatOption("a_192_m4a", 192, "192kbps • High AAC", AudioContainer.M4A, 68.4),
            AudioFormatOption("a_320_mp3", 320, "320kbps • Extreme MP3", AudioContainer.MP3, 114.0),
            AudioFormatOption("a_flac", 1411, "Lossless • Studio FLAC", AudioContainer.FLAC, 310.0)
        )

        val playlistItems = if (isPlaylist) {
            (1..6).map { idx ->
                PlaylistEntry(
                    id = "pl_$idx",
                    index = idx,
                    title = "Part $idx - Complete Tafsir & Islamic Lecture Series",
                    durationFormatted = "${38 + idx * 3}:15",
                    url = cleanUrl,
                    thumbnailUrl = "",
                    isSelected = true
                )
            }
        } else {
            emptyList()
        }

        return Result.success(
            MediaMetadata(
                id = UUID.randomUUID().toString(),
                sourceUrl = cleanUrl,
                title = if (isPlaylist) "Complete Islamic Waz & Lecture Playlist (6 Parts)"
                else "Heart Touching Islamic Waz & Lecture (Full HD)",
                uploader = "$platform • Verified Channel",
                durationSeconds = 3015L,
                durationFormatted = "50:15",
                thumbnailUrl = "",
                platformName = platform,
                isPlaylist = isPlaylist,
                videoFormats = videoOptions,
                audioFormats = audioOptions,
                playlistEntries = playlistItems
            )
        )
    }
    override suspend fun enqueueDownload(request: DownloadRequest) {
        val badge = when {
            request.isButtonPhoneMode -> "32kbps MP3 • Button Phone"
            request.selectedAudioFormat != null -> "${request.selectedAudioFormat.bitrateKbps}kbps ${request.selectedAudioFormat.container.ext.uppercase()}"
            request.selectedVideoFormat != null -> "${request.selectedVideoFormat.resolutionLabel} ${request.selectedVideoFormat.fps}fps ${request.selectedVideoFormat.container.ext.uppercase()}"
            else -> "MP4"
        }

        val isVideo = request.selectedVideoFormat != null && !request.isButtonPhoneMode
        val sizeMb = request.selectedAudioFormat?.estimatedSizeMb
            ?: request.selectedVideoFormat?.estimatedSizeMb
            ?: 11.4

        val task = DownloadTask(
            id = request.id,
            title = request.title,
            uploader = request.uploader,
            thumbnailUrl = request.thumbnailUrl,
            formatBadge = badge,
            isVideo = isVideo,
            isButtonPhoneMode = request.isButtonPhoneMode,
            status = DownloadStatus.DOWNLOADING,
            progress = 0.05f,
            speedText = "Starting Aria2c...",
            etaText = if (request.isButtonPhoneMode) "00:04" else "00:12",
            downloadedSizeText = "0.0 / ${String.format("%.1f", sizeMb)} MB"
        )

        _activeTasks.update { listOf(task) + it }

        scope.launch {
            val steps = if (request.isButtonPhoneMode) 8 else 15
            for (step in 1..steps) {
                delay(350)
                val current = _activeTasks.value.find { it.id == task.id } ?: return@launch
                if (current.status == DownloadStatus.PAUSED) {
                    while (_activeTasks.value.find { it.id == task.id }?.status == DownloadStatus.PAUSED) {
                        delay(300)
                    }
                }
                val fraction = (step.toFloat() / steps.toFloat()).coerceAtMost(0.95f)
                val downloaded = sizeMb * fraction
                _activeTasks.update { list ->
                    list.map {
                        if (it.id == task.id) {
                            it.copy(
                                status = DownloadStatus.DOWNLOADING,
                                progress = fraction,
                                speedText = if (request.isButtonPhoneMode) "6.8 MB/s (16x)" else "5.4 MB/s (16x)",
                                etaText = "00:0${((steps - step) / 2).coerceAtLeast(1)}",
                                downloadedSizeText = "${String.format("%.1f", downloaded)} / ${String.format("%.1f", sizeMb)} MB"
                            )
                        } else it
                    }
                }
            }

            // Simulate ultra-fast 3-5 second FFmpeg Button Phone conversion
            if (request.isButtonPhoneMode || request.selectedAudioFormat != null) {
                _activeTasks.update { list ->
                    list.map {
                        if (it.id == task.id) {
                            it.copy(
                                status = DownloadStatus.CONVERTING_FFMPEG,
                                progress = 0.98f,
                                speedText = "FFmpeg 32kbps Mono...",
                                etaText = "00:01"
                            )
                        } else it
                    }
                }
                delay(900)
            }

            val ext = if (isVideo) (request.selectedVideoFormat?.container?.ext ?: "mp4")
            else (request.selectedAudioFormat?.container?.ext ?: "mp3")
            val safeFileName = request.title.take(32).replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val completedTask = task.copy(
                status = DownloadStatus.COMPLETED,
                progress = 1.0f,
                speedText = if (request.isButtonPhoneMode) "Converted in 3.6s" else "Completed",
                etaText = "00:00",
                downloadedSizeText = "${String.format("%.1f", sizeMb)} MB",
                outputFilePath = "/storage/emulated/0/Download/Velo/$safeFileName.$ext"
            )

            _activeTasks.update { list -> list.filterNot { it.id == task.id } }
            _completedTasks.update { listOf(completedTask) + it }
        }
    }

    override suspend fun enqueueBatchDownloads(requests: List<DownloadRequest>) {
        requests.forEach { enqueueDownload(it) }
    }

    override suspend fun pauseDownload(taskId: String) {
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
        _activeTasks.update { list -> list.filterNot { it.id == taskId } }
    }

    override suspend fun removeCompletedTask(taskId: String, deleteFile: Boolean) {
        _completedTasks.update { list -> list.filterNot { it.id == taskId } }
    }

    override suspend fun convertToButtonPhoneVoice(
        inputPath: String,
        outputPath: String
    ): Result<String> {
        delay(800)
        return Result.success(outputPath)
    }
}
