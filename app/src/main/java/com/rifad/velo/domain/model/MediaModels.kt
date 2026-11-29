package com.rifad.velo.domain.model

enum class MediaCategory {
    VIDEO,
    AUDIO,
    PLAYLIST
}

enum class VideoContainer(val ext: String, val label: String, val isButtonPhoneFriendly: Boolean = false) {
    MP4("mp4", "MP4 (Universal)"),
    THREE_GP("3gp", "3GP (Button Phone)", isButtonPhoneFriendly = true),
    AVI("avi", "AVI (Classic/Keypad)", isButtonPhoneFriendly = true),
    MKV("mkv", "MKV (High Quality)")
}

enum class AudioContainer(val ext: String, val label: String) {
    MP3("mp3", "MP3 (Universal)"),
    M4A("m4a", "M4A (AAC)"),
    OPUS("opus", "OPUS (Compact)"),
    WAV("wav", "WAV (Uncompressed)"),
    FLAC("flac", "FLAC (Studio Lossless)")
}

data class VideoFormatOption(
    val formatId: String,
    val resolutionLabel: String, // e.g., "144p", "240p", "360p", "720p", "1080p", "2K", "4K", "8K"
    val height: Int,
    val fps: Int, // 24, 30, 60, 120
    val codec: String, // "H.264", "VP9", "AV1", "H.263"
    val container: VideoContainer,
    val estimatedSizeMb: Double,
    val isButtonPhonePreset: Boolean = false
)

data class AudioFormatOption(
    val formatId: String,
    val bitrateKbps: Int, // 16, 24, 32, 48, 64, 128, 192, 320, 1411
    val label: String,
    val container: AudioContainer,
    val estimatedSizeMb: Double,
    val isButtonPhoneMode: Boolean = false // -vn -ac 1 -ar 22050 -b:a 32k -f mp3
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
