package com.smartdnd.autoresponder.ui.main

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.smartdnd.autoresponder.R
import com.smartdnd.autoresponder.databinding.ActivityMainBinding
import com.smartdnd.autoresponder.service.AutoResponderService
import com.smartdnd.autoresponder.ui.settings.SettingsActivity
import com.smartdnd.autoresponder.utils.DndHelper
import com.smartdnd.autoresponder.utils.NotificationHelper
import com.smartdnd.autoresponder.utils.PermissionHelper
import com.smartdnd.autoresponder.utils.TimerManager
import com.smartdnd.autoresponder.viewmodel.MainViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private var cachedTimerEndTime = 0L
    private val timerHandler = Handler(Looper.getMainLooper())
    private val timerRunnable = object : Runnable {
        override fun run() {
            updateTimerCountdown()
            timerHandler.postDelayed(this, 1000)
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        viewModel.refreshPermissions()
        if (allGranted) {
            Toast.makeText(this, "All permissions granted!", Toast.LENGTH_SHORT).show()
        } else {
            val denied = results.filterValues { !it }.keys
            showPermissionDeniedDialog(denied.toList())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        NotificationHelper.createChannels(this)
        setupStatusButtons()
        setupToggle()
        setupMessageEditor()
        setupTimer()
        observeViewModel()
        binding.btnSettingsHeader.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        // Request permissions on first launch
        if (!PermissionHelper.hasAllPermissions(this)) {
            requestAllPermissions()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDndStatus()
        viewModel.refreshPermissions()
    }

    private fun setupStatusButtons() {
        val statusButtons = listOf(
            binding.btnStudying,
            binding.btnSleeping,
            binding.btnDriving,
            binding.btnMeeting
        )
        val statuses = viewModel.statuses

        statusButtons.forEachIndexed { index, button ->
            button.setOnClickListener {
                val status = statuses.getOrNull(index) ?: return@setOnClickListener
                viewModel.selectStatus(status.id)
                updateStatusButtonSelection(index)
            }
        }

        val currentStatusId = viewModel.selectedStatus.value?.id ?: statuses.first().id
        val initialIndex = statuses.indexOfFirst { it.id == currentStatusId }
        if (initialIndex >= 0) updateStatusButtonSelection(initialIndex)
    }

    private fun updateStatusButtonSelection(selectedIndex: Int) {
        val buttons = listOf(
            binding.btnStudying,
            binding.btnSleeping,
            binding.btnDriving,
            binding.btnMeeting
        )
        buttons.forEachIndexed { index, button ->
            button.isSelected = index == selectedIndex
            button.alpha = if (index == selectedIndex) 1.0f else 0.6f
        }
    }

    private fun setupToggle() {
        binding.switchAutoReply.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && !PermissionHelper.hasAllPermissions(this)) {
                binding.switchAutoReply.isChecked = false
                Toast.makeText(this,
                    "Please grant all permissions first",
                    Toast.LENGTH_LONG).show()
                requestAllPermissions()
                return@setOnCheckedChangeListener
            }

            viewModel.setAppEnabled(isChecked)

            if (isChecked) {
                if (DndHelper.hasDndPermission(this)) {
                    DndHelper.enableDnd(this)
                    Toast.makeText(this,
                        "✅ Auto-reply enabled & DND turned ON",
                        Toast.LENGTH_SHORT).show()
                } else {
                    showDndPermissionDialog()
                }
                startAutoResponderService()
            } else {
                DndHelper.disableDnd(this)
                stopAutoResponderService()
                // Also cancel timer if running
                TimerManager.cancelTimer(this)
                binding.switchTimer.isChecked = false
                Toast.makeText(this,
                    "❌ Auto-reply disabled & DND turned OFF",
                    Toast.LENGTH_SHORT).show()
            }
        }
        // DND Sync toggle
        binding.switchDndSync.isChecked = viewModel.getDndSyncEnabled()
        binding.switchDndSync.setOnCheckedChangeListener { _, isChecked ->
            viewModel.setDndSyncEnabled(isChecked)
            if (isChecked) {
                Toast.makeText(this,
                    "✅ Will auto-enable when DND turns on",
                    Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this,
                    "❌ DND sync disabled",
                    Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showDndPermissionDialog() {
        AlertDialog.Builder(this)
            .setTitle("DND Permission Required")
            .setMessage(
                "To automatically enable Do Not Disturb, " +
                        "please grant notification policy access " +
                        "on the next screen.\n\n" +
                        "Find 'Smart DND' and turn it ON."
            )
            .setPositiveButton("Open Settings") { _, _ ->
                DndHelper.enableDnd(this)
            }
            .setNegativeButton("Skip", null)
            .show()
    }

    private fun setupMessageEditor() {
        binding.btnSaveMessage.setOnClickListener {
            val newMessage = binding.etMessage.text.toString().trim()
            if (newMessage.isBlank()) {
                binding.tilMessage.error = "Message cannot be empty"
                return@setOnClickListener
            }
            binding.tilMessage.error = null
            viewModel.saveCurrentMessage(newMessage)
            Toast.makeText(this, "Message saved!", Toast.LENGTH_SHORT).show()
        }

        binding.btnResetMessage.setOnClickListener {
            val statusId = viewModel.selectedStatus.value?.id ?: return@setOnClickListener
            val defaultMsg = viewModel.statuses.find { it.id == statusId }?.defaultMessage
                ?: return@setOnClickListener
            binding.etMessage.setText(defaultMsg)
            viewModel.saveCurrentMessage(defaultMsg)
            Toast.makeText(this, "Reset to default", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupTimer() {
        binding.switchTimer.setOnCheckedChangeListener { _, isChecked ->
            binding.layoutTimerOptions.isVisible(isChecked)
            binding.layoutCustomTimer.isVisible(isChecked)
            if (!isChecked) {
                TimerManager.cancelTimer(this)
                binding.tvTimerCountdown.visibility = android.view.View.GONE
                timerHandler.removeCallbacks(timerRunnable)
            }
        }

        binding.btn30min.setOnClickListener { setTimer(30) }
        binding.btn1hour.setOnClickListener { setTimer(60) }
        binding.btn2hour.setOnClickListener { setTimer(120) }
        binding.btn4hour.setOnClickListener { setTimer(240) }

        binding.btnSetCustomTimer.setOnClickListener {
            val minutes = binding.etCustomTimer.text
                .toString().trim().toIntOrNull()
            if (minutes == null || minutes <= 0) {
                Toast.makeText(this,
                    "Enter a valid number of minutes",
                    Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            setTimer(minutes)
        }
    }

    private fun setTimer(minutes: Int) {
        if (viewModel.isAppEnabled.value != true) {
            Toast.makeText(this,
                "Please enable Auto Reply first",
                Toast.LENGTH_SHORT).show()
            return
        }
        TimerManager.startTimer(this, minutes)
        cachedTimerEndTime = System.currentTimeMillis() + minutes * 60_000L
        binding.tvTimerCountdown.visibility = android.view.View.VISIBLE
        timerHandler.removeCallbacks(timerRunnable)
        timerHandler.post(timerRunnable)

        val hours = minutes / 60
        val mins = minutes % 60
        val label = when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
        Toast.makeText(this,
            "⏰ Timer set for $label",
            Toast.LENGTH_SHORT).show()
    }

    private fun updateTimerCountdown() {
        val text = TimerManager.getRemainingTimeText(this)
        if (text.isEmpty() || text == "Expired") {
            binding.tvTimerCountdown.visibility = android.view.View.GONE
            timerHandler.removeCallbacks(timerRunnable)
            return
        }
        binding.tvTimerCountdown.visibility = android.view.View.VISIBLE
        binding.tvTimerCountdown.text = "⏱ $text"
    }

    private fun observeViewModel() {
        viewModel.isAppEnabled.observe(this) { enabled ->
            binding.switchAutoReply.isChecked = enabled
            binding.statusIndicator.text = if (enabled) "🟢 Active" else "🔴 Inactive"
        }

        viewModel.selectedStatus.observe(this) { status ->
            status ?: return@observe
            binding.tvCurrentStatus.text = "Current: ${status.emoji} ${status.displayName}"
            val savedMessage = viewModel.getMessageForStatus(status.id)
            binding.etMessage.setText(savedMessage)
            val index = viewModel.statuses.indexOfFirst { it.id == status.id }
            if (index >= 0) updateStatusButtonSelection(index)
        }

        viewModel.currentMessage.observe(this) { message ->
            val currentText = binding.etMessage.text.toString()
            if (currentText != message) {
                binding.etMessage.setText(message)
            }
        }

        viewModel.dndStatus.observe(this) { status ->
            binding.tvDndStatus.text = status
            binding.tvDndStatus.alpha =
                if (status.contains("Off", ignoreCase = true)) 0.5f else 1.0f
        }

        viewModel.hasAllPermissions.observe(this) { hasAll ->
            binding.bannerPermissions.isVisible(!hasAll)
        }

        viewModel.missingPermissions.observe(this) { missing ->
            if (missing.isNotEmpty()) {
                val names = missing.joinToString(", ") {
                    PermissionHelper.getPermissionFriendlyName(it)
                }
                binding.tvMissingPermissions.text = "⚠️ Missing: $names"
            }
        }
    }

    private fun startAutoResponderService() {
        val intent = Intent(this, AutoResponderService::class.java)
        startForegroundService(intent)
    }

    private fun stopAutoResponderService() {
        val intent = Intent(this, AutoResponderService::class.java).apply {
            action = AutoResponderService.ACTION_STOP
        }
        startService(intent)
    }

    private fun requestAllPermissions() {
        val missing = PermissionHelper.getMissingPermissions(this)
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    private fun showPermissionDeniedDialog(denied: List<String>) {
        val names = denied.joinToString("\n• ") {
            PermissionHelper.getPermissionFriendlyName(it)
        }
        AlertDialog.Builder(this)
            .setTitle("Permissions Required")
            .setMessage(
                "Smart Auto Responder needs these permissions to work:\n\n• $names\n\n" +
                        "Please grant them in Settings > Apps > Smart DND > Permissions."
            )
            .setPositiveButton("Grant Permissions") { _, _ -> requestAllPermissions() }
            .setNegativeButton("Later", null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        timerHandler.removeCallbacks(timerRunnable)
    }
}

// Extension function for View visibility
fun android.view.View.isVisible(visible: Boolean) {
    visibility = if (visible) android.view.View.VISIBLE else android.view.View.GONE
}
