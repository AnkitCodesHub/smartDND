package com.smartdnd.autoresponder.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.smartdnd.autoresponder.R
import com.smartdnd.autoresponder.data.AppConstants
import com.smartdnd.autoresponder.data.PreferencesManager
import com.smartdnd.autoresponder.utils.DndHelper

class StatusWidgetProvider : AppWidgetProvider() {

    companion object {
        private const val TAG = "StatusWidgetProvider"
        const val ACTION_SET_STATUS = "com.smartdnd.autoresponder.widget.SET_STATUS"
        const val EXTRA_STATUS_ID = "extra_status_id"

        fun updateAllWidgets(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, StatusWidgetProvider::class.java)
                )
                Log.d(TAG, "updateAllWidgets called, found ${ids.size} widget instance(s)")
                ids.forEach { id -> updateWidget(context, manager, id) }
            } catch (e: Exception) {
                Log.e(TAG, "updateAllWidgets failed", e)
            }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, widgetId: Int) {
            Log.d(TAG, "updateWidget starting for widgetId=$widgetId")
            try {
                val prefs = PreferencesManager(context)
                val currentStatus = prefs.selectedStatusId
                Log.d(TAG, "Current status read: $currentStatus")

                val views = RemoteViews(context.packageName, R.layout.widget_status)
                Log.d(TAG, "RemoteViews created with layout widget_status")

                setButton(context, views, R.id.widgetStudying, AppConstants.STATUS_STUDYING, currentStatus)
                Log.d(TAG, "widgetStudying button set")

                setButton(context, views, R.id.widgetDriving, AppConstants.STATUS_DRIVING, currentStatus)
                Log.d(TAG, "widgetDriving button set")

                setButton(context, views, R.id.widgetSleeping, AppConstants.STATUS_SLEEPING, currentStatus)
                Log.d(TAG, "widgetSleeping button set")

                setButton(context, views, R.id.widgetMeeting, AppConstants.STATUS_MEETING, currentStatus)
                Log.d(TAG, "widgetMeeting button set")

                manager.updateAppWidget(widgetId, views)
                Log.d(TAG, "updateAppWidget called successfully for widgetId=$widgetId")
            } catch (e: Exception) {
                Log.e(TAG, "updateWidget FAILED for widgetId=$widgetId", e)
            }
        }

        private fun setButton(
            context: Context,
            views: RemoteViews,
            viewId: Int,
            statusId: String,
            currentStatus: String
        ) {
            // IMPORTANT: TextView has no setAlpha(int) method - that signature doesn't
            // exist on View/TextView. RemoteViews.setInt(..., "setAlpha", ...) was throwing
            // NoSuchMethodException every single time, which is why the widget always
            // failed right after its first render. Use background resource swap instead.
            val isActive = statusId == currentStatus
            val backgroundRes = if (isActive) {
                R.drawable.widget_button_bg_active
            } else {
                R.drawable.widget_button_bg
            }
            views.setInt(viewId, "setBackgroundResource", backgroundRes)

            val intent = Intent(context, StatusWidgetProvider::class.java).apply {
                action = ACTION_SET_STATUS
                putExtra(EXTRA_STATUS_ID, statusId)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                statusId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(viewId, pendingIntent)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        Log.d(TAG, "onUpdate called with ${appWidgetIds.size} widget id(s): ${appWidgetIds.joinToString()}")
        try {
            appWidgetIds.forEach { id -> updateWidget(context, appWidgetManager, id) }
        } catch (e: Exception) {
            Log.e(TAG, "onUpdate FAILED", e)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "onReceive called with action: ${intent.action}")
        try {
            super.onReceive(context, intent)

            if (intent.action == ACTION_SET_STATUS) {
                val statusId = intent.getStringExtra(EXTRA_STATUS_ID) ?: return
                val prefs = PreferencesManager(context)
                prefs.selectedStatusId = statusId

                // Per-status DND: each status carries its own on/off policy
                // (Studying defaults off, Sleeping/Driving/Meeting default on).
                // Requires dndPolicyForStatus() in PreferencesManager and the
                // four dndFor* boolean properties it reads from.
                val shouldEnableDnd = prefs.dndPolicyForStatus(statusId)
                val dndCurrentlyOn = DndHelper.isDndActive(context)

                if (shouldEnableDnd && !dndCurrentlyOn) {
                    val success = DndHelper.enableDnd(context)
                    Log.d(TAG, "Status set to $statusId, enabling DND: success=$success")
                } else if (!shouldEnableDnd && dndCurrentlyOn) {
                    val success = DndHelper.disableDnd(context)
                    Log.d(TAG, "Status set to $statusId, disabling DND: success=$success")
                } else {
                    Log.d(TAG, "Status set to $statusId, DND already in correct state")
                }

                updateAllWidgets(context)
            }
        } catch (e: Exception) {
            Log.e(TAG, "onReceive FAILED for action: ${intent.action}", e)
        }

    }

}