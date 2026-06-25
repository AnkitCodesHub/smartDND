package com.smartdnd.autoresponder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.smartdnd.autoresponder.data.PreferencesManager
import com.smartdnd.autoresponder.service.AutoResponderService
import com.smartdnd.autoresponder.utils.DndHelper
import com.smartdnd.autoresponder.utils.NotificationHelper

class TimerReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "TimerReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "Timer fired — turning off auto reply")

        val prefs = PreferencesManager(context)
        prefs.isAppEnabled = false
        prefs.isTimerEnabled = false
        prefs.timerEndTime = 0L

        DndHelper.disableDnd(context)

        val serviceIntent = Intent(context, AutoResponderService::class.java).apply {
            action = AutoResponderService.ACTION_STOP
        }
        context.startService(serviceIntent)

        NotificationHelper.showTimerExpiredNotification(context)

        Log.d(TAG, "Auto reply turned off by timer")
    }
}