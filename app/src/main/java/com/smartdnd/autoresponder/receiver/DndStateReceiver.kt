package com.smartdnd.autoresponder.receiver

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.smartdnd.autoresponder.data.PreferencesManager
import com.smartdnd.autoresponder.service.AutoResponderService
import com.smartdnd.autoresponder.service.AutoResponderStartWorker

class DndStateReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "DndStateReceiver"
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
            val serviceIntent = Intent(context, AutoResponderService::class.java).apply {
                action = AutoResponderService.ACTION_STOP
            }
            context.startService(serviceIntent)
            Log.d(TAG, "Auto-reply disabled because DND turned OFF")
        }
    }

    /**
     * Enqueues AutoResponderStartWorker via WorkManager instead of calling
     * startForegroundService() directly from this receiver.
     *
     * Direct calls from a BroadcastReceiver are restricted by the OS when
     * the app process is in a sufficiently background state (most
     * critically: fully cold / force-stopped, which is exactly the state
     * the app is in when the user has never opened it and only toggles
     * system DND). WorkManager is exempted from that restriction, so the
     * notification reliably appears even with the app never opened.
     *
     * setExpedited() is required here: a plain enqueue() has no timing
     * guarantee and is scheduled at the OS's discretion, which can delay
     * execution under battery optimization / Doze / system load. That
     * inconsistent delay was the cause of the notification sometimes
     * appearing instantly, sometimes only after opening the app, and
     * sometimes not appearing at all in the observed window. Expedited
     * work tells WorkManager this is user-visible and time-sensitive,
     * so it runs immediately rather than being batched or deferred.
     */
    private fun startForegroundNotificationReliably(context: Context) {
        val workRequest = OneTimeWorkRequestBuilder<AutoResponderStartWorker>().build()
        WorkManager.getInstance(context).enqueue(workRequest)
        Log.d(TAG, "Enqueued AutoResponderStartWorker via WorkManager")
    }
}