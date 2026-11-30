package com.rifad.velo.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rifad.velo.VeloApplication
import com.rifad.velo.domain.model.AppSettings
import com.rifad.velo.domain.model.AppThemeMode
import com.rifad.velo.domain.model.AudioContainer
import com.rifad.velo.domain.model.AudioFormatOption
import com.rifad.velo.domain.model.DownloadRequest
import com.rifad.velo.domain.model.DownloadTask
import com.rifad.velo.domain.model.MediaCategory
import com.rifad.velo.domain.model.MediaMetadata
import com.rifad.velo.domain.model.VideoCodecPreference
import com.rifad.velo.domain.model.VideoContainer
import com.rifad.velo.domain.model.VideoFormatOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class VeloUiState(
    val urlInput: String = "",
    val isFetching: Boolean = false,
    val fetchError: String? = null,
    val isButtonPhoneMode: Boolean = false,
    val fetchedMetadata: MediaMetadata? = null,
    val selectedTab: MediaCategory = MediaCategory.VIDEO,
    val selectedVideoFormat: VideoFormatOption? = null,
    val selectedAudioFormat: AudioFormatOption? = null,
    val selectedVideoContainer: VideoContainer = VideoContainer.MP4,
    val selectedVideoCodec: VideoCodecPreference = VideoCodecPreference.H264,
    val selectedAudioContainer: AudioContainer = AudioContainer.MP3,
    val settings: AppSettings = AppSettings(),
    val statusBannerMessage: String? = null
)
class VeloViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as VeloApplication).repository

    private val _uiState = MutableStateFlow(VeloUiState())
    val uiState: StateFlow<VeloUiState> = _uiState.asStateFlow()

    val activeTasks: StateFlow<List<DownloadTask>> = repo.activeTasks
    val completedTasks: StateFlow<List<DownloadTask>> = repo.completedTasks

    fun onUrlChanged(newUrl: String) {
        _uiState.update { it.copy(urlInput = newUrl, fetchError = null) }
    }

    fun clearUrl() {
        _uiState.update { it.copy(urlInput = "", fetchError = null) }
    }

    fun toggleButtonPhoneMode(enabled: Boolean) {
        _uiState.update { state ->
            val meta = state.fetchedMetadata
            val nextAudio = if (enabled) {
                meta?.audioFormats?.firstOrNull { it.bitrateKbps == 32 } ?: state.selectedAudioFormat
            } else {
                meta?.audioFormats?.firstOrNull { it.bitrateKbps == 128 } ?: state.selectedAudioFormat
            }
            state.copy(
                isButtonPhoneMode = enabled,
                selectedAudioFormat = nextAudio,
                selectedAudioContainer = if (enabled) AudioContainer.MP3 else state.selectedAudioContainer,
                selectedVideoContainer = if (enabled) VideoContainer.THREE_GP else state.selectedVideoContainer
            )
        }
    }

    fun fetchMediaInfo() {
        val url = _uiState.value.urlInput.trim()
        if (url.isBlank()) {
            _uiState.update { it.copy(fetchError = "Please paste a valid media or playlist link.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isFetching = true, fetchError = null) }
            val result = repo.extractMetadata(url, _uiState.value.isButtonPhoneMode)
            result.onSuccess { metadata ->
                val defaultTab = when {
                    metadata.isPlaylist -> MediaCategory.PLAYLIST
                    _uiState.value.isButtonPhoneMode -> MediaCategory.AUDIO
                    else -> MediaCategory.VIDEO
                }
                val defaultVideo = if (_uiState.value.isButtonPhoneMode) {
                    metadata.videoFormats.firstOrNull { it.isButtonPhonePreset } ?: metadata.videoFormats.firstOrNull()
                } else {
                    metadata.videoFormats.firstOrNull { it.height == 1080 }
                        ?: metadata.videoFormats.firstOrNull { it.height == 720 }
                        ?: metadata.videoFormats.firstOrNull()
                }
                val defaultAudio = if (_uiState.value.isButtonPhoneMode) {
                    metadata.audioFormats.firstOrNull { it.bitrateKbps == 32 } ?: metadata.audioFormats.firstOrNull()
                } else {
                    metadata.audioFormats.firstOrNull { it.bitrateKbps == 128 } ?: metadata.audioFormats.firstOrNull()
                }

                _uiState.update {
                    it.copy(
                        isFetching = false,
                        fetchedMetadata = metadata,
                        selectedTab = defaultTab,
                        selectedVideoFormat = defaultVideo,
                        selectedAudioFormat = defaultAudio,
                        selectedVideoContainer = defaultVideo?.container ?: VideoContainer.MP4,
                        selectedVideoCodec = VideoCodecPreference.H264,
                        selectedAudioContainer = defaultAudio?.container ?: AudioContainer.MP3
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(isFetching = false, fetchError = err.message ?: "Failed to fetch media")
                }
            }
        }
    }
    fun dismissBottomSheet() {
        _uiState.update { it.copy(fetchedMetadata = null) }
    }

    fun selectCategoryTab(tab: MediaCategory) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectVideoFormat(format: VideoFormatOption) {
        _uiState.update {
            it.copy(
                selectedVideoFormat = format,
                selectedVideoContainer = format.container
            )
        }
    }

    fun selectVideoContainer(container: VideoContainer) {
        _uiState.update { it.copy(selectedVideoContainer = container) }
    }

    fun selectVideoCodec(codec: VideoCodecPreference) {
        _uiState.update { it.copy(selectedVideoCodec = codec) }
    }

    fun selectAudioFormat(format: AudioFormatOption) {
        _uiState.update {
            it.copy(
                selectedAudioFormat = format,
                selectedAudioContainer = if (format.bitrateKbps >= 1000) AudioContainer.FLAC else it.selectedAudioContainer
            )
        }
    }

    fun selectAudioContainer(container: AudioContainer) {
        _uiState.update { it.copy(selectedAudioContainer = container) }
    }

    fun togglePlaylistItemSelection(entryId: String) {
        _uiState.update { state ->
            val meta = state.fetchedMetadata ?: return@update state
            val updatedEntries = meta.playlistEntries.map {
                if (it.id == entryId) it.copy(isSelected = !it.isSelected) else it
            }
            state.copy(fetchedMetadata = meta.copy(playlistEntries = updatedEntries))
        }
    }

    fun toggleSelectAllPlaylist(selectAll: Boolean) {
        _uiState.update { state ->
            val meta = state.fetchedMetadata ?: return@update state
            val updatedEntries = meta.playlistEntries.map { it.copy(isSelected = selectAll) }
            state.copy(fetchedMetadata = meta.copy(playlistEntries = updatedEntries))
        }
    }

    fun startConfiguredDownload() {
        val state = _uiState.value
        val meta = state.fetchedMetadata ?: return

        viewModelScope.launch {
            if (state.selectedTab == MediaCategory.PLAYLIST && meta.isPlaylist) {
                val chosen = meta.playlistEntries.filter { it.isSelected }
                if (chosen.isEmpty()) {
                    _uiState.update { it.copy(statusBannerMessage = "Select at least 1 item.") }
                    return@launch
                }
                val batchRequests = chosen.map { entry ->
                    DownloadRequest(
                        id = UUID.randomUUID().toString(),
                        sourceUrl = entry.url,
                        title = entry.title,
                        uploader = meta.uploader,
                        thumbnailUrl = entry.thumbnailUrl,
                        category = if (state.isButtonPhoneMode) MediaCategory.AUDIO else MediaCategory.VIDEO,
                        selectedVideoFormat = if (state.isButtonPhoneMode) null else state.selectedVideoFormat,
                        selectedAudioFormat = if (state.isButtonPhoneMode) state.selectedAudioFormat else null,
                        customVideoContainer = state.selectedVideoContainer,
                        customVideoCodec = state.selectedVideoCodec,
                        customAudioContainer = state.selectedAudioContainer,
                        isButtonPhoneMode = state.isButtonPhoneMode,
                        playlistFolderName = meta.title
                    )
                }
                repo.enqueueBatchDownloads(batchRequests)
                _uiState.update {
                    it.copy(
                        fetchedMetadata = null,
                        urlInput = "",
                        statusBannerMessage = "Added ${batchRequests.size} playlist items to queue"
                    )
                }
            } else {
                val singleRequest = DownloadRequest(
                    id = UUID.randomUUID().toString(),
                    sourceUrl = meta.sourceUrl,
                    title = meta.title,
                    uploader = meta.uploader,
                    thumbnailUrl = meta.thumbnailUrl,
                    category = state.selectedTab,
                    selectedVideoFormat = if (state.selectedTab == MediaCategory.VIDEO) state.selectedVideoFormat else null,
                    selectedAudioFormat = if (state.selectedTab == MediaCategory.AUDIO) state.selectedAudioFormat else null,
                    customVideoContainer = state.selectedVideoContainer,
                    customVideoCodec = state.selectedVideoCodec,
                    customAudioContainer = state.selectedAudioContainer,
                    isButtonPhoneMode = state.isButtonPhoneMode
                )
                repo.enqueueDownload(singleRequest)
                _uiState.update {
                    it.copy(
                        fetchedMetadata = null,
                        urlInput = "",
                        statusBannerMessage = "Download started in background!"
                    )
                }
            }
        }
    }

    fun pauseTask(taskId: String) = viewModelScope.launch { repo.pauseDownload(taskId) }
    fun resumeTask(taskId: String) = viewModelScope.launch { repo.resumeDownload(taskId) }
    fun cancelTask(taskId: String) = viewModelScope.launch { repo.cancelDownload(taskId) }
    fun cancelMultipleTasks(taskIds: Set<String>) = viewModelScope.launch { repo.cancelMultipleDownloads(taskIds) }
    fun removeCompletedTask(taskId: String) = viewModelScope.launch { repo.removeCompletedTask(taskId, deleteFile = true) }
    fun removeMultipleCompletedTasks(taskIds: Set<String>) = viewModelScope.launch { repo.removeMultipleCompletedTasks(taskIds, deleteFiles = true) }
    fun renameCompletedTask(taskId: String, newTitle: String) = viewModelScope.launch { repo.renameCompletedTask(taskId, newTitle) }

    fun updateThemeMode(mode: AppThemeMode) {
        _uiState.update { it.copy(settings = it.settings.copy(themeMode = mode)) }
    }

    fun updateDynamicColor(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(useDynamicColor = enabled)) }
    }

    fun updateDefaultButtonPhoneMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isButtonPhoneMode = enabled,
                settings = it.settings.copy(defaultButtonPhoneMode = enabled)
            )
        }
    }

    fun updateEmbedThumbnail(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(embedThumbnailCover = enabled)) }
    }

    fun updateAutoClipboard(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(autoClipboardDetect = enabled)) }
    }

    fun updateWifiMaxConcurrent(limit: Int) {
        repo.updateConcurrencyLimits(wifiLimit = limit, dataLimit = _uiState.value.settings.mobileDataMaxConcurrent)
        _uiState.update { it.copy(settings = it.settings.copy(wifiMaxConcurrent = limit)) }
    }

    fun updateMobileDataMaxConcurrent(limit: Int) {
        repo.updateConcurrencyLimits(wifiLimit = _uiState.value.settings.wifiMaxConcurrent, dataLimit = limit)
        _uiState.update { it.copy(settings = it.settings.copy(mobileDataMaxConcurrent = limit)) }
    }

    fun clearBannerMessage() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }
}
