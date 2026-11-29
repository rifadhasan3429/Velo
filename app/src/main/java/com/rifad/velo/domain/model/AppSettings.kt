package com.rifad.velo.domain.model

enum class AppThemeMode(val label: String) {
    AMOLED_DARK("Pitch-Black AMOLED"),
    LIGHT("Clean Light"),
    SYSTEM("System Default")
}

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.AMOLED_DARK,
    val useDynamicColor: Boolean = false,
    val defaultButtonPhoneMode: Boolean = false,
    val downloadDirectory: String = "/storage/emulated/0/Download/Velo",
    val maxConcurrentDownloads: Int = 3,
    val aria2Connections: Int = 16,
    val embedThumbnailCover: Boolean = true,
    val autoClipboardDetect: Boolean = true,
    val cookiesConfigured: Boolean = false,
    val ytDlpVersion: String = "2026.11.15 (Ready)"
)
