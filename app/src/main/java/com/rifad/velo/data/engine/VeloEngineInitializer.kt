package com.rifad.velo.data.engine

import android.content.Context
import com.yausername.aria2c.Aria2c
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object VeloEngineInitializer {

    private val initMutex = Mutex()
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var isInitialized = false

    @Volatile
    private var updateTriggered = false

    suspend fun ensureInitialized(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        if (isInitialized) return@withContext Result.success(Unit)

        initMutex.withLock {
            if (isInitialized) return@withContext Result.success(Unit)
            return@withContext runCatching {
                val appContext = context.applicationContext
                YoutubeDL.getInstance().init(appContext)
                FFmpeg.getInstance().init(appContext)
                Aria2c.getInstance().init(appContext)
                isInitialized = true

                // Update yt-dlp silently in background without slowing down user fetch
                if (!updateTriggered) {
                    updateTriggered = true
                    bgScope.launch {
                        runCatching {
                            YoutubeDL.getInstance().updateYoutubeDL(
                                appContext,
                                YoutubeDL.UpdateChannel.NIGHTLY
                            )
                        }
                    }
                }
            }
        }
    }
}
