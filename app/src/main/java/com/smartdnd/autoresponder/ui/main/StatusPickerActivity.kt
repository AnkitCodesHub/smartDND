package com.smartdnd.autoresponder.ui.main

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.smartdnd.autoresponder.data.PreferencesManager
import com.smartdnd.autoresponder.data.UserStatus
import com.smartdnd.autoresponder.databinding.ActivityStatusPickerBinding

/**
 * Themed-dialog Activity launched from StatusTileService's long-press.
 *
 * Shows all statuses from UserStatus.allStatuses() as tappable rows.
 * Tapping a row writes directly to PreferencesManager.selectedStatusId —
 * the same property the tile and MainActivity's status buttons already
 * read and write — then finishes immediately.
 *
 * Styled via AppDialogTheme (see themes.xml) to appear as a
 * translucent floating card rather than a full-screen Activity, similar
 * in spirit to the system's own quick-toggle panels. It is launched over
 * the collapsed Quick Settings shade via TileService.startActivityAndCollapse(),
 * not a pixel-identical recreation of system UI — Android does not allow
 * third-party tiles to render inside the system's own panel chrome.
 */
class StatusPickerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStatusPickerBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStatusPickerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = PreferencesManager(this)
        val statuses = UserStatus.allStatuses()

        val rows = listOf(
            binding.rowStudying to statuses[0],
            binding.rowSleeping to statuses[1],
            binding.rowDriving to statuses[2],
            binding.rowMeeting to statuses[3]
        )

        rows.forEach { (row, status) ->
            row.text = "${status.emoji}  ${status.displayName}"
            row.setOnClickListener {
                prefs.selectedStatusId = status.id
                finish()
            }
        }
    }
}