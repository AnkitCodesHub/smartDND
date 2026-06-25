package com.smartdnd.autoresponder.ui.settings

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.smartdnd.autoresponder.databinding.ActivitySettingsBinding
import com.smartdnd.autoresponder.utils.ActivityRecognitionHelper
import com.smartdnd.autoresponder.viewmodel.SettingsViewModel

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val viewModel: SettingsViewModel by viewModels()

    private val activityRecognitionPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setDrivingDetectionEnabled(true)
            ActivityRecognitionHelper.register(this)
        } else {
            binding.switchDrivingDetection.isChecked = false
            Toast.makeText(
                this,
                "Activity permission is required for driving detection",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.apply {
            title = "Settings"
            setDisplayHomeAsUpEnabled(true)
        }

        setupSliders()
        setupButtons()
        setupDrivingDetection()
        observeViewModel()
    }

    private fun setupSliders() {
        binding.sliderCooldown.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                val minutes = value.toInt()
                binding.tvCooldownValue.text = "$minutes min"
                viewModel.setSmsCooldown(minutes)
            }
        }

        binding.sliderUrgentWindow.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                val minutes = value.toInt()
                binding.tvUrgentValue.text = "$minutes min"
                viewModel.setUrgentWindow(minutes)
            }
        }
    }

    private fun setupButtons() {
        binding.btnResetSettings.setOnClickListener {
            viewModel.resetToDefaults()
            Toast.makeText(this, "Settings reset to defaults", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupDrivingDetection() {
        binding.switchDrivingDetection.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                if (hasActivityRecognitionPermission()) {
                    viewModel.setDrivingDetectionEnabled(true)
                    ActivityRecognitionHelper.register(this)
                } else {
                    requestActivityRecognitionPermission()
                }
            } else {
                viewModel.setDrivingDetectionEnabled(false)
                ActivityRecognitionHelper.unregister(this)
            }
        }
    }

    private fun hasActivityRecognitionPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return androidx.core.content.ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    private fun requestActivityRecognitionPermission() {
        activityRecognitionPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
    }

    private fun observeViewModel() {
        viewModel.smsCooldown.observe(this) { minutes ->
            binding.sliderCooldown.value = minutes.toFloat()
            binding.tvCooldownValue.text = "$minutes min"
        }

        viewModel.urgentWindow.observe(this) { minutes ->
            binding.sliderUrgentWindow.value = minutes.toFloat()
            binding.tvUrgentValue.text = "$minutes min"
        }

        viewModel.drivingDetectionEnabled.observe(this) { enabled ->
            binding.switchDrivingDetection.isChecked = enabled
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}