package com.smartdnd.autoresponder.data

object AppConstants {

    // SharedPreferences
    const val PREFS_NAME = "smart_dnd_prefs"
    const val KEY_APP_ENABLED = "app_enabled"
    const val KEY_SELECTED_STATUS = "selected_status"
    const val KEY_SMS_COOLDOWN_MINUTES = "sms_cooldown_minutes"
    const val KEY_URGENT_WINDOW_MINUTES = "urgent_window_minutes"

    // Status keys for message storage
    const val KEY_MSG_STUDYING = "msg_studying"
    const val KEY_MSG_SLEEPING = "msg_sleeping"
    const val KEY_MSG_DRIVING = "msg_driving"
    const val KEY_MSG_MEETING = "msg_meeting"

    // Default values
    const val DEFAULT_SMS_COOLDOWN_MINUTES = 5
    const val DEFAULT_URGENT_WINDOW_MINUTES = 2

    // Status identifiers
    const val STATUS_STUDYING = "STUDYING"
    const val STATUS_SLEEPING = "SLEEPING"
    const val STATUS_DRIVING = "DRIVING"
    const val STATUS_MEETING = "MEETING"

    // Default messages
    const val DEFAULT_MSG_STUDYING =
        "Hi! I'm currently studying and can't take calls. If it's urgent, call again within 2 minutes or reply URGENT."
    const val DEFAULT_MSG_SLEEPING =
        "Hi! I'm currently sleeping and can't take calls. If it's urgent, call again within 2 minutes or reply URGENT."
    const val DEFAULT_MSG_DRIVING =
        "Hi! I'm currently driving and can't take calls. If it's urgent, call again within 2 minutes or reply URGENT."
    const val DEFAULT_MSG_MEETING =
        "Hi! I'm currently in a meeting and can't take calls. If it's urgent, call again within 2 minutes or reply URGENT."

    // Notification channels
    const val CHANNEL_FOREGROUND = "channel_foreground"
    const val CHANNEL_URGENT = "channel_urgent"
    const val CHANNEL_INFO = "channel_info"

    // Notification IDs
    const val NOTIF_ID_FOREGROUND = 1001
    const val NOTIF_ID_URGENT_BASE = 2000

    // Intent actions
    const val ACTION_TOGGLE_SERVICE = "com.smartdnd.autoresponder.TOGGLE_SERVICE"
    const val ACTION_UPDATE_STATUS = "com.smartdnd.autoresponder.UPDATE_STATUS"
}
