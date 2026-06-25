package com.smartdnd.autoresponder.service

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.smartdnd.autoresponder.R
import com.smartdnd.autoresponder.data.PreferencesManager
import com.smartdnd.autoresponder.data.UserStatus
import com.smartdnd.autoresponder.ui.main.StatusPickerActivity

/**
 * Quick Settings tile that opens a status picker dialog on tap.
 *
 * Unlike a typical boolean toggle tile, this tile has no on/off state of
 * its own — tapping it always opens StatusPickerActivity, a small themed
 * dialog listing all statuses from UserStatus.allStatuses(). The user picks
 * one directly; there is no cycling.
 *
 * TileService has no separate long-press callback in the public API —
 * onClick() fires identically for tap and long-press — so a single tap
 * opening the picker is the only gesture available here, matching what
 * was actually requested: direct selection, not cycling.
 *
 * The tile's label/subtitle always reflect the currently selected status,
 * read from the same PreferencesManager.selectedStatusId the rest of the
 * app uses, so the tile is never out of sync with the app's own state.
 *
 * This does NOT touch DND. DND remains controlled by the master Auto Reply
 * switch (and, for Driving specifically, by DrivingDetectionReceiver).
 */
class StatusTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    override fun onClick() {
        super.onClick()

        val intent = Intent(this, StatusPickerActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        startActivityAndCollapse(pendingIntent)
    }

    private fun updateTile() {
        val prefs = PreferencesManager(applicationContext)
        val currentStatus = UserStatus.fromId(prefs.selectedStatusId)
            ?: UserStatus.allStatuses().first()

        qsTile?.apply {
            label = currentStatus.displayName
            subtitle = currentStatus.emoji
            state = Tile.STATE_ACTIVE
            icon = Icon.createWithResource(this@StatusTileService, R.drawable.ic_notification)
            updateTile()
        }
    }
}