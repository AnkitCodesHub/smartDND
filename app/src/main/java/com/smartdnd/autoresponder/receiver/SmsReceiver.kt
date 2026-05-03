package com.smartdnd.autoresponder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.smartdnd.autoresponder.data.PreferencesManager
import com.smartdnd.autoresponder.utils.NotificationHelper

class SmsReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "SmsReceiver"
        private const val URGENT_KEYWORD = "URGENT"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val prefs = PreferencesManager(context)
        if (!prefs.isAppEnabled) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        // Group message parts by sender
        val messagesBySender = mutableMapOf<String, StringBuilder>()

        for (sms in messages) {
            val sender = sms.displayOriginatingAddress ?: continue
            val body = sms.displayMessageBody ?: continue
            messagesBySender.getOrPut(sender) { StringBuilder() }.append(body)
        }

        // Check each message for URGENT keyword
        for ((sender, bodyBuilder) in messagesBySender) {
            val body = bodyBuilder.toString()
            Log.d(TAG, "SMS from $sender: ${body.take(50)}")

            if (body.uppercase().contains(URGENT_KEYWORD)) {
                Log.d(TAG, "URGENT keyword detected from $sender")
                NotificationHelper.showUrgentNotification(
                    context,
                    sender,
                    "🚨 URGENT message from $sender: \"${body.take(80)}\""
                )
            }
        }
    }
}
