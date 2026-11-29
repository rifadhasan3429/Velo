package com.rifad.velo.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.rifad.velo.VeloApplication
import com.rifad.velo.domain.model.AppSettings
import com.rifad.velo.domain.model.AppThemeMode
import com.rifad.velo.domain.model.AudioFormatOption
import com.rifad.velo.domain.model.DownloadRequest
import com.rifad.velo.domain.model.DownloadTask
import com.rifad.velo.domain.model.MediaCategory
import com.rifad.velo.domain.model.MediaMetadata
import com.rifad.velo.domain.model.VideoFormatOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class VeloUiState(
    val urlInput: String = "",
    val isButtonPhoneMode: Boolean = false,
    val isFetching: Boolean = false,
    val fetchError: String? = null,
    val fetchedMetadata: MediaMetadata? = null,
    val selectedTab: MediaCategory = MediaCategory.VIDEO,
    val selectedVideoFormat: VideoFormatOption? = null,
    val selectedAudioFormat: AudioFormatOption? = null,
    val settings: AppSettings = AppSettings(),
    val statusBannerMessage: String? = null
)
class VeloViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as VeloApplication).repository

    private val _uiState = MutableStateFlow(VeloUiState())
    val uiState: StateFlow<VeloUiState> = _uiState.asStateFlow()

    val activeTasks: StateFlow<List<DownloadTask>> = repository.activeTasks
    val completedTasks: StateFlow<List<DownloadTask>> = repository.completedTasks

    fun onUrlChanged(newUrl: String) {
        _uiState.update { it.copy(urlInput = newUrl, fetchError = null) }
    }

    fun clearUrl() {
        _uiState.update { it.copy(urlInput = "", fetchError = null) }
    }

    fun toggleButtonPhoneMode(enabled: Boolean) {
        _uiState.update { state ->
            val updatedAudio = if (enabled) {
                state.fetchedMetadata?.audioFormats?.firstOrNull { it.isButtonPhoneMode }
                    ?: state.selectedAudioFormat
            } else {
                state.selectedAudioFormat
            }
            state.copy(
                isButtonPhoneMode = enabled,
                selectedTab = if (enabled) MediaCategory.AUDIO else state.selectedTab,
                selectedAudioFormat = updatedAudio
            )
        }
    }
    fun fetchMediaInfo() {
        val currentUrl = _uiState.value.urlInput.trim()
        if (currentUrl.isBlank()) {
            _uiState.update { it.copy(fetchError = "Please paste a video, audio, or playlist link first.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isFetching = true, fetchError = null) }
            val result = repository.extractMetadata(currentUrl, _uiState.value.isButtonPhoneMode)
            result.fold(
                onSuccess = { metadata ->
                    val defaultButtonAudio = metadata.audioFormats.firstOrNull { it.bitrateKbps == 32 }
                        ?: metadata.audioFormats.firstOrNull()
                    val defaultStandardAudio = metadata.audioFormats.firstOrNull { it.bitrateKbps == 128 }
                        ?: defaultButtonAudio
                    val defaultVideo = if (_uiState.value.isButtonPhoneMode) {
                        metadata.videoFormats.firstOrNull { it.isButtonPhonePreset }
                    } else {
                        metadata.videoFormats.firstOrNull { it.height == 1080 }
                            ?: metadata.videoFormats.firstOrNull { it.height == 720 }
                            ?: metadata.videoFormats.firstOrNull()
                    }

                    val initialTab = when {
                        metadata.isPlaylist -> MediaCategory.PLAYLIST
                        _uiState.value.isButtonPhoneMode -> MediaCategory.AUDIO
                        else -> MediaCategory.VIDEO
                    }

                    _uiState.update {
                        it.copy(
                            isFetching = false,
                            fetchedMetadata = metadata,
                            selectedTab = initialTab,
                            selectedVideoFormat = defaultVideo,
                            selectedAudioFormat = if (it.isButtonPhoneMode) defaultButtonAudio else defaultStandardAudio
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isFetching = false,
                            fetchError = err.message ?: "Could not fetch media info."
                        )
                    }
                }
            )
        }
    }

    fun dismissBottomSheet() {
        _uiState.update { it.copy(fetchedMetadata = null) }
    }

    fun selectCategoryTab(category: MediaCategory) {
        _uiState.update { it.copy(selectedTab = category) }
    }

    fun selectVideoFormat(option: VideoFormatOption) {
        _uiState.update { it.copy(selectedVideoFormat = option) }
    }

    fun selectAudioFormat(option: AudioFormatOption) {
        _uiState.update { it.copy(selectedAudioFormat = option) }
    }

    fun togglePlaylistItemSelection(itemId: String) {
        _uiState.update { state ->
            val meta = state.fetchedMetadata ?: return@update state
            val updatedEntries = meta.playlistEntries.map {
                if (it.id == itemId) it.copy(isSelected = !it.isSelected) else it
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
        val metadata = state.fetchedMetadata ?: return

        viewModelScope.launch {
            if (state.selectedTab == MediaCategory.PLAYLIST && metadata.playlistEntries.isNotEmpty()) {
                val chosenItems = metadata.playlistEntries.filter { it.isSelected }
                if (chosenItems.isEmpty()) return@launch

                val batchRequests = chosenItems.map { entry ->
                    DownloadRequest(
                        id = UUID.randomUUID().toString(),
                        sourceUrl = entry.url,
                        title = entry.title,
                        uploader = metadata.uploader,
                        thumbnailUrl = entry.thumbnailUrl,
                        category = MediaCategory.AUDIO,
                        selectedAudioFormat = state.selectedAudioFormat,
                        selectedVideoFormat = if (state.isButtonPhoneMode) null else state.selectedVideoFormat,
                        isButtonPhoneMode = state.isButtonPhoneMode,
                        playlistFolderName = metadata.title
                    )
                }
                repository.enqueueBatchDownloads(batchRequests)
                _uiState.update {
                    it.copy(
                        fetchedMetadata = null,
                        statusBannerMessage = "Queued ${batchRequests.size} playlist items!"
                    )
                }
            } else {
                val isAudio = state.selectedTab == MediaCategory.AUDIO || state.isButtonPhoneMode
                val request = DownloadRequest(
                    id = UUID.randomUUID().toString(),
                    sourceUrl = metadata.sourceUrl,
                    title = metadata.title,
                    uploader = metadata.uploader,
                    thumbnailUrl = metadata.thumbnailUrl,
                    category = if (isAudio) MediaCategory.AUDIO else MediaCategory.VIDEO,
                    selectedVideoFormat = if (!isAudio) state.selectedVideoFormat else null,
                    selectedAudioFormat = if (isAudio) state.selectedAudioFormat else null,
                    isButtonPhoneMode = state.isButtonPhoneMode || (state.selectedAudioFormat?.isButtonPhoneMode == true)
                )
                repository.enqueueDownload(request)
                _uiState.update {
                    it.copy(
                        fetchedMetadata = null,
                        statusBannerMessage = if (request.isButtonPhoneMode)
                            "Button Phone 32kbps Voice Saver started!"
                        else "Download added to queue!"
                    )
                }
            }
        }
    }

    fun clearBannerMessage() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun pauseTask(taskId: String) = viewModelScope.launch { repository.pauseDownload(taskId) }
    fun resumeTask(taskId: String) = viewModelScope.launch { repository.resumeDownload(taskId) }
    fun cancelTask(taskId: String) = viewModelScope.launch { repository.cancelDownload(taskId) }
    fun removeCompletedTask(taskId: String) = viewModelScope.launch { repository.removeCompletedTask(taskId) }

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
}
