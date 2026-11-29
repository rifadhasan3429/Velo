package com.rifad.velo.domain.model

enum class MediaCategory {
    VIDEO, AUDIO, PLAYLIST
}

enum class VideoContainer(val ext: String, val label: String) {
    MP4("mp4", "MP4"),
    MKV("mkv", "MKV"),
    WEBM("webm", "WEBM"),
    THREE_GP("3gp", "3GP (Button Phone)"),
    AVI("avi", "AVI (Legacy Player)")
}

enum class AudioContainer(val ext: String, val label: String) {
    MP3("mp3", "MP3"),
    M4A("m4a", "M4A / AAC"),
    OPUS("opus", "OPUS"),
    WAV("wav", "WAV"),
    FLAC("flac", "FLAC (Lossless)")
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
