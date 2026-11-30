package com.rifad.velo.data.engine

import android.content.Context
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

object VeloEngineInitializer {

    private val initMutex = Mutex()

    @Volatile
    private var isInitialized = false

    suspend fun ensureInitialized(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        if (isInitialized) return@withContext Result.success(Unit)

        initMutex.withLock {
            if (isInitialized) return@withContext Result.success(Unit)
            return@withContext runCatching {
                val appContext = context.applicationContext
                repairCorruptedYtDlpZipIfNeeded(appContext)
                YoutubeDL.getInstance().init(appContext)
                FFmpeg.getInstance().init(appContext)
                Aria2c.getInstance().init(appContext)
                isInitialized = true
            }
        }
    }

    private fun repairCorruptedYtDlpZipIfNeeded(context: Context) {
        runCatching {
            val baseDir = File(context.noBackupFilesDir, "youtubedl-android")
            val ytdlpBin = File(baseDir, "yt-dlp/yt-dlp")
            if (ytdlpBin.exists()) {
                val valid = runCatching {
                    ZipFile(ytdlpBin).use { it.entries().hasMoreElements() }
                }.getOrDefault(false)
                if (!valid) {
                    File(baseDir, "yt-dlp").deleteRecursively()
                }
            }
        }
    }
}
