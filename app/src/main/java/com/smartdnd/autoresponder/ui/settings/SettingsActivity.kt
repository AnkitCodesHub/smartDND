package com.smartdnd.autoresponder.ui.settings

import android.os.Bundle
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.smartdnd.autoresponder.databinding.ActivitySettingsBinding
import com.smartdnd.autoresponder.viewmodel.SettingsViewModel

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val viewModel: SettingsViewModel by viewModels()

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

    private fun observeViewModel() {
        viewModel.smsCooldown.observe(this) { minutes ->
            binding.sliderCooldown.value = minutes.toFloat()
            binding.tvCooldownValue.text = "$minutes min"
        }

        viewModel.urgentWindow.observe(this) { minutes ->
            binding.sliderUrgentWindow.value = minutes.toFloat()
            binding.tvUrgentValue.text = "$minutes min"
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}
