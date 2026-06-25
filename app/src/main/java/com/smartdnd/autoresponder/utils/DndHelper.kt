package com.smartdnd.autoresponder.utils

import android.app.NotificationManager
import android.content.Context
import android.content.Intent

object DndHelper {

    fun isDndActive(context: Context): Boolean {
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
                    as NotificationManager
            nm.currentInterruptionFilter !=
                    NotificationManager.INTERRUPTION_FILTER_ALL
        } catch (e: Exception) {
            false
        }
    }

    fun getDndStatusText(context: Context): String {
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
                    as NotificationManager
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

    fun enableDnd(context: Context): Boolean {
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
                    as NotificationManager
            if (!nm.isNotificationPolicyAccessGranted) {
                // Open settings so user can grant access
                val intent = Intent(
                    android.provider.Settings
                        .ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
                ).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                return false
            }
            nm.setInterruptionFilter(
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    fun disableDnd(context: Context): Boolean {
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
                    as NotificationManager
            if (!nm.isNotificationPolicyAccessGranted) return false
            nm.setInterruptionFilter(
                NotificationManager.INTERRUPTION_FILTER_ALL
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    fun hasDndPermission(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager
        return nm.isNotificationPolicyAccessGranted
    }
}