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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rifad.velo.domain.model.AudioContainer
import com.rifad.velo.domain.model.AudioFormatOption
import com.rifad.velo.domain.model.MediaCategory
import com.rifad.velo.domain.model.MediaMetadata
import com.rifad.velo.domain.model.VideoCodecPreference
import com.rifad.velo.domain.model.VideoContainer
import com.rifad.velo.domain.model.VideoFormatOption
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadConfigBottomSheet(
    metadata: MediaMetadata,
    isButtonPhoneMode: Boolean,
    selectedTab: MediaCategory,
    selectedVideoFormat: VideoFormatOption?,
    selectedAudioFormat: AudioFormatOption?,
    selectedVideoContainer: VideoContainer,
    selectedVideoCodec: VideoCodecPreference,
    selectedAudioContainer: AudioContainer,
    onToggleButtonPhoneMode: (Boolean) -> Unit,
    onSelectTab: (MediaCategory) -> Unit,
    onSelectVideo: (VideoFormatOption) -> Unit,
    onSelectVideoContainer: (VideoContainer) -> Unit,
    onSelectVideoCodec: (VideoCodecPreference) -> Unit,
    onSelectAudio: (AudioFormatOption) -> Unit,
    onSelectAudioContainer: (AudioContainer) -> Unit,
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
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(15.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 62.dp, height = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (metadata.isPlaylist) Icons.Rounded.PlaylistPlay else Icons.Rounded.PlayCircleFilled,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = metadata.platformName.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "• ${metadata.durationFormatted}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Text(
                            text = metadata.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val nextState = !isButtonPhoneMode
                        onToggleButtonPhoneMode(nextState)
                        if (nextState) {
                            metadata.videoFormats.firstOrNull { it.isButtonPhonePreset }?.let { onSelectVideo(it) }
                            metadata.audioFormats.firstOrNull { it.bitrateKbps == 32 }?.let { onSelectAudio(it) }
                        }
                    },
                shape = RoundedCornerShape(13.dp),
                color = if (isButtonPhoneMode) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = if (isButtonPhoneMode) 1.5.dp else 1.dp,
                    color = if (isButtonPhoneMode) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Speaker,
                        contentDescription = null,
                        tint = if (isButtonPhoneMode) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Legacy & Low-Bitrate Mode",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Bluetooth speakers, car audio & button phones",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isButtonPhoneMode) MaterialTheme.colorScheme.secondary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    ) {
                        Text(
                            text = if (isButtonPhoneMode) "ON" else "OFF",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isButtonPhoneMode) MaterialTheme.colorScheme.onSecondary
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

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
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEach { (category, label, icon) ->
                    val active = selectedTab == category
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { onSelectTab(category) },
                        shape = RoundedCornerShape(9.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (active) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            if (selectedTab == MediaCategory.VIDEO) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(VideoCodecPreference.entries) { codec ->
                        val active = selectedVideoCodec == codec
                        FilterChipPill(
                            label = codec.label,
                            selected = active,
                            onClick = { onSelectVideoCodec(codec) }
                        )
                    }
                }
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(VideoContainer.entries) { container ->
                        val active = selectedVideoContainer == container
                        FilterChipPill(
                            label = container.label,
                            selected = active,
                            onClick = { onSelectVideoContainer(container) }
                        )
                    }
                }
            } else if (selectedTab == MediaCategory.AUDIO) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(AudioContainer.entries) { container ->
                        val active = selectedAudioContainer == container
                        FilterChipPill(
                            label = container.label,
                            selected = active,
                            onClick = { onSelectAudioContainer(container) }
                        )
                    }
                }
            } else if (selectedTab == MediaCategory.PLAYLIST) {
                // Batch Quality Strip for Playlist (Pick Video Resolution OR Audio Bitrate)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isButtonPhoneMode) {
                        items(metadata.audioFormats.take(5)) { aud ->
                            FilterChipPill(
                                label = "${aud.bitrateKbps}kbps MP3",
                                selected = selectedAudioFormat?.formatId == aud.formatId,
                                onClick = { onSelectAudio(aud) }
                            )
                        }
                    } else {
                        items(metadata.videoFormats) { vid ->
                            FilterChipPill(
                                label = "${vid.resolutionLabel} ${selectedVideoContainer.label}",
                                selected = selectedVideoFormat?.formatId == vid.formatId,
                                onClick = { onSelectVideo(vid) }
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp),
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
                                        selectedContainer = selectedVideoContainer,
                                        selectedCodec = selectedVideoCodec,
                                        isSelected = selectedVideoFormat?.formatId == option.formatId,
                                        onClick = { onSelectVideo(option) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowOptions.size == 1) Spacer(modifier = Modifier.weight(1f))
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
                                        selectedContainer = selectedAudioContainer,
                                        isSelected = selectedAudioFormat?.formatId == option.formatId,
                                        onClick = { onSelectAudio(option) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowOptions.size == 1) Spacer(modifier = Modifier.weight(1f))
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
                                    text = "$count of ${metadata.playlistEntries.size} selected",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = { onToggleSelectAllPlaylist(!allSelected) }) {
                                    Text(if (allSelected) "Deselect All" else "Select All")
                                }
                            }
                        }

                        items(metadata.playlistEntries) { entry ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onTogglePlaylistEntry(entry.id) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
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
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = entry.durationFormatted,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Button(
                onClick = onConfirmDownload,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(imageVector = Icons.Rounded.Download, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                val ctaLabel = when {
                    selectedTab == MediaCategory.PLAYLIST -> {
                        val count = metadata.playlistEntries.count { it.isSelected }
                        val qTag = if (isButtonPhoneMode) "${selectedAudioFormat?.bitrateKbps ?: 32}kbps MP3"
                        else "${selectedVideoFormat?.resolutionLabel ?: "1080p"} ${selectedVideoContainer.label}"
                        "Download $count Items ($qTag)"
                    }
                    selectedTab == MediaCategory.AUDIO ->
                        "Download ${selectedAudioFormat?.bitrateKbps ?: 128}kbps ${selectedAudioContainer.label}"
                    else ->
                        "Download ${selectedVideoFormat?.resolutionLabel ?: "1080p"} ${selectedVideoContainer.label}"
                }
                Text(text = ctaLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable { onClick() },
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun VideoGridCard(
    option: VideoFormatOption,
    selectedContainer: VideoContainer,
    selectedCodec: VideoCodecPreference,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (option.isButtonPhonePreset) MaterialTheme.colorScheme.secondary
    else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 1.dp,
            color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = option.resolutionLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
            val displayContainer = if (isSelected) selectedContainer.label else option.container.label
            val displayCodec = if (isSelected && selectedCodec != VideoCodecPreference.AUTO) selectedCodec.name else option.codec
            Text(
                text = "${option.fps}fps • $displayCodec • $displayContainer",
                style = MaterialTheme.typography.labelSmall,
                color = if (option.isButtonPhonePreset) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = "${String.format("%.1f", option.estimatedSizeMb)} MB",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun AudioGridCard(
    option: AudioFormatOption,
    selectedContainer: AudioContainer,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (option.isButtonPhoneMode) MaterialTheme.colorScheme.secondary
    else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 1.dp,
            color = if (isSelected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (option.bitrateKbps >= 1000) "Lossless" else "${option.bitrateKbps}kbps",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
            val fmtLabel = if (isSelected) selectedContainer.label else option.container.label
            Text(
                text = if (option.isButtonPhoneMode) "$fmtLabel • Speaker/Keypad" else fmtLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (option.isButtonPhoneMode) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = "${String.format("%.1f", option.estimatedSizeMb)} MB",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}
