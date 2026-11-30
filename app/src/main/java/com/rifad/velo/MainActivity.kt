package com.rifad.velo

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.rifad.velo.domain.model.DownloadTask
import com.rifad.velo.service.VeloDownloadService
import com.rifad.velo.ui.VeloViewModel
import com.rifad.velo.ui.components.DownloadConfigBottomSheet
import com.rifad.velo.ui.components.MiniAudioPlayerBar
import com.rifad.velo.ui.screens.ConverterScreen
import com.rifad.velo.ui.screens.DownloadsScreen
import com.rifad.velo.ui.screens.HomeScreen
import com.rifad.velo.ui.screens.SettingsScreen
import com.rifad.velo.ui.theme.VeloTheme
import java.io.File
class MainActivity : ComponentActivity() {

    private val viewModel: VeloViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else windowManager.defaultDisplay
            val highestMode = currentDisplay?.supportedModes?.maxByOrNull { it.refreshRate }
            if (highestMode != null) {
                val params: WindowManager.LayoutParams = window.attributes
                params.preferredDisplayModeId = highestMode.modeId
                params.preferredRefreshRate = highestMode.refreshRate
                window.attributes = params
            }
        }

        handleIncomingShare(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsState()

            VeloTheme(
                themeMode = uiState.settings.themeMode,
                useDynamicColor = uiState.settings.useDynamicColor
            ) {
                VeloMainApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShare(intent)
    }

    private fun handleIncomingShare(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val urlRegex = Regex("(https?://\\S+)")
            val extractedUrl = urlRegex.find(sharedText)?.groupValues?.getOrNull(1) ?: sharedText.trim()
            if (extractedUrl.isNotBlank()) {
                viewModel.onUrlChanged(extractedUrl)
                viewModel.fetchMediaInfo()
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
    var playingAudioTask by remember { mutableStateOf<DownloadTask?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(Unit) {
        val perms = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                    add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                }
            }
        }
        if (perms.isNotEmpty()) {
            permissionLauncher.launch(perms.toTypedArray())
        }
    }

    LaunchedEffect(activeTasks.size) {
        if (activeTasks.isNotEmpty()) {
            runCatching { VeloDownloadService.start(context) }
        }
    }

    LaunchedEffect(uiState.statusBannerMessage) {
        val msg = uiState.statusBannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBannerMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            Column {
                val activeAudio = playingAudioTask
                if (activeAudio != null) {
                    MiniAudioPlayerBar(
                        task = activeAudio,
                        onClose = { playingAudioTask = null }
                    )
                }
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp
                ) {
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
                        icon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = "Converter") },
                        label = { Text("Converter") }
                    )
                    NavigationBarItem(
                        selected = selectedNavIndex == 3,
                        onClick = { selectedNavIndex = 3 },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                        label = { Text("Settings") }
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedNavIndex) {
            0 -> HomeScreen(
                uiState = uiState,
                recentDownloads = completedTasks,
                onUrlChanged = viewModel::onUrlChanged,
                onClearUrl = viewModel::clearUrl,
                onFetchClick = viewModel::fetchMediaInfo,
                onQuickPlayRecent = { task ->
                    if (task.isVideo) openVideoInRinoxOrDefault(context, task)
                    else playingAudioTask = task
                },
                modifier = Modifier.padding(innerPadding)
            )
            1 -> DownloadsScreen(
                activeTasks = activeTasks,
                completedTasks = completedTasks,
                onPauseTask = viewModel::pauseTask,
                onResumeTask = viewModel::resumeTask,
                onCancelTask = viewModel::cancelTask,
                onCancelMultipleTasks = viewModel::cancelMultipleTasks,
                onRemoveCompleted = { id ->
                    if (playingAudioTask?.id == id) playingAudioTask = null
                    viewModel.removeCompletedTask(id)
                },
                onRemoveMultipleCompleted = { ids ->
                    if (playingAudioTask?.id in ids) playingAudioTask = null
                    viewModel.removeMultipleCompletedTasks(ids)
                },
                onRenameCompleted = viewModel::renameCompletedTask,
                onPlayMedia = { task ->
                    if (task.isVideo) {
                        openVideoInRinoxOrDefault(context, task)
                    } else {
                        playingAudioTask = task
                    }
                },
                modifier = Modifier.padding(innerPadding)
            )
            2 -> ConverterScreen(
                modifier = Modifier.padding(innerPadding)
            )
            3 -> SettingsScreen(
                settings = uiState.settings,
                onThemeModeChange = viewModel::updateThemeMode,
                onDynamicColorChange = viewModel::updateDynamicColor,
                onDefaultButtonPhoneChange = viewModel::updateDefaultButtonPhoneMode,
                onEmbedThumbnailChange = viewModel::updateEmbedThumbnail,
                onAutoClipboardChange = viewModel::updateAutoClipboard,
                onWifiLimitChange = viewModel::updateWifiMaxConcurrent,
                onMobileDataLimitChange = viewModel::updateMobileDataMaxConcurrent,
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
                selectedVideoContainer = uiState.selectedVideoContainer,
                selectedVideoCodec = uiState.selectedVideoCodec,
                selectedAudioContainer = uiState.selectedAudioContainer,
                onToggleButtonPhoneMode = viewModel::toggleButtonPhoneMode,
                onSelectTab = viewModel::selectCategoryTab,
                onSelectVideo = viewModel::selectVideoFormat,
                onSelectVideoContainer = viewModel::selectVideoContainer,
                onSelectVideoCodec = viewModel::selectVideoCodec,
                onSelectAudio = viewModel::selectAudioFormat,
                onSelectAudioContainer = viewModel::selectAudioContainer,
                onTogglePlaylistEntry = viewModel::togglePlaylistItemSelection,
                onToggleSelectAllPlaylist = viewModel::toggleSelectAllPlaylist,
                onConfirmDownload = viewModel::startConfiguredDownload,
                onDismiss = viewModel::dismissBottomSheet
            )
        }
    }
}

private fun openVideoInRinoxOrDefault(context: Context, task: DownloadTask) {
    val path = task.outputFilePath
    if (path.isNullOrBlank() || !File(path).exists()) {
        Toast.makeText(context, "File not found on storage", Toast.LENGTH_SHORT).show()
        return
    }
    runCatching {
        val file = File(path)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val rinoxIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "video/*")
            setPackage("com.rinox.videoplayer")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val pm = context.packageManager
        if (rinoxIntent.resolveActivity(pm) != null) {
            context.startActivity(rinoxIntent)
        } else {
            val genericIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "video/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(genericIntent, "Play Video With"))
        }
    }.onFailure {
        Toast.makeText(context, "Unable to launch player", Toast.LENGTH_SHORT).show()
    }
}
