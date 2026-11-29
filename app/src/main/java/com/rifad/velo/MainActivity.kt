package com.rifad.velo

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rifad.velo.ui.VeloViewModel
import com.rifad.velo.ui.components.DownloadConfigBottomSheet
import com.rifad.velo.ui.screens.DownloadsScreen
import com.rifad.velo.ui.screens.HomeScreen
import com.rifad.velo.ui.screens.SettingsScreen
import com.rifad.velo.ui.theme.VeloTheme
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: VeloViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()

            VeloTheme(
                themeMode = uiState.settings.themeMode,
                useDynamicColor = uiState.settings.useDynamicColor
            ) {
                VeloMainApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun VeloMainApp(viewModel: VeloViewModel) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val activeTasks by viewModel.activeTasks.collectAsState()
    val completedTasks by viewModel.completedTasks.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedNavIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBannerMessage()
        }
    }
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF070B12)) {
                NavigationBarItem(
                    selected = selectedNavIndex == 0,
                    onClick = { selectedNavIndex = 0 },
                    icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = selectedNavIndex == 1,
                    onClick = { selectedNavIndex = 1 },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (activeTasks.isNotEmpty()) {
                                    Badge { Text("${activeTasks.size}") }
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = "Downloads")
                        }
                    },
                    label = { Text("Downloads") }
                )
                NavigationBarItem(
                    selected = selectedNavIndex == 2,
                    onClick = { selectedNavIndex = 2 },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
                )
            }
        }
    ) { innerPadding ->
        when (selectedNavIndex) {
            0 -> HomeScreen(
                uiState = uiState,
                recentDownloads = completedTasks,
                onUrlChanged = viewModel::onUrlChanged,
                onClearUrl = viewModel::clearUrl,
                onToggleButtonPhoneMode = viewModel::toggleButtonPhoneMode,
                onFetchClick = viewModel::fetchMediaInfo,
                onQuickPlayRecent = { selectedNavIndex = 1 },
                modifier = Modifier.padding(innerPadding)
            )
            1 -> DownloadsScreen(
                activeTasks = activeTasks,
                completedTasks = completedTasks,
                onPauseTask = viewModel::pauseTask,
                onResumeTask = viewModel::resumeTask,
                onCancelTask = viewModel::cancelTask,
                onRemoveCompleted = viewModel::removeCompletedTask,
                onPlayMedia = { task ->
                    Toast.makeText(
                        context,
                        if (task.isVideo) "Rinox Player launcher ready in Phase 6!"
                        else "Playing ${task.title}",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                modifier = Modifier.padding(innerPadding)
            )
            2 -> SettingsScreen(
                settings = uiState.settings,
                onThemeModeChange = viewModel::updateThemeMode,
                onDynamicColorChange = viewModel::updateDynamicColor,
                onDefaultButtonPhoneChange = viewModel::updateDefaultButtonPhoneMode,
                onEmbedThumbnailChange = viewModel::updateEmbedThumbnail,
                onAutoClipboardChange = viewModel::updateAutoClipboard,
                modifier = Modifier.padding(innerPadding)
            )
        }

        val metadata = uiState.fetchedMetadata
        if (metadata != null) {
            DownloadConfigBottomSheet(
                metadata = metadata,
                isButtonPhoneMode = uiState.isButtonPhoneMode,
                selectedTab = uiState.selectedTab,
                selectedVideoFormat = uiState.selectedVideoFormat,
                selectedAudioFormat = uiState.selectedAudioFormat,
                onToggleButtonPhoneMode = viewModel::toggleButtonPhoneMode,
                onSelectTab = viewModel::selectCategoryTab,
                onSelectVideo = viewModel::selectVideoFormat,
                onSelectAudio = viewModel::selectAudioFormat,
                onTogglePlaylistEntry = viewModel::togglePlaylistItemSelection,
                onToggleSelectAllPlaylist = viewModel::toggleSelectAllPlaylist,
                onConfirmDownload = viewModel::startConfiguredDownload,
                onDismiss = viewModel::dismissBottomSheet
            )
        }
    }
}
