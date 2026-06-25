package com.smartdnd.autoresponder.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionResult
import com.google.android.gms.location.DetectedActivity
import com.smartdnd.autoresponder.data.AppConstants
import com.smartdnd.autoresponder.data.PreferencesManager
import com.smartdnd.autoresponder.utils.DndHelper

/**
 * Receives ActivityTransitionResult broadcasts from ActivityRecognitionClient.
 *
 * On entering IN_VEHICLE or ON_BICYCLE: saves the currently selected status
 * and whether DND was already on, switches to STATUS_DRIVING, and turns DND
 * on if it wasn't already.
 *
 * On exiting either activity: restores the previously saved status, and
 * turns DND off only if it was off before driving started (so a DND state
 * the user set manually, independent of driving, is left untouched).
 *
 * This runs independently of the master Auto Reply switch in MainActivity —
 * driving should silence the phone whether or not Auto Reply happens to be
 * on at the time.
 */
class DrivingDetectionReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "DrivingDetectionReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (!ActivityTransitionResult.hasResult(intent)) {
            Log.w(TAG, "Intent has no ActivityTransitionResult, ignoring")
            return
        }

        val result = ActivityTransitionResult.extractResult(intent) ?: return
        val prefs = PreferencesManager(context)

        for (event in result.transitionEvents) {
            val isVehicleOrBicycle = event.activityType == DetectedActivity.IN_VEHICLE ||
                    event.activityType == DetectedActivity.ON_BICYCLE

            if (!isVehicleOrBicycle) continue

            when (event.transitionType) {
                ActivityTransition.ACTIVITY_TRANSITION_ENTER -> {
                    handleDrivingStarted(context, prefs)
                }
                ActivityTransition.ACTIVITY_TRANSITION_EXIT -> {
                    handleDrivingEnded(context, prefs)
                }
            }
        }
    }

    private fun handleDrivingStarted(context: Context, prefs: PreferencesManager) {
        if (!prefs.isDrivingDetectionEnabled) {
            Log.d(TAG, "Driving detection disabled in settings, ignoring")
            return
        }

        if (prefs.selectedStatusId == AppConstants.STATUS_DRIVING) {
            Log.d(TAG, "Already in DRIVING status, nothing to do")
            return
        }

        prefs.statusBeforeAutoDriving = prefs.selectedStatusId
        prefs.selectedStatusId = AppConstants.STATUS_DRIVING

        val dndAlreadyOn = DndHelper.isDndActive(context)
        prefs.dndWasOnBeforeDriving = dndAlreadyOn
        if (!dndAlreadyOn) {
            DndHelper.enableDnd(context)
        }

        Log.d(TAG, "Driving detected — switched to DRIVING, DND was on: $dndAlreadyOn, saved previous status: ${prefs.statusBeforeAutoDriving}")
    }

    private fun handleDrivingEnded(context: Context, prefs: PreferencesManager) {
        if (!prefs.isDrivingDetectionEnabled) {
            Log.d(TAG, "Driving detection disabled in settings, ignoring")
            return
        }

        val previousStatus = prefs.statusBeforeAutoDriving
        if (previousStatus.isEmpty()) {
            Log.d(TAG, "No saved previous status, leaving DRIVING active")
            return
        }

        prefs.selectedStatusId = previousStatus
        prefs.statusBeforeAutoDriving = ""

        if (!prefs.dndWasOnBeforeDriving) {
            DndHelper.disableDnd(context)
        }

        Log.d(TAG, "Driving ended — restored status: $previousStatus, DND restored to: ${prefs.dndWasOnBeforeDriving}")
    }
}