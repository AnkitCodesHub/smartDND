package com.smartdnd.autoresponder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.util.Log
import com.smartdnd.autoresponder.data.CallLogManager
import com.smartdnd.autoresponder.data.PreferencesManager
import com.smartdnd.autoresponder.utils.NotificationHelper
import com.smartdnd.autoresponder.utils.SmsHelper

class CallReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "CallReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)

        Log.d(TAG, "Phone state: $state, number: $incomingNumber")

        // Only handle RINGING state
        if (state != TelephonyManager.EXTRA_STATE_RINGING) return

        val prefs = PreferencesManager(context)

        // Check if app is enabled
        if (!prefs.isAppEnabled) {
            Log.d(TAG, "App is disabled, skipping auto-reply")
            return
        }

        // Handle null or empty number (private/unknown)
        if (incomingNumber.isNullOrBlank()) {
            Log.w(TAG, "Unknown/private number - cannot send SMS")
            return
        }

        val callLog = CallLogManager(context)

        // Clean up stale entries periodically
        callLog.cleanupOldEntries()

        // Check for urgent repeat call
        val urgentWindow = prefs.urgentWindowMinutes
        if (callLog.isRepeatCall(incomingNumber, urgentWindow)) {
            Log.d(TAG, "URGENT: Repeat call from $incomingNumber within ${urgentWindow}m window")
            NotificationHelper.showUrgentNotification(
                context,
                incomingNumber,
                "📞 Calling again! Might be urgent - repeated call from $incomingNumber"
            )
            // Clear so they can trigger urgent again next cycle
            callLog.clearCallRecord(incomingNumber)
            return
        }

        // Record this as the first call in the window
        callLog.recordFirstCall(incomingNumber)

        // Check cooldown - don't spam SMS to same number
        val cooldown = prefs.smsCooldownMinutes
        if (callLog.wasSmsSentRecently(incomingNumber, cooldown)) {
            Log.d(TAG, "SMS already sent to $incomingNumber within ${cooldown}m cooldown, skipping")
            return
        }

        // Build and send the auto-reply SMS
        val message = prefs.getCurrentMessage()
        val sent = SmsHelper.sendSms(context, incomingNumber, message)

        if (sent) {
            callLog.recordSmsSent(incomingNumber)
            NotificationHelper.showAutoReplySentNotification(context, incomingNumber)
            Log.d(TAG, "Auto-reply sent to $incomingNumber")
        } else {
            Log.e(TAG, "Failed to send auto-reply to $incomingNumber")
        }
    }
}
