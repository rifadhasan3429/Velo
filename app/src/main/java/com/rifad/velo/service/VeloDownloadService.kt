package com.rifad.velo.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.rifad.velo.MainActivity
import com.rifad.velo.R
import com.rifad.velo.VeloApplication
import com.rifad.velo.domain.model.DownloadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class VeloDownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var observerJob: Job? = null
    private var completedObserverJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotifiedCompletedId: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        acquireWakeLock()
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Velo::BackgroundDownloadLock").apply {
                setReferenceCounted(false)
                acquire(60 * 60 * 1000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
            wakeLock = null
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val initialNotification = buildProgressNotification(
            title = "Velo Background Engine",
            content = "Preparing download...",
            progress = 0,
            indeterminate = true
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        startObservingTasks()
        return START_STICKY
    }

    private fun startObservingTasks() {
        val repo = (application as VeloApplication).repository
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (completedObserverJob?.isActive != true) {
            lastNotifiedCompletedId = repo.completedTasks.value.firstOrNull()?.id
            completedObserverJob = serviceScope.launch {
                repo.completedTasks.collectLatest { completedList ->
                    val latest = completedList.firstOrNull()
                    if (latest != null && latest.id != lastNotifiedCompletedId) {
                        lastNotifiedCompletedId = latest.id
                        showCompletedNotification(manager, latest.title, latest.formatBadge)
                    }
                }
            }
        }

        if (observerJob?.isActive != true) {
            observerJob = serviceScope.launch {
                repo.activeTasks.collectLatest { tasks ->
                    if (tasks.isEmpty()) {
                        releaseWakeLock()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    } else {
                        val primary = tasks.first()
                        val percent = (primary.progress * 100).toInt().coerceIn(0, 100)
                        val header = if (tasks.size > 1) {
                            "${primary.title} (+${tasks.size - 1} in queue)"
                        } else {
                            primary.title
                        }
                        val statusText = when (primary.status) {
                            DownloadStatus.CONVERTING_FFMPEG -> "Merging & Converting (FFmpeg)... 99%"
                            DownloadStatus.QUEUED -> primary.speedText
                            DownloadStatus.PAUSED -> "Paused • $percent%"
                            else -> "${primary.speedText} • $percent%"
                        }

                        manager.notify(
                            NOTIFICATION_ID,
                            buildProgressNotification(
                                title = header,
                                content = statusText,
                                progress = if (primary.status == DownloadStatus.CONVERTING_FFMPEG) 99 else percent,
                                indeterminate = primary.status == DownloadStatus.CONVERTING_FFMPEG || percent <= 2
                            )
                        )
                    }
                }
            }
        }
    }

    private fun showCompletedNotification(
        manager: NotificationManager,
        title: String,
        badge: String
    ) {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            1,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doneNotif = NotificationCompat.Builder(this, COMPLETED_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Download Completed ✓")
            .setContentText("$title ($badge)")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager.notify(COMPLETED_NOTIFICATION_ID + (System.currentTimeMillis() % 1000).toInt(), doneNotif)
    }

    private fun buildProgressNotification(
        title: String,
        content: String,
        progress: Int,
        indeterminate: Boolean
    ): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .setProgress(100, progress, indeterminate)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val activeChannel = NotificationChannel(
                CHANNEL_ID,
                "Active Downloads",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows live download & FFmpeg conversion progress"
                setShowBadge(false)
            }
            manager.createNotificationChannel(activeChannel)

            val doneChannel = NotificationChannel(
                COMPLETED_CHANNEL_ID,
                "Completed Downloads",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Notifies when a video or audio finishes downloading"
            }
            manager.createNotificationChannel(doneChannel)
        }
    }

    override fun onDestroy() {
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "velo_downloads_channel"
        private const val COMPLETED_CHANNEL_ID = "velo_completed_channel"
        private const val NOTIFICATION_ID = 4001
        private const val COMPLETED_NOTIFICATION_ID = 5000

        fun start(context: Context) {
            val intent = Intent(context, VeloDownloadService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
