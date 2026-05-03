package com.smartdnd.autoresponder.data

import android.content.Context
import android.content.SharedPreferences
import com.smartdnd.autoresponder.data.AppConstants.DEFAULT_MSG_DRIVING
import com.smartdnd.autoresponder.data.AppConstants.DEFAULT_MSG_MEETING
import com.smartdnd.autoresponder.data.AppConstants.DEFAULT_MSG_SLEEPING
import com.smartdnd.autoresponder.data.AppConstants.DEFAULT_MSG_STUDYING
import com.smartdnd.autoresponder.data.AppConstants.DEFAULT_SMS_COOLDOWN_MINUTES
import com.smartdnd.autoresponder.data.AppConstants.DEFAULT_URGENT_WINDOW_MINUTES
import com.smartdnd.autoresponder.data.AppConstants.KEY_APP_ENABLED
import com.smartdnd.autoresponder.data.AppConstants.KEY_MSG_DRIVING
import com.smartdnd.autoresponder.data.AppConstants.KEY_MSG_MEETING
import com.smartdnd.autoresponder.data.AppConstants.KEY_MSG_SLEEPING
import com.smartdnd.autoresponder.data.AppConstants.KEY_MSG_STUDYING
import com.smartdnd.autoresponder.data.AppConstants.KEY_SELECTED_STATUS
import com.smartdnd.autoresponder.data.AppConstants.KEY_SMS_COOLDOWN_MINUTES
import com.smartdnd.autoresponder.data.AppConstants.KEY_URGENT_WINDOW_MINUTES
import com.smartdnd.autoresponder.data.AppConstants.PREFS_NAME
import com.smartdnd.autoresponder.data.AppConstants.STATUS_STUDYING

class PreferencesManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isAppEnabled: Boolean
        get() = prefs.getBoolean(KEY_APP_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_APP_ENABLED, value).apply()

    var selectedStatusId: String
        get() = prefs.getString(KEY_SELECTED_STATUS, STATUS_STUDYING) ?: STATUS_STUDYING
        set(value) = prefs.edit().putString(KEY_SELECTED_STATUS, value).apply()

    var smsCooldownMinutes: Int
        get() = prefs.getInt(KEY_SMS_COOLDOWN_MINUTES, DEFAULT_SMS_COOLDOWN_MINUTES)
        set(value) = prefs.edit().putInt(KEY_SMS_COOLDOWN_MINUTES, value).apply()

    var urgentWindowMinutes: Int
        get() = prefs.getInt(KEY_URGENT_WINDOW_MINUTES, DEFAULT_URGENT_WINDOW_MINUTES)
        set(value) = prefs.edit().putInt(KEY_URGENT_WINDOW_MINUTES, value).apply()

    fun getMessageForStatus(statusId: String): String {
        return when (statusId) {
            AppConstants.STATUS_STUDYING ->
                prefs.getString(KEY_MSG_STUDYING, DEFAULT_MSG_STUDYING) ?: DEFAULT_MSG_STUDYING
            AppConstants.STATUS_SLEEPING ->
                prefs.getString(KEY_MSG_SLEEPING, DEFAULT_MSG_SLEEPING) ?: DEFAULT_MSG_SLEEPING
            AppConstants.STATUS_DRIVING ->
                prefs.getString(KEY_MSG_DRIVING, DEFAULT_MSG_DRIVING) ?: DEFAULT_MSG_DRIVING
            AppConstants.STATUS_MEETING ->
                prefs.getString(KEY_MSG_MEETING, DEFAULT_MSG_MEETING) ?: DEFAULT_MSG_MEETING
            else -> DEFAULT_MSG_STUDYING
        }
    }

    fun setMessageForStatus(statusId: String, message: String) {
        val key = when (statusId) {
            AppConstants.STATUS_STUDYING -> KEY_MSG_STUDYING
            AppConstants.STATUS_SLEEPING -> KEY_MSG_SLEEPING
            AppConstants.STATUS_DRIVING -> KEY_MSG_DRIVING
            AppConstants.STATUS_MEETING -> KEY_MSG_MEETING
            else -> return
        }
        prefs.edit().putString(key, message).apply()
    }

    fun getCurrentMessage(): String = getMessageForStatus(selectedStatusId)

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }
}
