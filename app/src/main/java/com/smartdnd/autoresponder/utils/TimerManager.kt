package com.smartdnd.autoresponder.utils
    import android.app.AlarmManager
    import android.app.PendingIntent
    import android.content.Context
    import android.content.Intent
    import android.os.Build
    import com.smartdnd.autoresponder.data.PreferencesManager
    import com.smartdnd.autoresponder.receiver.TimerReceiver

    object TimerManager {

        private const val TIMER_REQUEST_CODE = 9001

        fun startTimer(context: Context, durationMinutes: Int) {
            val endTime = System.currentTimeMillis() + durationMinutes * 60_000L
            val prefs = PreferencesManager(context)
            prefs.timerEndTime = endTime
            prefs.isTimerEnabled = true

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE)
                    as AlarmManager
            val intent = Intent(context, TimerReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                TIMER_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        endTime,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        endTime,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    endTime,
                    pendingIntent
                )
            }
        }

        fun cancelTimer(context: Context) {
            val prefs = PreferencesManager(context)
            prefs.isTimerEnabled = false
            prefs.timerEndTime = 0L

            val alarmManager = context.getSystemService(Context.ALARM_SERVICE)
                    as AlarmManager
            val intent = Intent(context, TimerReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                TIMER_REQUEST_CODE,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            alarmManager.cancel(pendingIntent)
        }

        fun getRemainingTimeText(context: Context): String {
            val prefs = PreferencesManager(context)
            if (!prefs.isTimerEnabled) return ""
            val remaining = prefs.timerEndTime - System.currentTimeMillis()
            if (remaining <= 0) return "Expired"
            val minutes = (remaining / 60_000).toInt()
            val seconds = ((remaining % 60_000) / 1000).toInt()
            return if (minutes > 0) "${minutes}m ${seconds}s remaining"
            else "${seconds}s remaining"
        }
    }
