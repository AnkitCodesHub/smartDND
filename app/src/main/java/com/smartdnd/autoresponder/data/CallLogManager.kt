package com.smartdnd.autoresponder.data

import android.content.Context

/**
 * In-memory + SharedPreferences store for:
 * - Last SMS sent time per caller (cooldown)
 * - First call time per caller (urgent repeat detection)
 */
class CallLogManager(context: Context) {

    private val prefs = context.getSharedPreferences("call_log_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val PREFIX_SMS_SENT = "sms_sent_"
        private const val PREFIX_FIRST_CALL = "first_call_"
    }

    // ---------- SMS Cooldown ----------

    fun recordSmsSent(phoneNumber: String) {
        val normalized = normalizeNumber(phoneNumber)
        prefs.edit().putLong(PREFIX_SMS_SENT + normalized, System.currentTimeMillis()).apply()
    }

    fun wasSmsSentRecently(phoneNumber: String, cooldownMinutes: Int): Boolean {
        val normalized = normalizeNumber(phoneNumber)
        val lastSent = prefs.getLong(PREFIX_SMS_SENT + normalized, 0L)
        if (lastSent == 0L) return false
        val elapsed = System.currentTimeMillis() - lastSent
        return elapsed < cooldownMinutes * 60_000L
    }

    // ---------- Repeat/Urgent Call Detection ----------

    fun recordFirstCall(phoneNumber: String) {
        val normalized = normalizeNumber(phoneNumber)
        // Only record if not already recorded
        if (prefs.getLong(PREFIX_FIRST_CALL + normalized, 0L) == 0L) {
            prefs.edit().putLong(PREFIX_FIRST_CALL + normalized, System.currentTimeMillis()).apply()
        }
    }

    fun isRepeatCall(phoneNumber: String, urgentWindowMinutes: Int): Boolean {
        val normalized = normalizeNumber(phoneNumber)
        val firstCallTime = prefs.getLong(PREFIX_FIRST_CALL + normalized, 0L)
        if (firstCallTime == 0L) return false
        val elapsed = System.currentTimeMillis() - firstCallTime
        return elapsed < urgentWindowMinutes * 60_000L
    }

    fun clearCallRecord(phoneNumber: String) {
        val normalized = normalizeNumber(phoneNumber)
        prefs.edit()
            .remove(PREFIX_FIRST_CALL + normalized)
            .apply()
    }

    // ---------- Cleanup ----------

    fun cleanupOldEntries(maxAgeMinutes: Int = 60) {
        val cutoff = System.currentTimeMillis() - maxAgeMinutes * 60_000L
        val editor = prefs.edit()
        prefs.all.forEach { (key, value) ->
            if (value is Long && value < cutoff) {
                editor.remove(key)
            }
        }
        editor.apply()
    }

    private fun normalizeNumber(number: String): String {
        return number.replace(Regex("[^0-9+]"), "")
    }
}
