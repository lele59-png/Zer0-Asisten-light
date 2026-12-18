package com.zer0.smartvoice.voice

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
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.zer0.smartvoice.MainActivity
import com.zer0.smartvoice.R

class BackgroundVoiceService : Service() {

    companion object {
        private const val CHANNEL_ID = "zer0_background_voice_channel"
        private const val NOTIFICATION_ID = 4201

        fun start(context: Context, wakeWord: String) {
            val intent = Intent(context, BackgroundVoiceService::class.java).apply {
                putExtra("wake_word", wakeWord)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, BackgroundVoiceService::class.java))
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val wakeWord = intent?.getStringExtra("wake_word")?.takeIf { it.isNotBlank() }
            ?: VoiceCommandParser.DEFAULT_WAKE_WORD
        ensureNotificationChannel()
        val notification = buildNotification(wakeWord)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        return START_STICKY
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Pemanggilan Suara Latar Belakang",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Mengekalkan pendengaran wake word Zer0 Smart Voice di latar belakang"
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(wakeWord: String): Notification {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Zer0 Smart Voice Aktif")
            .setContentText("Mendengar wake word \"$wakeWord\" di latar belakang")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .build()
    }
}
