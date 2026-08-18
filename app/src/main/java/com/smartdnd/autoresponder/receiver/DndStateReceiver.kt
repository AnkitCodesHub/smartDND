package com.smartdnd.autoresponder.receiver

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import com.smartdnd.autoresponder.data.PreferencesManager
import com.smartdnd.autoresponder.service.AutoResponderService
import com.smartdnd.autoresponder.service.AutoResponderStartWorker

class DndStateReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "DndStateReceiver"
        private const val WORK_NAME = "auto_responder_start"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED) return

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager
        val isDndOn = nm.currentInterruptionFilter !=
                NotificationManager.INTERRUPTION_FILTER_ALL

        val prefs = PreferencesManager(context)

        if (!prefs.isDndSyncEnabled) {
            Log.d(TAG, "DND sync disabled, ignoring DND change")
            return
        }

        Log.d(TAG, "DND changed — isDndOn: $isDndOn")

        if (isDndOn) {
            prefs.isAppEnabled = true
            startForegroundNotificationReliably(context)
            Log.d(TAG, "Auto-reply enabled because DND turned ON")
        } else {
            prefs.isAppEnabled = false
            // stopService() has no background restrictions — unlike
            // startService(), it works from any process state. If the
            // service isn't running this is a harmless no-op.
            context.stopService(
                Intent(context, AutoResponderService::class.java)
            )
            Log.d(TAG, "Auto-reply disabled because DND turned OFF")
        }
    }

    /**
     * Starts AutoResponderService using a two-tier strategy:
     *
     * TIER 1 — Direct startForegroundService() from this receiver.
     * When Android delivers a system broadcast, the receiving process
     * gets a short foreground window (~10s) during which
     * startForegroundService() is allowed even on API 31+. This works
     * on stock Android and on most OEM skins because the OS itself
     * just woke us up to deliver the broadcast.
     *
     * TIER 2 — If the direct call throws (fully cold / force-stopped
     * process where the exemption window doesn't apply), fall back to
     * WorkManager expedited work. This is strictly a safety net.
     *
     * WHY NOT WORKMANAGER-ONLY: OEM battery managers (MIUI, OneUI,
     * ColorOS) aggressively defer even expedited WorkManager tasks for
     * background apps. The direct call bypasses that entirely because
     * it runs inside the broadcast's own execution window.
     */
    private fun startForegroundNotificationReliably(context: Context) {
        try {
            val serviceIntent = Intent(context, AutoResponderService::class.java)
            context.startForegroundService(serviceIntent)
            Log.d(TAG, "Direct startForegroundService succeeded")
        } catch (e: Exception) {
            Log.w(TAG, "Direct start blocked, falling back to WorkManager", e)
            val workRequest = OneTimeWorkRequestBuilder<AutoResponderStartWorker>()
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                workRequest
            )
        }
    }
}