package com.smartdnd.autoresponder.utils

import android.Manifest
import android.content.Context
import android.telephony.SmsManager
import android.util.Log
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager

object SmsHelper {

    private const val TAG = "SmsHelper"

    /**
     * Sends an SMS to the given phone number.
     * Returns true on success, false on failure.
     */
    fun sendSms(context: Context, phoneNumber: String, message: String): Boolean {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "SEND_SMS permission not granted")
            return false
        }

        if (phoneNumber.isBlank()) {
            Log.w(TAG, "Phone number is blank, skipping SMS")
            return false
        }

        return try {
            val smsManager = context.getSystemService(SmsManager::class.java)
            // Split message if too long
            val parts = smsManager.divideMessage(message)
            if (parts.size == 1) {
                smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            } else {
                smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null)
            }
            Log.d(TAG, "SMS sent to $phoneNumber")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send SMS to $phoneNumber: ${e.message}")
            false
        }
    }
}
