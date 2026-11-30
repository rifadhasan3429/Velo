=== VELO PROJECT — COMPLETE ARCHITECTURAL & CODE HANDOFF (PART 1 OF 6) ===
তুমি আমার সিনিয়র Android Kotlin ও Jetpack Compose আর্কিটেক্ট। আমরা একসাথে "Velo" নামে একটি ফ্ল্যাগশিপ Open-Source Media Downloader অ্যাপ বানাচ্ছি (Seal + NewPipe + IDM-এর চেয়েও শক্তিশালী ও ফাস্ট)। নিচে আমার প্রজেক্টের শুরু (Phase 1) থেকে বর্তমান (Phase 6) পর্যন্ত প্রতিটি ফাইলের পূর্ণাঙ্গ কোড স্ট্রাকচার, ক্লাস সিগনেচার, ডেটা মডেল, UI স্টেট, এবং বাকি থাকা কাজগুলোর সম্পূর্ণ ব্লুপ্রিন্ট দেওয়া হলো। নতুন চ্যাটে কোনো কোড দেওয়ার আগে এই ৬টি পার্টের প্রতিটি নিয়ম ও সিগনেচার ১০০% হুবহু অনুসরণ করবে যাতে কম্পাইল এরর বা কনসিস্টেন্সি ব্রেক না হয়।

1. PROJECT METADATA & REPOSITORY:
- App Name: Velo (Subtitle: Open-Source Media Downloader)
- Package Name: com.rifad.velo
- GitHub Repository: RifadAhmed-dev/Velo
- CI/CD Build System: GitHub Actions workflow builds `Velo-v1.0.0-arm64-v8a.apk` automatically on every push to `main` and uploads it to GitHub Releases.
- Target Devices: Android 8.0 (API 26) to Android 15 (API 35), high refresh rate (90Hz/120Hz/144Hz) supported in MainActivity.
- Core Libraries in build.gradle.kts:
  * Jetpack Compose BOM + Material 3 + Material Icons Extended
  * ViewModel Compose + Lifecycle Runtime Compose
  * Kotlinx Coroutines Android
  * `com.github.yausername.youtubedl-android:library` (YoutubeDL)
  * `com.github.yausername.youtubedl-android:ffmpeg` (libffmpeg.so)
  * `com.github.yausername.youtubedl-android:aria2c` (Aria2c)

2. COMPLETE REPOSITORY DIRECTORY & FILE TREE (ALL EXISTING FILES):
- app/src/main/AndroidManifest.xml
- app/src/main/res/xml/file_paths.xml
- app/src/main/java/com/rifad/velo/VeloApplication.kt
- app/src/main/java/com/rifad/velo/MainActivity.kt
- app/src/main/java/com/rifad/velo/service/VeloDownloadService.kt
- app/src/main/java/com/rifad/velo/domain/model/MediaModels.kt
- app/src/main/java/com/rifad/velo/domain/model/DownloadModels.kt
- app/src/main/java/com/rifad/velo/domain/model/AppSettings.kt
- app/src/main/java/com/rifad/velo/domain/repository/VeloRepositories.kt
- app/src/main/java/com/rifad/velo/data/engine/VeloEngineInitializer.kt
- app/src/main/java/com/rifad/velo/data/engine/InnerTubeYouTubeExtractor.kt
- app/src/main/java/com/rifad/velo/data/engine/DirectSocialExtractor.kt
- app/src/main/java/com/rifad/velo/data/engine/PipedFallbackExtractor.kt
- app/src/main/java/com/rifad/velo/data/engine/RealMediaExtractor.kt
- app/src/main/java/com/rifad/velo/data/repository/RealVeloDownloadRepository.kt
- app/src/main/java/com/rifad/velo/ui/VeloViewModel.kt
- app/src/main/java/com/rifad/velo/ui/theme/Theme.kt
- app/src/main/java/com/rifad/velo/ui/components/DownloadConfigBottomSheet.kt
- app/src/main/java/com/rifad/velo/ui/components/MiniAudioPlayerBar.kt
- app/src/main/java/com/rifad/velo/ui/screens/HomeScreen.kt
- app/src/main/java/com/rifad/velo/ui/screens/DownloadsScreen.kt
- app/src/main/java/com/rifad/velo/ui/screens/SettingsScreen.kt
- (Note: ConverterScreen.kt was emptied/removed from navigation because direct format/bitrate conversion is built directly into DownloadConfigBottomSheet.kt).

