package com.rifad.velo.domain.model

import java.util.UUID

enum class DownloadStatus {
    QUEUED,
    FETCHING,
    DOWNLOADING,
    PAUSED,
    CONVERTING_FFMPEG,
    COMPLETED,
    FAILED
}

data class DownloadRequest(
    val id: String = UUID.randomUUID().toString(),
    val sourceUrl: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String,
    val category: MediaCategory,
    val selectedVideoFormat: VideoFormatOption? = null,
    val selectedAudioFormat: AudioFormatOption? = null,
    val customVideoContainer: VideoContainer = VideoContainer.MP4,
    val customVideoCodec: VideoCodecPreference = VideoCodecPreference.AUTO,
    val customAudioContainer: AudioContainer = AudioContainer.MP3,
    val isButtonPhoneMode: Boolean = false,
    val playlistFolderName: String? = null
)

data class DownloadTask(
    val id: String,
    val title: String,
    val uploader: String,
    val thumbnailUrl: String,
    val formatBadge: String,
    val isVideo: Boolean,
    val isButtonPhoneMode: Boolean,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val progress: Float = 0f,
    val speedText: String = "0 KB/s",
    val etaText: String = "--:--",
    val downloadedSizeText: String = "0 MB",
    val outputFilePath: String? = null,
    val errorMessage: String? = null
)
