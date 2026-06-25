package com.smartdnd.autoresponder.utils

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.ActivityRecognition
import com.google.android.gms.location.ActivityTransition
import com.google.android.gms.location.ActivityTransitionRequest
import com.google.android.gms.location.DetectedActivity
import com.smartdnd.autoresponder.receiver.DrivingDetectionReceiver

/**
 * Starts and stops ActivityRecognition transition updates for driving
 * detection. Mirrors the style of DndHelper: a stateless object wrapping
 * a system API, with no UI or preference logic of its own.
 */
object ActivityRecognitionHelper {

    private const val TAG = "ActivityRecognitionHelper"
    private const val REQUEST_CODE = 5001

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DrivingDetectionReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    private fun buildTransitions(): List<ActivityTransition> {
        val activityTypes = listOf(DetectedActivity.IN_VEHICLE, DetectedActivity.ON_BICYCLE)
        val transitionTypes = listOf(
            ActivityTransition.ACTIVITY_TRANSITION_ENTER,
            ActivityTransition.ACTIVITY_TRANSITION_EXIT
        )

        return activityTypes.flatMap { activityType ->
            transitionTypes.map { transitionType ->
                ActivityTransition.Builder()
                    .setActivityType(activityType)
                    .setActivityTransition(transitionType)
                    .build()
            }
        }
    }

    private fun hasActivityRecognitionPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun register(context: Context) {
        if (!hasActivityRecognitionPermission(context)) {
            Log.w(TAG, "ACTIVITY_RECOGNITION permission not granted, skipping registration")
            return
        }

        val pendingIntent = buildPendingIntent(context)
        val request = ActivityTransitionRequest(buildTransitions())

        ActivityRecognition.getClient(context)
            .requestActivityTransitionUpdates(request, pendingIntent)
            .addOnSuccessListener {
                Log.d(TAG, "Activity transition updates registered")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to register activity transition updates", e)
            }
    }

    fun unregister(context: Context) {
        val pendingIntent = buildPendingIntent(context)

        ActivityRecognition.getClient(context)
            .removeActivityTransitionUpdates(pendingIntent)
            .addOnSuccessListener {
                Log.d(TAG, "Activity transition updates unregistered")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to unregister activity transition updates", e)
            }
    }
}