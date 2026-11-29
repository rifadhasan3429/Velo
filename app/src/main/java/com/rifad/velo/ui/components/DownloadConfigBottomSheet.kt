package com.rifad.velo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rifad.velo.domain.model.AudioFormatOption
import com.rifad.velo.domain.model.MediaCategory
import com.rifad.velo.domain.model.MediaMetadata
import com.rifad.velo.domain.model.VideoFormatOption
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadConfigBottomSheet(
    metadata: MediaMetadata,
    isButtonPhoneMode: Boolean,
    selectedTab: MediaCategory,
    selectedVideoFormat: VideoFormatOption?,
    selectedAudioFormat: AudioFormatOption?,
    onToggleButtonPhoneMode: (Boolean) -> Unit,
    onSelectTab: (MediaCategory) -> Unit,
    onSelectVideo: (VideoFormatOption) -> Unit,
    onSelectAudio: (AudioFormatOption) -> Unit,
    onTogglePlaylistEntry: (String) -> Unit,
    onToggleSelectAllPlaylist: (Boolean) -> Unit,
    onConfirmDownload: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF090E17),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Cinematic Media Preview Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0E1524),
                border = BorderStroke(1.dp, Color(0xFF1F2D45))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 76.dp, height = 58.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF00E5FF).copy(alpha = 0.25f), Color(0xFF0055FF).copy(alpha = 0.35f))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (metadata.isPlaylist) Icons.Rounded.PlaylistPlay else Icons.Rounded.PlayCircleFilled,
                            contentDescription = null,
                            tint = Color(0xFF00E5FF),
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF00E5FF).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = metadata.platformName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF00E5FF),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = metadata.durationFormatted,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00E676)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = metadata.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = metadata.uploader,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF8FA3BF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            // 2. Quick Button Phone 32kbps Voice Saver Strip
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleButtonPhoneMode(!isButtonPhoneMode) },
                shape = RoundedCornerShape(16.dp),
                color = if (isButtonPhoneMode) Color(0xFF05261B) else Color(0xFF0E1524),
                border = BorderStroke(
                    width = if (isButtonPhoneMode) 1.6.dp else 1.dp,
                    color = if (isButtonPhoneMode) Color(0xFF00E676) else Color(0xFF223047)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = if (isButtonPhoneMode) Color(0xFF00E676) else Color(0xFF8FA3BF),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Button Phone Mode (32kbps Voice Saver)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isButtonPhoneMode) Color(0xFF00E676) else Color.White
                        )
                        Text(
                            text = "Mono 22kHz MP3 • Ultra-fast 3-5s conversion",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF8FA3BF)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isButtonPhoneMode) Color(0xFF00E676) else Color(0xFF1A2436)
                    ) {
                        Text(
                            text = if (isButtonPhoneMode) "ON" else "OFF",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = if (isButtonPhoneMode) Color(0xFF001A10) else Color(0xFF8FA3BF),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            // 3. Custom Pill Category Selector
            val tabs = buildList {
                add(Triple(MediaCategory.VIDEO, "Video", Icons.Rounded.VideoLibrary))
                add(Triple(MediaCategory.AUDIO, "Audio", Icons.Rounded.Audiotrack))
                if (metadata.isPlaylist) {
                    add(Triple(MediaCategory.PLAYLIST, "Playlist (${metadata.playlistEntries.size})", Icons.Rounded.PlaylistPlay))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0E1524))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEach { (category, label, icon) ->
                    val active = selectedTab == category
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTab(category) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) Color(0xFF00E5FF) else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) Color(0xFF00141A) else Color(0xFF8FA3BF),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (active) Color(0xFF00141A) else Color(0xFF9FB0C7),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            // 4. Resolution / Bitrate Matrix Grid & Playlist List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                when (selectedTab) {
                    MediaCategory.VIDEO -> {
                        items(metadata.videoFormats.chunked(2)) { rowOptions ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowOptions.forEach { option ->
                                    VideoGridCard(
                                        option = option,
                                        isSelected = selectedVideoFormat?.formatId == option.formatId,
                                        onClick = { onSelectVideo(option) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowOptions.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    MediaCategory.AUDIO -> {
                        items(metadata.audioFormats.chunked(2)) { rowOptions ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowOptions.forEach { option ->
                                    AudioGridCard(
                                        option = option,
                                        isSelected = selectedAudioFormat?.formatId == option.formatId,
                                        onClick = { onSelectAudio(option) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowOptions.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                    MediaCategory.PLAYLIST -> {
                        item {
                            val allSelected = metadata.playlistEntries.all { it.isSelected }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val count = metadata.playlistEntries.count { it.isSelected }
                                Text(
                                    text = "$count of ${metadata.playlistEntries.size} items selected",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF00E5FF)
                                )
                                TextButton(onClick = { onToggleSelectAllPlaylist(!allSelected) }) {
                                    Text(
                                        text = if (allSelected) "Deselect All" else "Select All",
                                        color = Color(0xFF00E676),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        items(metadata.playlistEntries) { entry ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onTogglePlaylistEntry(entry.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (entry.isSelected) Color(0xFF0D1E2E) else Color(0xFF0E1524),
                                border = BorderStroke(
                                    1.dp,
                                    if (entry.isSelected) Color(0xFF00E5FF).copy(alpha = 0.5f) else Color(0xFF1F2B40)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = entry.isSelected,
                                        onCheckedChange = { onTogglePlaylistEntry(entry.id) },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = Color(0xFF00E5FF),
                                            checkmarkColor = Color(0xFF00141A)
                                        )
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${entry.index}. ${entry.title}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Duration: ${entry.durationFormatted}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF8FA3BF)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // 5. Glowing Primary Download Action Button
            Button(
                onClick = onConfirmDownload,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isButtonPhoneMode) Color(0xFF00E676) else Color(0xFF00E5FF),
                    contentColor = Color(0xFF00141A)
                )
            ) {
                Icon(
                    imageVector = if (isButtonPhoneMode) Icons.Rounded.Bolt else Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val ctaLabel = when {
                    selectedTab == MediaCategory.PLAYLIST -> {
                        val count = metadata.playlistEntries.count { it.isSelected }
                        "Download $count Items (${if (isButtonPhoneMode) "32kbps MP3" else "Batch"})"
                    }
                    isButtonPhoneMode -> "Convert & Save 32kbps Voice MP3"
                    selectedTab == MediaCategory.AUDIO -> "Download ${selectedAudioFormat?.bitrateKbps ?: 128}kbps ${selectedAudioFormat?.container?.ext?.uppercase() ?: "MP3"}"
                    else -> "Download ${selectedVideoFormat?.resolutionLabel ?: "1080p"} ${selectedVideoFormat?.fps ?: 60}fps"
                }
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}
@Composable
private fun VideoGridCard(
    option: VideoFormatOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (option.isButtonPhonePreset) Color(0xFF00E676) else Color(0xFF00E5FF)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) accent.copy(alpha = 0.16f) else Color(0xFF0E1524),
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 1.dp,
            color = if (isSelected) accent else Color(0xFF1F2B40)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = option.resolutionLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) accent else Color(0xFF4B5D78),
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = "${option.fps}fps • ${option.container.ext.uppercase()} • ${option.codec}",
                style = MaterialTheme.typography.labelSmall,
                color = if (option.isButtonPhonePreset) Color(0xFF00E676) else Color(0xFF8FA3BF),
                maxLines = 1
            )

            Text(
                text = "${String.format("%.1f", option.estimatedSizeMb)} MB",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
        }
    }
}
@Composable
private fun AudioGridCard(
    option: AudioFormatOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (option.isButtonPhoneMode) Color(0xFF00E676) else Color(0xFF00E5FF)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) accent.copy(alpha = 0.16f) else Color(0xFF0E1524),
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 1.dp,
            color = if (isSelected) accent else Color(0xFF1F2B40)
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (option.bitrateKbps >= 1000) "FLAC" else "${option.bitrateKbps}kbps",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) accent else Color(0xFF4B5D78),
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = if (option.isButtonPhoneMode) "Keypad Voice" else option.container.ext.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = if (option.isButtonPhoneMode) Color(0xFF00E676) else Color(0xFF8FA3BF),
                maxLines = 1
            )

            Text(
                text = "${String.format("%.1f", option.estimatedSizeMb)} MB",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
        }
    }
}
// End of DownloadConfigBottomSheet.kt - Flagship Matrix UI
