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
import com.smartdnd.autoresponder.widget.StatusWidgetProvider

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

    /**
     * Builds a PendingIntent that broadcasts to StatusWidgetProvider's
     * existing ACTION_SET_STATUS handler - the same code path the home
     * screen widget already uses. This means status switching + the
     * per-status DND policy + widget redraw all happen automatically
     * from a single tap on a notification action button, with no
     * duplicate logic living in this file.
     */
    private fun statusActionPendingIntent(
        context: Context,
        statusId: String,
        requestCodeOffset: Int
    ): PendingIntent {
        val intent = Intent(context, StatusWidgetProvider::class.java).apply {
            action = StatusWidgetProvider.ACTION_SET_STATUS
            putExtra(StatusWidgetProvider.EXTRA_STATUS_ID, statusId)
        }
        return PendingIntent.getBroadcast(
            context,
            // Distinct request code per status + offset, so each action's
            // PendingIntent is unique and doesn't collide with the widget's
            // own PendingIntents (which use statusId.hashCode() with no offset).
            statusId.hashCode() + requestCodeOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildForegroundNotification(context: Context, statusLabel: String): Notification {
        val intent = Intent(context, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val subtitleText = "Status: $statusLabel — Auto-reply enabled"

        val collapsedView = android.widget.RemoteViews(
            context.packageName,
            com.smartdnd.autoresponder.R.layout.notification_status_collapsed
        ).apply {
            setTextViewText(com.smartdnd.autoresponder.R.id.notifSubtitle, subtitleText)
        }

        val expandedView = android.widget.RemoteViews(
            context.packageName,
            com.smartdnd.autoresponder.R.layout.notification_status_expanded
        ).apply {
            setTextViewText(com.smartdnd.autoresponder.R.id.notifSubtitleExpanded, subtitleText)
            bindStatusCell(
                context, this,
                com.smartdnd.autoresponder.R.id.notifStudying,
                AppConstants.STATUS_STUDYING
            )
            bindStatusCell(
                context, this,
                com.smartdnd.autoresponder.R.id.notifDriving,
                AppConstants.STATUS_DRIVING
            )
            bindStatusCell(
                context, this,
                com.smartdnd.autoresponder.R.id.notifSleeping,
                AppConstants.STATUS_SLEEPING
            )
            bindStatusCell(
                context, this,
                com.smartdnd.autoresponder.R.id.notifMeeting,
                AppConstants.STATUS_MEETING
            )
        }

        return NotificationCompat.Builder(context, AppConstants.CHANNEL_FOREGROUND)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pi)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCustomContentView(collapsedView)
            .setCustomBigContentView(expandedView)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .build()
    }

    /**
     * Highlights the active status cell in the expanded notification and
     * wires its tap to the same ACTION_SET_STATUS broadcast the widget
     * already uses, via statusActionPendingIntent's request-code offset
     * so these PendingIntents never collide with the widget's own.
     */
    private fun bindStatusCell(
        context: Context,
        views: android.widget.RemoteViews,
        viewId: Int,
        statusId: String
    ) {
        val notifActionOffset = 100_000
        views.setOnClickPendingIntent(
            viewId,
            statusActionPendingIntent(context, statusId, notifActionOffset)
        )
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
    fun showTimerExpiredNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as android.app.NotificationManager

        val intent = android.content.Intent(
            context,
            com.smartdnd.autoresponder.ui.main.MainActivity::class.java
        )
        val pi = android.app.PendingIntent.getActivity(
            context, 0, intent,
            android.app.PendingIntent.FLAG_IMMUTABLE or
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = androidx.core.app.NotificationCompat
            .Builder(context, AppConstants.CHANNEL_INFO)
            .setContentTitle("⏰ Smart DND Timer Expired")
            .setContentText("Auto-reply has been turned off automatically")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
            .build()

        nm.notify(3001, notification)
    }
    fun showDndSyncNotification(context: Context, enabled: Boolean) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as android.app.NotificationManager

        val intent = android.content.Intent(
            context,
            com.smartdnd.autoresponder.ui.main.MainActivity::class.java
        )
        val pi = android.app.PendingIntent.getActivity(
            context, 0, intent,
            android.app.PendingIntent.FLAG_IMMUTABLE or
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT
        )

        val message = if (enabled)
            "DND turned ON → Auto-reply enabled automatically"
        else
            "DND turned OFF → Auto-reply disabled automatically"

        val notification = androidx.core.app.NotificationCompat
            .Builder(context, AppConstants.CHANNEL_INFO)
            .setContentTitle("Smart DND Synced")
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
            .build()

        nm.notify(4001, notification)
    }
}