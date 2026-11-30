package com.rifad.velo.ui.screens

import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rifad.velo.data.engine.VeloEngineInitializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
private data class ConverterPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val ext: String,
    val isLegacy: Boolean = false
)

@Composable
fun ConverterScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedFileName by remember { mutableStateOf<String?>(null) }
    var isConverting by remember { mutableStateOf(false) }
    var resultMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    val presets = remember {
        listOf(
            ConverterPreset("btn_mp3", "32kbps Button Phone MP3", "Mono 22kHz • Keypad & Speaker", "mp3", isLegacy = true),
            ConverterPreset("mp3_128", "128kbps Standard MP3", "Universal Stereo Audio", "mp3"),
            ConverterPreset("mp3_320", "320kbps Extreme MP3", "High-Definition Music", "mp3"),
            ConverterPreset("m4a_192", "192kbps AAC (M4A)", "Modern Mobile Audio", "m4a"),
            ConverterPreset("opus_128", "128kbps OPUS", "Crystal Clear Compressed", "opus"),
            ConverterPreset("flac_lossless", "Lossless FLAC", "Studio Master Audio", "flac"),
            ConverterPreset("wav_raw", "Uncompressed WAV", "Raw PCM Audio", "wav"),
            ConverterPreset("vid_3gp", "144p Button Phone 3GP", "Tiny Video for Feature Phones", "3gp", isLegacy = true),
            ConverterPreset("vid_avi", "240p Legacy AVI", "Car & Old DVD Players", "avi", isLegacy = true),
            ConverterPreset("vid_mp4", "Universal MP4 (H.264)", "Compatible Everywhere", "mp4")
        )
    }

    var selectedPreset by remember { mutableStateOf(presets.first()) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            pickedFileName = resolveFileName(context, uri)
            resultMessage = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text(
                text = "CONVERTER",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Instant FFmpeg Audio & Video Transcoder",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }

        // File Picker Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable { filePicker.launch(arrayOf("video/*", "audio/*")) },
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pickedFileName ?: "Tap to Select Video or Audio File",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (pickedFileName != null) "Ready to convert • Tap to change file"
                        else "Supports MP4, MKV, WEBM, MP3, M4A, WAV, FLAC, 3GP",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Text(
            text = "CHOOSE OUTPUT FORMAT",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            color = MaterialTheme.colorScheme.primary
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            presets.forEach { preset ->
                val active = selectedPreset.id == preset.id
                val accent = if (preset.isLegacy) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedPreset = preset },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        width = if (active) 1.6.dp else 1.dp,
                        color = if (active) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (preset.isLegacy) {
                            Icon(
                                imageVector = Icons.Rounded.Speaker,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (active) accent else MaterialTheme.colorScheme.surface
                        ) {
                            Text(
                                text = preset.ext.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = {
                val uri = pickedUri ?: return@Button
                scope.launch {
                    isConverting = true
                    resultMessage = null
                    isError = false
                    val res = runLocalConversion(context, uri, pickedFileName ?: "Velo_Converted", selectedPreset)
                    isConverting = false
                    res.onSuccess { savedPath ->
                        isError = false
                        resultMessage = "Saved to: $savedPath"
                    }.onFailure { err ->
                        isError = true
                        resultMessage = err.message ?: "Conversion failed"
                    }
                }
            },
            enabled = pickedUri != null && !isConverting,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (isConverting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Converting with FFmpeg...", fontWeight = FontWeight.Bold)
            } else {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Convert Now (${selectedPreset.ext.uppercase()})", fontWeight = FontWeight.Bold)
            }
        }

        if (resultMessage != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = resultMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun resolveFileName(context: Context, uri: Uri): String {
    var name = "Selected_Media"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && cursor.moveToFirst()) {
            name = cursor.getString(idx) ?: name
        }
    }
    return name
}

private suspend fun runLocalConversion(
    context: Context,
    inputUri: Uri,
    rawName: String,
    preset: ConverterPreset
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        VeloEngineInitializer.ensureInitialized(context)
        val tempIn = File(context.cacheDir, "conv_in_${System.currentTimeMillis()}")
        context.contentResolver.openInputStream(inputUri)?.use { input ->
            FileOutputStream(tempIn).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException("Cannot read selected file")

        val downloadsRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val outDir = File(downloadsRoot, "Velo").apply { if (!exists()) mkdirs() }
        val baseTitle = rawName.substringBeforeLast(".").replace(Regex("[\\\\/:*?\"<>|]"), "_").take(55)
        val outFile = File(outDir, "${baseTitle}_velo.${preset.ext}")

        val ffmpeg = File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so").absolutePath
        val cmd = when (preset.id) {
            "btn_mp3" -> listOf(ffmpeg, "-y", "-i", tempIn.absolutePath, "-vn", "-ac", "1", "-ar", "22050", "-b:a", "32k", outFile.absolutePath)
            "mp3_128" -> listOf(ffmpeg, "-y", "-i", tempIn.absolutePath, "-vn", "-b:a", "128k", outFile.absolutePath)
            "mp3_320" -> listOf(ffmpeg, "-y", "-i", tempIn.absolutePath, "-vn", "-b:a", "320k", outFile.absolutePath)
            "m4a_192" -> listOf(ffmpeg, "-y", "-i", tempIn.absolutePath, "-vn", "-c:a", "aac", "-b:a", "192k", outFile.absolutePath)
            "opus_128" -> listOf(ffmpeg, "-y", "-i", tempIn.absolutePath, "-vn", "-c:a", "libopus", "-b:a", "128k", outFile.absolutePath)
            "flac_lossless", "wav_raw" -> listOf(ffmpeg, "-y", "-i", tempIn.absolutePath, "-vn", outFile.absolutePath)
            "vid_3gp" -> listOf(ffmpeg, "-y", "-i", tempIn.absolutePath, "-vf", "scale=176:144", "-r", "24", "-b:v", "150k", "-ac", "1", "-ar", "22050", "-b:a", "32k", outFile.absolutePath)
            "vid_avi" -> listOf(ffmpeg, "-y", "-i", tempIn.absolutePath, "-vf", "scale=320:240", "-r", "24", "-b:v", "300k", "-ac", "1", "-ar", "22050", "-b:a", "64k", outFile.absolutePath)
            else -> listOf(ffmpeg, "-y", "-i", tempIn.absolutePath, "-c:v", "libx264", "-preset", "ultrafast", "-c:a", "aac", outFile.absolutePath)
        }

        val exit = ProcessBuilder(cmd).redirectErrorStream(true).start().waitFor()
        tempIn.delete()
        if (exit != 0 || !outFile.exists()) throw IllegalStateException("FFmpeg conversion failed")

        MediaScannerConnection.scanFile(context, arrayOf(outFile.absolutePath), null, null)
        "Download/Velo/${outFile.name}"
    }
}
