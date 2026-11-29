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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (metadata.isPlaylist) Icons.Rounded.PlaylistPlay else Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = metadata.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${metadata.uploader} • ${metadata.durationFormatted}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FilterChip(
                selected = isButtonPhoneMode,
                onClick = { onToggleButtonPhoneMode(!isButtonPhoneMode) },
                label = {
                    Text(
                        text = "Button Phone Mode (32kbps Voice Saver • 3-5s)",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            )

            Spacer(modifier = Modifier.height(8.dp))
            val tabs = buildList {
                add(MediaCategory.VIDEO to "Video")
                add(MediaCategory.AUDIO to "Audio")
                if (metadata.isPlaylist) {
                    add(MediaCategory.PLAYLIST to "Playlist (${metadata.playlistEntries.size})")
                }
            }

            val currentTabIndex = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)

            TabRow(
                selectedTabIndex = currentTabIndex,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                tabs.forEachIndexed { index, (category, label) ->
                    Tab(
                        selected = currentTabIndex == index,
                        onClick = { onSelectTab(category) },
                        text = { Text(text = label, fontWeight = FontWeight.SemiBold) },
                        icon = {
                            Icon(
                                imageVector = when (category) {
                                    MediaCategory.VIDEO -> Icons.Rounded.VideoLibrary
                                    MediaCategory.AUDIO -> Icons.Rounded.Audiotrack
                                    MediaCategory.PLAYLIST -> Icons.Rounded.PlaylistPlay
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                when (selectedTab) {
                    MediaCategory.VIDEO -> {
                        items(metadata.videoFormats) { option ->
                            val isSelected = selectedVideoFormat?.formatId == option.formatId
                            FormatOptionRow(
                                title = "${option.resolutionLabel} • ${option.fps}fps (${option.container.ext.uppercase()})",
                                subtitle = "Codec: ${option.codec}" + if (option.isButtonPhonePreset) " • Keypad Friendly" else "",
                                sizeLabel = "${String.format("%.1f", option.estimatedSizeMb)} MB",
                                isHighlighted = option.isButtonPhonePreset,
                                isSelected = isSelected,
                                onClick = { onSelectVideo(option) }
                            )
                        }
                    }

                    MediaCategory.AUDIO -> {
                        items(metadata.audioFormats) { option ->
                            val isSelected = selectedAudioFormat?.formatId == option.formatId
                            FormatOptionRow(
                                title = option.label,
                                subtitle = "Format: ${option.container.label}",
                                sizeLabel = "${String.format("%.1f", option.estimatedSizeMb)} MB",
                                isHighlighted = option.isButtonPhoneMode,
                                isSelected = isSelected,
                                onClick = { onSelectAudio(option) }
                            )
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
                                    text = "$count of ${metadata.playlistEntries.size} selected",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                TextButton(onClick = { onToggleSelectAllPlaylist(!allSelected) }) {
                                    Text(if (allSelected) "Deselect All" else "Select All")
                                }
                            }
                            HorizontalDivider()
                        }
                        items(metadata.playlistEntries) { entry ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onTogglePlaylistEntry(entry.id) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = entry.isSelected,
                                        onCheckedChange = { onTogglePlaylistEntry(entry.id) }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${entry.index}. ${entry.title}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Duration: ${entry.durationFormatted}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onConfirmDownload,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isButtonPhoneMode) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(imageVector = Icons.Rounded.Download, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                val ctaLabel = when {
                    selectedTab == MediaCategory.PLAYLIST -> {
                        val count = metadata.playlistEntries.count { it.isSelected }
                        "Download $count Items (${if (isButtonPhoneMode) "32kbps MP3" else "Batch"})"
                    }
                    isButtonPhoneMode -> "Convert & Save 32kbps Voice MP3"
                    selectedTab == MediaCategory.AUDIO -> "Download Audio (${selectedAudioFormat?.bitrateKbps ?: 128}kbps)"
                    else -> "Download Video (${selectedVideoFormat?.resolutionLabel ?: "1080p"})"
                }
                Text(text = ctaLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FormatOptionRow(
    title: String,
    subtitle: String,
    sizeLabel: String,
    isHighlighted: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isHighlighted -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isHighlighted) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = sizeLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
