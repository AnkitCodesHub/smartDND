package com.smartdnd.autoresponder.ui.main

import android.content.Intent
import android.os.Bundle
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
import com.smartdnd.autoresponder.utils.NotificationHelper
import com.smartdnd.autoresponder.utils.PermissionHelper
import com.smartdnd.autoresponder.viewmodel.MainViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()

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
        setSupportActionBar(binding.toolbar)

        NotificationHelper.createChannels(this)
        setupStatusButtons()
        setupToggle()
        setupMessageEditor()
        observeViewModel()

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
            val status = statuses.getOrNull(index) ?: return@forEachIndexed
            button.text = "${status.emoji} ${status.displayName}"
            button.setOnClickListener {
                viewModel.selectStatus(status.id)
                updateStatusButtonSelection(index)
            }
        }

        // Set initial selection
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
                Toast.makeText(this, "Please grant all permissions first", Toast.LENGTH_LONG).show()
                requestAllPermissions()
                return@setOnCheckedChangeListener
            }

            viewModel.setAppEnabled(isChecked)

            if (isChecked) {
                startAutoResponderService()
                Toast.makeText(this, "✅ Auto-reply enabled", Toast.LENGTH_SHORT).show()
            } else {
                stopAutoResponderService()
                Toast.makeText(this, "❌ Auto-reply disabled", Toast.LENGTH_SHORT).show()
            }
        }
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
            val defaultMsg = viewModel.statuses.find { it.id == statusId }?.defaultMessage ?: return@setOnClickListener
            binding.etMessage.setText(defaultMsg)
            viewModel.saveCurrentMessage(defaultMsg)
            Toast.makeText(this, "Reset to default", Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeViewModel() {
        viewModel.isAppEnabled.observe(this) { enabled ->
            binding.switchAutoReply.isChecked = enabled
            binding.statusIndicator.text = if (enabled) "🟢 Active" else "🔴 Inactive"
        }

        viewModel.selectedStatus.observe(this) { status ->
            status ?: return@observe
            binding.tvCurrentStatus.text = "Current: ${status.emoji} ${status.displayName}"
            // Update message field with saved message for this status
            val savedMessage = viewModel.getMessageForStatus(status.id)
            binding.etMessage.setText(savedMessage)
            // Update button selection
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
            binding.tvDndStatus.alpha = if (status.contains("Off", ignoreCase = true)) 0.5f else 1.0f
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
}

// Extension function for View visibility
fun android.view.View.isVisible(visible: Boolean) {
    visibility = if (visible) android.view.View.VISIBLE else android.view.View.GONE
}
