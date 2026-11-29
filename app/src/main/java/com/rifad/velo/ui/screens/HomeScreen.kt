package com.rifad.velo.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rifad.velo.domain.model.DownloadTask
import com.rifad.velo.ui.VeloUiState
private data class PlatformBadge(
    val name: String,
    val tag: String,
    val accent: Color,
    val icon: ImageVector
)

@Composable
fun HomeScreen(
    uiState: VeloUiState,
    recentDownloads: List<DownloadTask> = emptyList(),
    onUrlChanged: (String) -> Unit,
    onClearUrl: () -> Unit,
    onToggleButtonPhoneMode: (Boolean) -> Unit,
    onFetchClick: () -> Unit,
    onQuickPlayRecent: (DownloadTask) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    var detectedClipboardLink by remember { mutableStateOf("") }

    LaunchedEffect(uiState.settings.autoClipboardDetect) {
        if (uiState.settings.autoClipboardDetect) {
            val clip = clipboardManager.getText()?.text?.trim().orEmpty()
            if (clip.startsWith("http", ignoreCase = true) && clip != uiState.urlInput) {
                detectedClipboardLink = clip
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "velo_glow")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val platforms = remember {
        listOf(
            PlatformBadge("YouTube", "8K • HDR", Color(0xFFFF1744), Icons.Rounded.PlayArrow),
            PlatformBadge("Facebook", "HD Reels", Color(0xFF2979FF), Icons.Rounded.VideoLibrary),
            PlatformBadge("Instagram", "Audio/Vid", Color(0xFFFF4081), Icons.Rounded.AutoAwesome),
            PlatformBadge("TikTok", "No Watermark", Color(0xFF00E5FF), Icons.Rounded.MusicNote),
            PlatformBadge("X / Twitter", "60fps MP4", Color(0xFFE0E0E0), Icons.Rounded.Bolt),
            PlatformBadge("1,800+ Sites", "Universal", Color(0xFF00E676), Icons.Rounded.Public)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF04131C),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Flagship Top Header with Live Engine Telemetry Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .shadow(14.dp, RoundedCornerShape(16.dp), spotColor = Color(0xFF00E5FF))
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF00E5FF), Color(0xFF0066FF))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = Color(0xFF001018),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "VELO",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.5.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Ultimate Media Studio",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF00E5FF),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Live Telemetry Status Pill
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF0A1924),
                    border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF00E676).copy(alpha = pulseAlpha))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "16X TURBO",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF00E676)
                        )
                    }
                }
            }
            // 2. Smart Clipboard Radar Banner (Appears when link is in clipboard)
            AnimatedVisibility(
                visible = detectedClipboardLink.isNotBlank() && uiState.urlInput != detectedClipboardLink,
                enter = fadeIn() + slideInVertically()
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onUrlChanged(detectedClipboardLink)
                            detectedClipboardLink = ""
                            onFetchClick()
                        },
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF092230),
                    border = BorderStroke(1.2.dp, Color(0xFF00E5FF).copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF00E5FF).copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = Color(0xFF00E5FF)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Copied Link Detected • Tap to Fetch",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF00E5FF)
                            )
                            Text(
                                text = detectedClipboardLink,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            // 3. Dedicated Button Phone Studio Console (Mother's 32kbps Voice Saver)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleButtonPhoneMode(!uiState.isButtonPhoneMode) },
                shape = RoundedCornerShape(24.dp),
                color = if (uiState.isButtonPhoneMode) Color(0xFF042218) else Color(0xFF0E1420),
                border = BorderStroke(
                    width = if (uiState.isButtonPhoneMode) 2.dp else 1.dp,
                    brush = if (uiState.isButtonPhoneMode) {
                        Brush.horizontalGradient(listOf(Color(0xFF00E676), Color(0xFF00E5FF)))
                    } else {
                        Brush.horizontalGradient(
                            listOf(Color(0xFF263248), Color(0xFF1A2233))
                        )
                    }
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (uiState.isButtonPhoneMode) Color(0xFF00E676).copy(alpha = 0.2f)
                                    else Color(0xFF1A2336)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhoneAndroid,
                                contentDescription = null,
                                tint = if (uiState.isButtonPhoneMode) Color(0xFF00E676) else Color(0xFF00E5FF),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Button Phone Voice Studio",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = "Converts 50-min Waz to keypad MP3 in 3-5s",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF9FB0C7)
                            )
                        }
                        Switch(
                            checked = uiState.isButtonPhoneMode,
                            onCheckedChange = onToggleButtonPhoneMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF002414),
                                checkedTrackColor = Color(0xFF00E676)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Technical Spec Badges Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecChip(text = "32kbps MP3", active = uiState.isButtonPhoneMode)
                        SpecChip(text = "MONO 22kHz", active = uiState.isButtonPhoneMode)
                        SpecChip(text = "~11 MB / 50m", active = uiState.isButtonPhoneMode)
                    }
                }
            }
            // 4. Glassmorphic Command Input Console
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF0D131F),
                border = BorderStroke(
                    width = 1.2.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFF00E5FF).copy(alpha = 0.45f),
                            Color(0xFF1F2A40)
                        )
                    )
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Media Stream Extractor",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "2-3s Fast Fetch",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF00E676),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedTextField(
                        value = uiState.urlInput,
                        onValueChange = onUrlChanged,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = "Paste video, audio, or playlist URL...",
                                color = Color(0xFF6E809B)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF070B12),
                            unfocusedContainerColor = Color(0xFF070B12),
                            focusedBorderColor = Color(0xFF00E5FF),
                            unfocusedBorderColor = Color(0xFF233047),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        trailingIcon = {
                            if (uiState.urlInput.isNotEmpty()) {
                                IconButton(onClick = onClearUrl) {
                                    Icon(
                                        Icons.Rounded.Clear,
                                        contentDescription = "Clear",
                                        tint = Color(0xFF9FB0C7)
                                    )
                                }
                            }
                        }
                    )

                    if (uiState.fetchError != null) {
                        Text(
                            text = uiState.fetchError,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFF5252)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    val pasted = clipboardManager.getText()?.text.orEmpty()
                                    if (pasted.isNotBlank()) onUrlChanged(pasted)
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF151E2E),
                            border = BorderStroke(1.dp, Color(0xFF2A3954))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.ContentPaste,
                                    contentDescription = null,
                                    tint = Color(0xFF00E5FF),
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Paste",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Button(
                            onClick = onFetchClick,
                            enabled = !uiState.isFetching,
                            modifier = Modifier
                                .weight(1.6f)
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (uiState.isButtonPhoneMode) Color(0xFF00E676)
                                else Color(0xFF00E5FF),
                                contentColor = Color(0xFF00141A)
                            )
                        ) {
                            if (uiState.isFetching) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = Color(0xFF00141A)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Extracting...", fontWeight = FontWeight.Black)
                            } else {
                                Icon(
                                    Icons.Rounded.Download,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Analyze & Fetch", fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }
            }
            // 5. Supported Platforms Matrix Grid (2 Columns x 3 Rows)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SUPPORTED ECOSYSTEMS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = Color(0xFF8FA3BF)
                    )
                    Text(
                        text = "144p 3GP → 8K 120fps",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF00E5FF),
                        fontWeight = FontWeight.Bold
                    )
                }

                platforms.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { badge ->
                            PlatformCard(
                                badge = badge,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
            // 6. Recent Downloads Quick Strip
            if (recentDownloads.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "RECENTLY SAVED",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = Color(0xFF8FA3BF)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        items(recentDownloads.take(5), key = { it.id }) { item ->
                            Surface(
                                modifier = Modifier
                                    .width(240.dp)
                                    .clickable { onQuickPlayRecent(item) },
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFF0E1420),
                                border = BorderStroke(1.dp, Color(0xFF223047))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = Color(0xFF00E676),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = item.formatBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF00E5FF),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
@Composable
private fun SpecChip(text: String, active: Boolean) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (active) Color(0xFF00E676).copy(alpha = 0.16f) else Color(0xFF162033),
        border = BorderStroke(
            1.dp,
            if (active) Color(0xFF00E676).copy(alpha = 0.5f) else Color(0xFF26344D)
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (active) Color(0xFF00E676) else Color(0xFF9FB0C7),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}
@Composable
private fun PlatformCard(
    badge: PlatformBadge,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0D131F),
        border = BorderStroke(1.dp, badge.accent.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badge.accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = badge.icon,
                    contentDescription = null,
                    tint = badge.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = badge.name,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = badge.tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = badge.accent
                )
            }
        }
    }
}
