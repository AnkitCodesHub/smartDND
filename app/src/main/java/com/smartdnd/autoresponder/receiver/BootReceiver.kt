package com.smartdnd.autoresponder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.smartdnd.autoresponder.data.PreferencesManager
import com.smartdnd.autoresponder.service.AutoResponderService

class BootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        Log.d(TAG, "Boot/update received, checking if service should restart")

        val prefs = PreferencesManager(context)
        if (prefs.isAppEnabled) {
            Log.d(TAG, "App was enabled, restarting foreground service")
            val serviceIntent = Intent(context, AutoResponderService::class.java)
            context.startForegroundService(serviceIntent)
        }
    }
}
