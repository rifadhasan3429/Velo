package com.rifad.velo.domain.repository

import com.rifad.velo.domain.model.DownloadRequest
import com.rifad.velo.domain.model.DownloadTask
import com.rifad.velo.domain.model.MediaMetadata
import kotlinx.coroutines.flow.StateFlow

interface MediaExtractorRepository {
    suspend fun extractMetadata(
        url: String,
        buttonPhoneMode: Boolean = false
    ): Result<MediaMetadata>
}

interface DownloadManagerRepository {
    val activeTasks: StateFlow<List<DownloadTask>>
    val completedTasks: StateFlow<List<DownloadTask>>

    suspend fun enqueueDownload(request: DownloadRequest)
    suspend fun enqueueBatchDownloads(requests: List<DownloadRequest>)
    suspend fun pauseDownload(taskId: String)
    suspend fun resumeDownload(taskId: String)
    suspend fun cancelDownload(taskId: String)
    suspend fun removeCompletedTask(taskId: String, deleteFile: Boolean = false)
}

interface ConverterRepository {
    /**
     * Converts audio to 32kbps Mono 22050Hz MP3 for keypad/button phones in 3-5 seconds.
     * FFmpeg command: -vn -ac 1 -ar 22050 -b:a 32k -f mp3
     */
    suspend fun convertToButtonPhoneVoice(
        inputPath: String,
        outputPath: String
    ): Result<String>
}