3. MANIFEST, PERMISSIONS & FILEPROVIDER CONFIGURATION:
- Permissions declared in AndroidManifest.xml:
  * android.permission.INTERNET
  * android.permission.ACCESS_NETWORK_STATE
  * android.permission.WAKE_LOCK
  * android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
  * android.permission.FOREGROUND_SERVICE
  * android.permission.FOREGROUND_SERVICE_DATA_SYNC
  * android.permission.POST_NOTIFICATIONS
  * android.permission.WRITE_EXTERNAL_STORAGE (maxSdkVersion="28")
  * android.permission.READ_EXTERNAL_STORAGE (maxSdkVersion="32")
- Package Visibility `<queries>`:
  * `<package android:name="com.rinox.videoplayer" />` (User's own video player app "Rinox Video Player").
- MainActivity Configuration:
  * `android:launchMode="singleTop"`, `android:exported="true"`, `android:hardwareAccelerated="true"`.
  * Intent filters: `ACTION_MAIN` + `CATEGORY_LAUNCHER` AND `ACTION_SEND` + `CATEGORY_DEFAULT` (`text/plain`) for instant external share-sheet auto-fetch from YouTube, Facebook, Instagram, TikTok, and browsers.
- VeloDownloadService Configuration:
  * `android:enabled="true"`, `android:exported="false"`, `android:foregroundServiceType="dataSync"`.
- FileProvider Configuration:
  * `androidx.core.content.FileProvider` with `android:authorities="${applicationId}.fileprovider"` pointing to `@xml/file_paths` (`external-path` `.` and `cache-path` `.`).

4. APPLICATION ENTRY & DEPENDENCY INJECTION (VeloApplication.kt):
- `class VeloApplication : Application()` holds `lateinit var repository: RealVeloDownloadRepository`.
- Inside `onCreate()`, it instantiates `repository = RealVeloDownloadRepository(this)` and launches a background coroutine on `Dispatchers.IO` calling `VeloEngineInitializer.ensureInitialized(this@VeloApplication)` so the Python/yt-dlp/FFmpeg engine is pre-warmed silently on startup.
=== VELO PROJECT — DOMAIN MODELS & DATA STRUCTURES (PART 2 OF 6) ===
নিচের প্রতিটি ডেটা ক্লাস এবং Enum-এর নাম ও প্রোপার্টি টাইপ হুবহু অপরিবর্তিত রাখতে হবে—কারণ পুরো UI ও Repository এগুলোর ওপর নির্ভরশীল:

1. app/src/main/java/com/rifad/velo/domain/model/MediaModels.kt:
```kotlin
enum class MediaCategory {
    VIDEO, AUDIO, PLAYLIST
}

enum class VideoCodecPreference(val id: String, val label: String, val ytdlpSort: String) {
    H264("h264", "H.264 (AVC)", "vcodec:h264"),
    VP9("vp9", "VP9 (4K HDR)", "vcodec:vp9"),
    AV1("av1", "AV1 (8K/4K)", "vcodec:av01"),
    AUTO("auto", "Auto (Best)", "")
}

enum class VideoContainer(val ext: String, val label: String) {
    MP4("mp4", "MP4"),
    MKV("mkv", "MKV"),
    WEBM("webm", "WEBM"),
    AVI("avi", "AVI"),
    THREE_GP("3gp", "3GP"),
    MOV("mov", "MOV"),
    FLV("flv", "FLV")
}

enum class AudioContainer(val ext: String, val label: String) {
    MP3("mp3", "MP3"),
    M4A("m4a", "M4A"),
    OPUS("opus", "OPUS"),
    OGG("ogg", "OGG"),
    WAV("wav", "WAV"),
    FLAC("flac", "FLAC"),
    ALAC("alac", "ALAC"),
    AAC("aac", "AAC")
}

data class VideoFormatOption(
    val formatId: String,
    val resolutionLabel: String,
    val height: Int,
    val fps: Int,
    val codec: String,
    val container: VideoContainer,
    val estimatedSizeMb: Double,
    val isButtonPhonePreset: Boolean = false,
    val directStreamUrl: String? = null
)

data class AudioFormatOption(
    val formatId: String,
    val bitrateKbps: Int,
    val label: String,
    val container: AudioContainer,
    val estimatedSizeMb: Double,
    val isButtonPhoneMode: Boolean = false,
    val directStreamUrl: String? = null
)

data class PlaylistEntry(
    val id: String,
    val index: Int,
    val title: String,
    val durationFormatted: String,
    val url: String,
    val thumbnailUrl: String,
    val isSelected: Boolean = true
)

data class MediaMetadata(
    val id: String,
    val sourceUrl: String,
    val title: String,
    val uploader: String,
    val durationSeconds: Long,
    val durationFormatted: String,
    val thumbnailUrl: String,
    val platformName: String,
    val isPlaylist: Boolean = false,
    val videoFormats: List<VideoFormatOption> = emptyList(),
    val audioFormats: List<AudioFormatOption> = emptyList(),
    val playlistEntries: List<PlaylistEntry> = emptyList()
)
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
enum class AppThemeMode(val label: String) {
    AMOLED_DARK("AMOLED Dark"),
    MIDNIGHT_SLATE("Midnight Slate"),
    CLEAN_LIGHT("Clean Light"),
    SYSTEM("System Default")
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.AMOLED_DARK,
    val useDynamicColor: Boolean = false,
    val defaultButtonPhoneMode: Boolean = false,
    val defaultVideoResolutionHeight: Int = 1080,
    val defaultAudioBitrateKbps: Int = 128,
    val embedThumbnailCover: Boolean = true,
    val autoClipboardDetect: Boolean = true,
    val wifiMaxConcurrent: Int = 3,
    val mobileDataMaxConcurrent: Int = 1
)
=== VELO PROJECT — EXTRACTION & DOWNLOAD ENGINE INTERNALS (PART 3 OF 6) ===
এই অংশে আমাদের ব্যাকএন্ড ইঞ্জিন কীভাবে কাজ করে এবং কী কী অপ্টিমাইজেশন বসানো হয়েছে তা বিস্তারিত দেওয়া হলো:

1. VeloEngineInitializer.kt (Self-Healing Engine Init):
- Uses `Mutex` + `@Volatile private var isInitialized = false`.
- Before calling `YoutubeDL.getInstance().init(appContext)`, `FFmpeg.getInstance().init(appContext)`, and `Aria2c.getInstance().init(appContext)`, it runs `repairCorruptedYtDlpZipIfNeeded(appContext)`.
- Why: During in-app `updateYoutubeDL()`, if network drops mid-download, `no_backup/youtubedl-android/yt-dlp/yt-dlp` becomes a corrupted zip and throws `zipimport.ZipImportError: bad local file header`. Opening it with `ZipFile(ytdlpBin)` verifies validity and deletes `yt-dlp` folder recursively if corrupted so `YoutubeDL.init()` reinstalls a clean binary automatically.

2. InnerTubeYouTubeExtractor.kt (Fast Native YouTube Metadata):
- Detects `youtube.com` and `youtu.be` URLs (excluding `list=` playlists).
- Sends a direct HTTP POST to YouTube InnerTube `/youtubei/v1/player?prettyPrint=false` using client `ANDROID_VR` (`clientName = "ANDROID_VR"`, `clientVersion = "1.60.19"`, `X-YouTube-Client-Name = "28"`).
- Parses `adaptiveFormats` and `formats` to extract real `fps` (60fps), `AV1` (`av01`), `VP9` (`vp9`), `H.264`, and all resolutions (`144p`, `240p`, `360p`, `480p`, `720p HD`, `1080p FHD`, `2K QHD`, `4K UHD`, `8K HDR`) in ~1.5–2.5 seconds without spawning Python for metadata.

3. RealMediaExtractor.kt (Universal Fallback & Orchestrator):
- Strips tracking parameters like `?igsh=` and `?bqrl=`.
- Step 1: If single YouTube URL -> calls `innerTubeExtractor.extractUltraFast(cleanUrl)`.
- Step 2: If Facebook/Instagram/TikTok -> calls `directSocialExtractor.extractFast(cleanUrl)`.
- Step 3: Falls back to `yt-dlp --dump-single-json --ignore-no-formats-error --no-warnings --skip-download --no-check-certificates --flat-playlist --socket-timeout 8`.
  * For YouTube fallback: tries `player_client=tv_embedded`, then `ios`, then `PipedFallbackExtractor`.
  * For Instagram fallback: passes iPhone Safari User-Agent and `--add-header X-IG-App-ID:936619743392459` (and `--cookies` if `cookies.txt` exists in `context.filesDir`).

4. RealVeloDownloadRepository.kt (High-Speed Multi-Threaded Downloader):
- Implements `MediaExtractorRepository`, `DownloadManagerRepository`, `ConverterRepository`.
- StateFlows: `activeTasks: StateFlow<List<DownloadTask>>` and `completedTasks: StateFlow<List<DownloadTask>>`.
- Network Concurrency Limiter:
  * Checks `ConnectivityManager` (`TRANSPORT_WIFI` / `TRANSPORT_ETHERNET` vs Mobile Data).
  * `wifiMaxConcurrent` (1..5, default 3) and `mobileDataMaxConcurrent` (0..3, default 1; 0 means "Waiting for Wi-Fi...").
  * `waitForNetworkAndSlot(taskId)` holds extra queued tasks until an active worker slot opens.
- Separate Output Folders (`getVeloOutputDirectory(isVideo, subFolder)`):
  * Video downloads save to: `/storage/emulated/0/Download/Velo/Video/` (or `Download/Velo/Video/<PlaylistName>/`).
  * Audio downloads (and Legacy Button-Phone audio) save to: `/storage/emulated/0/Download/Velo/Audio/` (or `Download/Velo/Audio/<PlaylistName>/`).
  * Scans saved files via `MediaScannerConnection.scanFile()` so Gallery and Rinox Player see them immediately.
- Multi-Threaded `yt-dlp` Execution (`runYtDlpDirect`):
  * Uses `--concurrent-fragments 16` and `--http-chunk-size 10M` to bypass YouTube's single-connection throttling (giving 5–15 MB/s speed on both audio and video).
  * Video options: `-S vcodec:h264/vp9/av01` (if user picked a codec), `-f bestvideo[height<=H]+bestaudio/best[height<=H]/best`, and `--merge-output-format` (for mp4/mkv/webm) or `--recode-video` (for 3gp/avi/mov/flv).
  * Audio options: `-f bestaudio/best -x --audio-format <ext> --audio-quality <bitrate>K`, `--add-metadata`, `--embed-thumbnail` (for mp3 and m4a).
  * Legacy / Button-Phone Audio (`isButtonPhoneMode` or `bitrate <= 32`): `--postprocessor-args "ffmpeg:-threads 0 -ac 1 -ar 22050 -compression_level 9"` (converts a 1-hour lecture in ~45 seconds instead of 4 minutes).
  * Standard Audio: `--postprocessor-args "ffmpeg:-threads 0 -compression_level 7"`.
=== VELO PROJECT — UI LAYER, VIEWMODEL & SERVICE DETAILS (PART 4 OF 6) ===
এই অংশে আমাদের UI স্ক্রিন, ViewModel ফাংশন, থিম এবং ব্যাকগ্রাউন্ড সার্ভিসের সব ডিটেইলস দেওয়া হলো:

1. VeloViewModel.kt (`com.rifad.velo.ui.VeloViewModel`):
- Extends `AndroidViewModel(application)`, gets `repo = (application as VeloApplication).repository`.
- Exposes `uiState: StateFlow<VeloUiState>`, `activeTasks`, `completedTasks`.
- `VeloUiState` fields:
  * `urlInput`, `isFetching`, `fetchError`, `isButtonPhoneMode`, `fetchedMetadata`, `selectedTab`, `selectedVideoFormat`, `selectedAudioFormat`, `selectedVideoContainer` (default `VideoContainer.MP4`), `selectedVideoCodec` (default `VideoCodecPreference.H264`), `selectedAudioContainer` (default `AudioContainer.MP3`), `settings: AppSettings`, `statusBannerMessage`.
- Key ViewModel methods (DO NOT rename these):
  * `onUrlChanged(newUrl)`, `clearUrl()`, `toggleButtonPhoneMode(enabled)`, `fetchMediaInfo()`, `dismissBottomSheet()`
  * `selectCategoryTab(tab)`, `selectVideoFormat(format)`, `selectVideoContainer(container)`, `selectVideoCodec(codec)`, `selectAudioFormat(format)`, `selectAudioContainer(container)`
  * `togglePlaylistItemSelection(entryId)`, `toggleSelectAllPlaylist(selectAll)`, `startConfiguredDownload()`
  * `pauseTask(taskId)`, `resumeTask(taskId)`, `cancelTask(taskId)`, `cancelMultipleTasks(taskIds)`
  * `removeCompletedTask(taskId)`, `removeMultipleCompletedTasks(taskIds)`, `renameCompletedTask(taskId, newTitle)`
  * `updateThemeMode(mode)`, `updateDynamicColor(enabled)`, `updateDefaultButtonPhoneMode(enabled)`, `updateEmbedThumbnail(enabled)`, `updateAutoClipboard(enabled)`, `updateWifiMaxConcurrent(limit)`, `updateMobileDataMaxConcurrent(limit)`, `clearBannerMessage()`

2. VeloDownloadService.kt (`com.rifad.velo.service.VeloDownloadService`):
- Foreground Service (`FOREGROUND_SERVICE_TYPE_DATA_SYNC`) with `START_STICKY`.
- Acquires `PowerManager.PARTIAL_WAKE_LOCK` (`"Velo::BackgroundDownloadLock"`, 1-hour timeout) in `onCreate()` and releases it when `activeTasks` becomes empty.
- Observes `repo.activeTasks`:
  * Shows live progress notification on channel `"velo_downloads_channel"`.
  * When `primary.status == DownloadStatus.CONVERTING_FFMPEG`, displays `"Merging & Converting (FFmpeg)... 99%"`.
  * Stops foreground service automatically when `activeTasks.isEmpty()`.
- Observes `repo.completedTasks`:
  * Fires a separate persistent notification on channel `"velo_completed_channel"` titled `"Download Completed ✓"` with `title (formatBadge)` whenever a new task finishes.

3. Theme.kt (`com.rifad.velo.ui.theme.Theme.kt`):
- Defines `VeloAmoledDarkScheme` (`#000000` background, `#00E5FF` cyan primary, `#00E676` emerald secondary), `VeloMidnightSlateScheme` (`#0F172A` background), and `VeloLightScheme` (`#F8FAFC` background).
- Uses `SideEffect` with `WindowCompat.getInsetsController(window, view)` to set:
  * `controller.isAppearanceLightStatusBars = !isDark`
  * `controller.isAppearanceLightNavigationBars = !isDark`
  (Ensures phone clock, battery, and signal icons are dark on Clean Light/White theme and white on AMOLED Dark theme).

4. MainActivity.kt & UI Components:
- 3-Tab Bottom Navigation Bar: `Home` (0), `Downloads` (1, with active count Badge), `Settings` (2).
- `handleIncomingShare(intent)`: Extracts URL via `Regex("(https?://\\S+)")` from `Intent.ACTION_SEND` (`text/plain`), sets `viewModel.onUrlChanged(extractedUrl)` and calls `viewModel.fetchMediaInfo()`.
- `DownloadConfigBottomSheet.kt`:
  * Media header card + `"Legacy & Low-Bitrate Mode"` toggle card.
  * Category tabs (`Video`, `Audio`, and `Playlist (N)` if `metadata.isPlaylist`).
  * Video tab strips: Codec chips (`H.264 (AVC)`, `VP9 (4K HDR)`, `AV1 (8K/4K)`, `Auto (Best)`) + Container chips (`MP4`, `MKV`, `WEBM`, `AVI`, `3GP`, `MOV`, `FLV`).
  * Audio tab strip: Container chips (`MP3`, `M4A`, `OPUS`, `OGG`, `WAV`, `FLAC`, `ALAC`, `AAC`).
  * Playlist tab strip: Batch quality selector chips (`1080p`, `720p`, `480p`, `360p` or `32kbps MP3` in Legacy mode).
  * `LazyColumn` grid (`heightIn(max = 180.dp)`) so the bottom CTA button is always visible even inside floating share windows.
- `MiniAudioPlayerBar.kt`: Floating bottom `MediaPlayer` bar shown above `NavigationBar` when user taps any completed audio task.
- `openVideoInRinoxOrDefault(context, task)`: Uses `FileProvider.getUriForFile()` to launch `com.rinox.videoplayer` directly if installed, or falls back to `Intent.createChooser` for `video/*`.
- `DownloadsScreen.kt`: Active & Completed tabs, long-press multi-select mode, `Select All` toggle, batch delete, and rename dialog.
- `SettingsScreen.kt`: One-tap `YoutubeDL.getInstance().updateYoutubeDL(context, YoutubeDL.UpdateChannel.NIGHTLY)` updater, `Cookie Login Vault` (`cookies.txt` editor), GitHub Releases browser launcher, Wi-Fi (1-5) & Mobile Data (0-3) concurrency chips, `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` launcher, theme selector, and storage info.
=== VELO PROJECT — LESSONS LEARNED & REMAINING TASKS (PART 5 OF 6) ===
পরবর্তী ধাপে কাজ করার সময় নিচের বাস্তব অভিজ্ঞতা ও সমস্যাগুলো মাথায় রাখবে—যাতে একই ভুল দ্বিতীয়বার না হয়:

1. CRITICAL LESSONS LEARNED FROM DEVICE TESTING:
- Lesson 1 (Instagram Mobile Carrier IP Block):
  * Direct calls from mobile carrier IP to `instagram.com/graphql/query`, `?__a=1`, or `yt-dlp` without login get blocked with: `"ERROR: [Instagram] ... Requested content is not available, rate-limit reached or login required"`.
  * Also Instagram share URLs contain random tracking query strings like `?igsh=...`, `?bqrl=...`, `?gwpx=...`. Always strip everything from `?` onward (`url.substringBefore("?")`).
  * IMPORTANT USER REQUIREMENT: The user strictly does NOT want end-users to have to log in or manually hunt for cookies just to download public Instagram Reels/Posts. It must work out-of-the-box without login/cookies just like web downloaders (SnapInsta / FastDL / SaveIG) and Seal!
- Lesson 2 (Mobile Browser Copy-Paste URL Truncation):
  * When pasting code into GitHub's mobile web editor, raw `"https://domain.com/path"` literals sometimes get stripped or corrupted by mobile browser auto-formatting (e.g., turning `"https://www.youtube.com/youtubei/v1/player"` into `"https://youtube.com"`).
  * MANDATORY RULE: Always split URL strings in Kotlin code using `+` concatenation (e.g., `"https://" + "www.instagram.com" + "/reel/$shortcode/"`) so mobile browsers NEVER corrupt URLs!
- Lesson 3 (Single-Connection Throttling):
  * Downloading YouTube audio via a single `HttpURLConnection` throttled speed to `13 KB/s`. Routing both audio and video through `yt-dlp` with `--concurrent-fragments 16` and `--http-chunk-size 10M` achieved `5–15 MB/s` rocket speeds.

2. EXACT REMAINING TASKS TO IMPLEMENT NEXT:
- REMAINING TASK 1 — Zero-Login Cookie-Free Instagram & TikTok Extractor (`DirectSocialExtractor.kt` + `RealVeloDownloadRepository.kt`):
  * Upgrade `DirectSocialExtractor.kt` so public Instagram Reels, Posts, and TV links (`instagram.com/reel/...`, `instagram.com/p/...`, `instagram.com/reels/...`) work 100% WITHOUT login or cookies, even when mobile carrier IP is rate-limited.
  * Strategy: Clean the URL (`substringBefore("?")`), extract the shortcode, and query multiple independent public cloud/web resolver endpoints in fallback order (e.g., SnapInsta / SaveIG / FastDL / SSSInstagram / InDownloader public AJAX endpoints + `ddinstagram` / embed fallback) with proper `Referer`, `Origin`, and mobile Chrome headers to extract the direct `.mp4` CDN URL (`cdninstagram.com` / `fbcdn.net`).
  * Also ensure `RealVeloDownloadRepository.kt` downloads that resolved `directStreamUrl` cleanly for Instagram and TikTok (with proper `User-Agent` and `Referer` headers) so `yt-dlp` does not re-query the rate-limited `instagram.com` page URL!

- REMAINING TASK 2 — Persistent Download History (`RealVeloDownloadRepository.kt`):
  * Currently `_completedTasks` is only held in memory (`MutableStateFlow<List<DownloadTask>>(emptyList())`), so force-closing or restarting the app clears the Completed list and Recent Downloads on HomeScreen.
  * Implement lightweight JSON persistence (`File(context.filesDir, "velo_completed_history.json")`) using Android's built-in `org.json.JSONArray` & `JSONObject` (zero extra dependencies needed!).
  * Load saved tasks on `RealVeloDownloadRepository` initialization (filtering out any entry whose `outputFilePath` no longer exists on storage, or keeping valid entries) and save whenever a task completes, is renamed, or is deleted.

- REMAINING TASK 3 — True Pause & Resume Support (`RealVeloDownloadRepository.kt`):
  * Currently `pauseDownload(taskId)` calls `YoutubeDL.getInstance().destroyProcessById(taskId)` and cancels the coroutine job, while `resumeDownload(taskId)` only changes the status text to `"Resuming..."` without actually restarting the download!
  * Fix: Store active `DownloadRequest` objects in `private val requestStore = ConcurrentHashMap<String, DownloadRequest>()`.
  * Ensure `yt-dlp` uses `--continue` (`-c`) and `--no-overwrites` (or keeps `.part` files intact on pause).
  * When `resumeDownload(taskId)` is called, look up the saved `DownloadRequest` from `requestStore`, re-queue it through `waitForNetworkAndSlot(taskId)`, and resume `executeHighSpeedDownload(...)` from the existing `.part` file!
=== VELO PROJECT — CODE DELIVERY RULES & IMMEDIATE START COMMAND (PART 6 OF 6) ===
নতুন চ্যাটে তুমি আমাকে কোড দেওয়ার সময় নিচের প্রতিটি নিয়ম অক্ষরে অক্ষরে মেনে চলবে:

1. MANDATORY CODE DELIVERY RULES:
- Language & Tone: Friendly Bengali mixed with clear English technical terms (address me as "দোস্ত").
- Full File Replacements Only: Never give partial code snippets or `// ... rest of code` placeholders. Always give the COMPLETE file from `package ...` to the final closing brace `}`.
- Small Mobile-Friendly Parts: Split any file longer than ~110 lines into numbered parts (`PART 1 OF N`, `PART 2 OF N`, etc.) so I can copy-paste on my Android phone without browser lag or truncation.
- Explicit File Status Labels: Above every file path, clearly write either `(**UPDATE — আগের ফাইল**)` if modifying an existing file, or `(**NEW FILE — নতুন ফাইল বানাতে হবে**)` if creating a brand-new file.
- One-Tap Copy File Path: Always put the exact GitHub file path inside its own separate code block (e.g. `app/src/main/java/com/rifad/velo/...`).
- Safe URL Formatting: Never write raw `https://...` strings inside Kotlin code blocks—always concatenate them with `+` (e.g., `"https://" + "example.com" + "/api"`) so mobile browsers never strip or alter the URLs during copy-paste.
- Build Stability: Verify all imports, parameter names, and types against Parts 1–4 above so GitHub Actions compiles `Velo-v1.0.0-arm64-v8a.apk` on the very first try with zero errors.

2. IMMEDIATE ACTION FOR YOU RIGHT NOW:
এই ৬টি পার্টের পুরো আর্কিটেকচার ও রুলস তুমি পড়ে বুঝে নিয়েছ। এখন কোনো ভূমিকা বা প্রশ্ন না করে সরাসরি আমাদের বাকি থাকা **3টি টাস্কের মধ্যে ১ নম্বর টাস্ক — Task 1: Zero-Login Cookie-Free Instagram & TikTok Fix** শুরু করো:
- প্রথমে `DirectSocialExtractor.kt` (`UPDATE — আগের ফাইল`) এবং `RealVeloDownloadRepository.kt` (`UPDATE — আগের ফাইল`)-এর সম্পূর্ণ আপডেটেড কোড ছোট ছোট পার্টে দাও যাতে কোনো লগইন বা কুকি ছাড়াই পাবলিক Instagram Reels/Posts এবং TikTok ভিডিও মাখনের মতো ডাউনলোড হয়!
=== END OF MASTER HANDOFF ===
