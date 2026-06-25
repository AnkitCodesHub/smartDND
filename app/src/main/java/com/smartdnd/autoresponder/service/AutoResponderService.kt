package com.smartdnd.autoresponder.service

import android.app.Service
import android.content.Intent
import android.content.SharedPreferences
import android.os.IBinder
import android.util.Log
import com.smartdnd.autoresponder.data.AppConstants
import com.smartdnd.autoresponder.data.PreferencesManager
import com.smartdnd.autoresponder.data.UserStatus
import com.smartdnd.autoresponder.utils.NotificationHelper

/**
 * Foreground service that keeps the app alive in the background.
 * The actual call/SMS handling is done by BroadcastReceivers.
 * This service ensures the process is kept alive so receivers work reliably.
 */
class AutoResponderService : Service() {

    companion object {
        private const val TAG = "AutoResponderService"
        const val ACTION_STOP = "com.smartdnd.autoresponder.STOP_SERVICE"
        const val ACTION_UPDATE = "com.smartdnd.autoresponder.UPDATE_SERVICE"
    }

    private lateinit var prefs: PreferencesManager
    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == AppConstants.KEY_SELECTED_STATUS) {
            updateNotification()
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")
        prefs = PreferencesManager(this)
        NotificationHelper.createChannels(this)
        prefs.registerListener(prefListener)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "Service started, action: ${intent?.action}")

        when (intent?.action) {
            ACTION_STOP -> {
                stopForegroundService()
                return START_NOT_STICKY
            }
            ACTION_UPDATE -> {
                updateNotification()
            }
            else -> {
                startAsForeground()
            }
        }

        return START_STICKY
    }

    private fun startAsForeground() {
        val statusLabel = getCurrentStatusLabel()
        val notification = NotificationHelper.buildForegroundNotification(this, statusLabel)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            // FIX: the manifest declares foregroundServiceType="dataSync" for
            // this service. The type passed here MUST match that declaration
            // exactly. FOREGROUND_SERVICE_TYPE_MANIFEST is a distinct constant
            // for a different compat API path - passing it here was a type
            // mismatch against the real manifest declaration, which Android
            // enforces strictly on a cold/background process start (exactly
            // the DndStateReceiver -> WorkManager -> this service path) and
            // tolerates more loosely when the service is started from an
            // already-foregrounded app (the in-app toggle path) - explaining
            // why this only crashed on the phone-DND trigger.
            startForeground(
                AppConstants.NOTIF_ID_FOREGROUND,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(AppConstants.NOTIF_ID_FOREGROUND, notification)
        }
        Log.d(TAG, "Foreground service started with status: $statusLabel")
    }
    private fun updateNotification() {
        val statusLabel = getCurrentStatusLabel()
        val notification = NotificationHelper.buildForegroundNotification(this, statusLabel)
        val nm = getSystemService(NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.notify(AppConstants.NOTIF_ID_FOREGROUND, notification)
    }

    private fun stopForegroundService() {
        prefs.isAppEnabled = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        Log.d(TAG, "Service stopped")
    }

    private fun getCurrentStatusLabel(): String {
        val statusId = prefs.selectedStatusId
        val status = UserStatus.fromId(statusId)
        return if (status != null) "${status.emoji} ${status.displayName}" else statusId
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        prefs.unregisterListener(prefListener)
        Log.d(TAG, "Service destroyed")
    }
}