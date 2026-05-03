package com.smartdnd.autoresponder.utils

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.smartdnd.autoresponder.R
import com.smartdnd.autoresponder.data.AppConstants
import com.smartdnd.autoresponder.ui.main.MainActivity

object NotificationHelper {

    fun createChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Foreground service channel
        val fgChannel = NotificationChannel(
            AppConstants.CHANNEL_FOREGROUND,
            "Auto Responder Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps the auto-responder running in background"
            setShowBadge(false)
        }

        // Urgent alert channel
        val urgentChannel = NotificationChannel(
            AppConstants.CHANNEL_URGENT,
            "Urgent Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifications for urgent calls and messages"
            enableVibration(true)
            enableLights(true)
        }

        // Info channel
        val infoChannel = NotificationChannel(
            AppConstants.CHANNEL_INFO,
            "Auto-Reply Info",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Confirmations for sent auto-replies"
        }

        nm.createNotificationChannels(listOf(fgChannel, urgentChannel, infoChannel))
    }

    fun buildForegroundNotification(context: Context, statusLabel: String): Notification {
        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, AppConstants.CHANNEL_FOREGROUND)
            .setContentTitle("Smart DND Active")
            .setContentText("Status: $statusLabel — Auto-reply enabled")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pi)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun showUrgentNotification(context: Context, phoneNumber: String, reason: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, phoneNumber.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, AppConstants.CHANNEL_URGENT)
            .setContentTitle("⚠️ Urgent: $phoneNumber")
            .setContentText(reason)
            .setSmallIcon(R.drawable.ic_urgent)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .build()

        val notifId = AppConstants.NOTIF_ID_URGENT_BASE + (phoneNumber.hashCode() and 0xFFFF)
        nm.notify(notifId, notification)
    }

    fun showAutoReplySentNotification(context: Context, phoneNumber: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val notification = NotificationCompat.Builder(context, AppConstants.CHANNEL_INFO)
            .setContentTitle("Auto-reply sent")
            .setContentText("Replied to $phoneNumber")
            .setSmallIcon(R.drawable.ic_notification)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val notifId = AppConstants.NOTIF_ID_URGENT_BASE + 5000 + (phoneNumber.hashCode() and 0xFFFF)
        nm.notify(notifId, notification)
    }
}
