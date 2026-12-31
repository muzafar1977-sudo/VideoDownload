package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.data.i18n.stringsForLanguage
import com.example.data.local.SettingsRepository
import com.example.data.model.DownloadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DownloadForegroundService : Service() {

    companion object {
        const val CHANNEL_PROGRESS = "downloads_progress_channel"
        const val CHANNEL_COMPLETE = "downloads_complete_channel"
        const val NOTIF_ID_PROGRESS = 1001

        const val ACTION_UPDATE = "com.muzafar.videodownload.ACTION_UPDATE_NOTIF"
        const val ACTION_COMPLETE = "com.muzafar.videodownload.ACTION_COMPLETE_NOTIF"
        const val ACTION_STOP = "com.muzafar.videodownload.ACTION_STOP_SERVICE"

        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_PROGRESS = "extra_progress"
        const val EXTRA_URI = "extra_uri"
        const val EXTRA_IS_AUDIO = "extra_is_audio"
        const val EXTRA_ACTIVE_COUNT = "extra_active_count"

        fun createChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val progressChannel = NotificationChannel(
                    CHANNEL_PROGRESS,
                    context.getString(R.string.notification_channel_downloads),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.notification_channel_downloads_desc)
                    setShowBadge(false)
                }
                val completeChannel = NotificationChannel(
                    CHANNEL_COMPLETE,
                    context.getString(R.string.notification_channel_complete),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notification_channel_complete_desc)
                }
                nm.createNotificationChannel(progressChannel)
                nm.createNotificationChannel(completeChannel)
            }
        }

        fun notifyProgress(context: Context, title: String, progress: Int, activeCount: Int) {
            val intent = Intent(context, DownloadForegroundService::class.java).apply {
                action = ACTION_UPDATE
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_PROGRESS, progress)
                putExtra(EXTRA_ACTIVE_COUNT, activeCount)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {
            }
        }

        fun notifyCompleted(context: Context, title: String, uriString: String, isAudio: Boolean) {
            createChannels(context)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(uriString), if (isAudio) "audio/*" else "video/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val pendingOpen = PendingIntent.getActivity(
                context,
                title.hashCode(),
                viewIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_COMPLETE)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(title)
                .setContentText(context.getString(R.string.notification_channel_complete))
                .setContentIntent(pendingOpen)
                .setAutoCancel(true)
                .build()
            try {
                nm.notify((System.currentTimeMillis() % 100000).toInt() + 2000, notification)
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, DownloadForegroundService::class.java))
            } catch (_: Exception) {
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannels(this)
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val title = intent?.getStringExtra(EXTRA_TITLE) ?: getString(R.string.app_name)
                val progress = intent?.getIntExtra(EXTRA_PROGRESS, 0) ?: 0
                val count = intent?.getIntExtra(EXTRA_ACTIVE_COUNT, 1) ?: 1
                val notification = buildProgressNotification(title, progress, count)
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ServiceCompat.startForeground(
                            this,
                            NOTIF_ID_PROGRESS,
                            notification,
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                        )
                    } else {
                        startForeground(NOTIF_ID_PROGRESS, notification)
                    }
                } catch (_: Exception) {
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    private fun buildProgressNotification(title: String, progress: Int, count: Int): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val label = if (count > 1) "$title (+${count - 1})" else title
        return NotificationCompat.Builder(this, CHANNEL_PROGRESS)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(label)
            .setContentText("$progress%")
            .setProgress(100, progress.coerceIn(0, 100), progress <= 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .build()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
