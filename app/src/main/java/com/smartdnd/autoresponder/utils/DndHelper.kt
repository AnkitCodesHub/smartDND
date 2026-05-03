package com.smartdnd.autoresponder.utils

import android.app.NotificationManager
import android.content.Context

object DndHelper {

    /**
     * Returns true if Android DND is currently active (interruption filter is not ALL).
     */
    fun isDndActive(context: Context): Boolean {
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        } catch (e: Exception) {
            false
        }
    }

    fun getDndStatusText(context: Context): String {
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            when (nm.currentInterruptionFilter) {
                NotificationManager.INTERRUPTION_FILTER_ALL -> "DND: Off"
                NotificationManager.INTERRUPTION_FILTER_NONE -> "DND: Total Silence"
                NotificationManager.INTERRUPTION_FILTER_PRIORITY -> "DND: Priority Only"
                NotificationManager.INTERRUPTION_FILTER_ALARMS -> "DND: Alarms Only"
                else -> "DND: Unknown"
            }
        } catch (e: Exception) {
            "DND: Unknown"
        }
    }
}
