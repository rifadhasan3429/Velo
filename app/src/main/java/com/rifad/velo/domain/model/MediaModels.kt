package com.rifad.velo.domain.model

enum class MediaCategory {
    VIDEO, AUDIO, PLAYLIST
}

enum class VideoCodecPreference(val id: String, val label: String, val ytdlpSort: String) {
    AUTO("auto", "Auto (Best)", ""),
    AV1("av1", "AV1 (8K/4K)", "vcodec:av01"),
    VP9("vp9", "VP9 (4K HDR)", "vcodec:vp9"),
    H264("h264", "H.264 (AVC)", "vcodec:h264")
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
