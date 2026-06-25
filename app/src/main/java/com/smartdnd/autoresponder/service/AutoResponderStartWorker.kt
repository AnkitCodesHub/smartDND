package com.smartdnd.autoresponder.service

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.smartdnd.autoresponder.service.AutoResponderService

/**
 * Triggers AutoResponderService's foreground notification via WorkManager
 * instead of calling startForegroundService() directly from a
 * BroadcastReceiver.
 *
 * WHY THIS EXISTS: on Android 12+ (API 31+), the OS restricts which
 * background process states are allowed to call startForegroundService().
 * DndStateReceiver reacts to the system DND toggle, which can fire while
 * this app's process is fully cold (force-stopped or never opened) - the
 * most restricted state there is. A direct startForegroundService() call
 * from that receiver gets blocked silently or throws an exception, so the
 * notification never appears until the user manually opens the app.
 * WorkManager is exempted from that restriction, so enqueuing a worker
 * that calls startForegroundService() reliably reaches the OS even from a
 * fully cold process.
 *
 * IMPORTANT: this worker does NOT call setForeground() on itself. It only
 * forwards the request to AutoResponderService, which is the single,
 * correctly-typed (FOREGROUND_SERVICE_TYPE_DATA_SYNC, matching the
 * manifest declaration) place that goes foreground. Calling
 * setForeground() here as well previously caused a crash:
 * ForegroundInfo(id, notification) with no type argument made
 * WorkManager's own SystemForegroundService attempt to start a
 * foreground service with type "none", which targetSdk 34 prohibits
 * outright (InvalidForegroundServiceTypeException). It also created two
 * separate, competing foreground-service claims under the same
 * notification id. Removing it fixes both problems at once.
 */
class AutoResponderStartWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "AutoResponderStartWorker"
    }

    override suspend fun doWork(): Result {
        return try {
            val serviceIntent = android.content.Intent(
                applicationContext,
                AutoResponderService::class.java
            )
            applicationContext.startForegroundService(serviceIntent)
            Log.d(TAG, "AutoResponderService start requested from worker")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start AutoResponderService from worker", e)
            Result.failure()
        }
    }
}