package com.smartdnd.autoresponder.service

import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.smartdnd.autoresponder.data.AppConstants
import com.smartdnd.autoresponder.utils.NotificationHelper

/**
 * Starts AutoResponderService reliably from any process state.
 *
 * WHY THIS EXISTS: on Android 12+ (API 31+), calling
 * startForegroundService() directly from a BroadcastReceiver while the
 * app process is cold gets blocked. WorkManager's expedited-work path
 * is exempt from that restriction — but ONLY if this worker properly
 * declares getForegroundInfo() so WorkManager can promote itself to a
 * foreground service when the expedited slot requires it.
 *
 * The previous version omitted getForegroundInfo() and called bare
 * startForegroundService() from doWork(), which:
 *   1. Crashed with InvalidForegroundServiceTypeException when
 *      WorkManager fell back to foreground-service mode (no type).
 *   2. Was still blocked by the OS on fully cold processes even
 *      through WorkManager, because the worker itself wasn't
 *      running as a foreground service.
 *
 * FIX: getForegroundInfo() now returns a ForegroundInfo with the
 * correct FOREGROUND_SERVICE_TYPE_DATA_SYNC (matching the manifest
 * declaration on AutoResponderService). This lets WorkManager
 * promote the worker to foreground when needed, giving us the
 * exemption to then start AutoResponderService. A different
 * notification ID (NOTIF_ID_FOREGROUND + 1) avoids collision with
 * the service's own foreground notification; it's immediately
 * superseded once AutoResponderService.startForeground() fires.
 */
class AutoResponderStartWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "AutoResponderStartWorker"
    }

    /**
     * Required by setExpedited(). WorkManager calls this when it needs
     * to run the worker as a foreground service (expedited fallback).
     * The type MUST match the manifest's foregroundServiceType for the
     * app's services — DATA_SYNC in our case.
     */
    override suspend fun getForegroundInfo(): ForegroundInfo {
        NotificationHelper.createChannels(applicationContext)
        val notification = NotificationHelper.buildForegroundNotification(
            applicationContext, "Starting…"
        )
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                AppConstants.NOTIF_ID_FOREGROUND + 1,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(
                AppConstants.NOTIF_ID_FOREGROUND + 1,
                notification
            )
        }
    }

    override suspend fun doWork(): Result {
        return try {
            // Promote this worker to foreground first — this is what
            // actually grants the foreground-service-start exemption.
            setForeground(getForegroundInfo())

            // Now we're in a foreground state; startForegroundService()
            // is guaranteed to succeed.
            val serviceIntent = Intent(
                applicationContext,
                AutoResponderService::class.java
            )
            applicationContext.startForegroundService(serviceIntent)
            Log.d(TAG, "AutoResponderService started from worker")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start AutoResponderService", e)
            Result.failure()
        }
    }
}