package com.rifad.velo.domain.model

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
