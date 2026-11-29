package com.rifad.velo.domain.repository

import com.rifad.velo.domain.model.DownloadRequest
import com.rifad.velo.domain.model.DownloadTask
import com.rifad.velo.domain.model.MediaMetadata
import kotlinx.coroutines.flow.StateFlow

interface MediaExtractorRepository {
    suspend fun extractMetadata(url: String, buttonPhoneMode: Boolean): Result<MediaMetadata>
}

interface DownloadManagerRepository {
    val activeTasks: StateFlow<List<DownloadTask>>
    val completedTasks: StateFlow<List<DownloadTask>>

    suspend fun enqueueDownload(request: DownloadRequest)
    suspend fun enqueueBatchDownloads(requests: List<DownloadRequest>)
    suspend fun pauseDownload(taskId: String)
    suspend fun resumeDownload(taskId: String)
    suspend fun cancelDownload(taskId: String)
    suspend fun cancelMultipleDownloads(taskIds: Set<String>)
    suspend fun removeCompletedTask(taskId: String, deleteFile: Boolean = false)
    suspend fun removeMultipleCompletedTasks(taskIds: Set<String>, deleteFiles: Boolean = false)
    suspend fun renameCompletedTask(taskId: String, newTitle: String)
}

interface ConverterRepository {
    suspend fun convertToButtonPhoneVoice(
        inputPath: String,
        outputPath: String
    ): Result<String>
}
