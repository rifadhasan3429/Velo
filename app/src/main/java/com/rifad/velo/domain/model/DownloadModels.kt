package com.rifad.velo.domain.model

enum class DownloadStatus {
    QUEUED,
    FETCHING,
    DOWNLOADING,
    CONVERTING_FFMPEG,
    COMPLETED,
    FAILED,
    PAUSED
}

data class DownloadRequest(
    val id: String,
    val sourceUrl: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String,
    val category: MediaCategory,
    val selectedVideoFormat: VideoFormatOption? = null,
    val selectedAudioFormat: AudioFormatOption? = null,
    val isButtonPhoneMode: Boolean = false,
    val playlistFolderName: String? = null
)

data class DownloadTask(
    val id: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String,
    val formatBadge: String, // e.g., "32kbps MP3 • Button Phone", "1080p 60fps MP4"
    val isVideo: Boolean,
    val isButtonPhoneMode: Boolean,
    val status: DownloadStatus,
    val progress: Float, // 0.0f to 1.0f
    val speedText: String, // e.g., "4.2 MB/s"
    val etaText: String, // e.g., "00:04"
    val downloadedSizeText: String, // e.g., "11.4 MB"
    val outputFilePath: String? = null,
    val errorMessage: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)
