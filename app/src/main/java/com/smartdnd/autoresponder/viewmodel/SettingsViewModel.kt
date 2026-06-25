package com.smartdnd.autoresponder.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.smartdnd.autoresponder.data.PreferencesManager

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesManager(application)

    private val _smsCooldown = MutableLiveData(prefs.smsCooldownMinutes)
    val smsCooldown: LiveData<Int> = _smsCooldown

    private val _urgentWindow = MutableLiveData(prefs.urgentWindowMinutes)
    val urgentWindow: LiveData<Int> = _urgentWindow

    private val _drivingDetectionEnabled = MutableLiveData(prefs.isDrivingDetectionEnabled)
    val drivingDetectionEnabled: LiveData<Boolean> = _drivingDetectionEnabled

    fun setSmsCooldown(minutes: Int) {
        val clamped = minutes.coerceIn(1, 60)
        prefs.smsCooldownMinutes = clamped
        _smsCooldown.value = clamped
    }

    fun setUrgentWindow(minutes: Int) {
        val clamped = minutes.coerceIn(1, 10)
        prefs.urgentWindowMinutes = clamped
        _urgentWindow.value = clamped
    }

    fun setDrivingDetectionEnabled(enabled: Boolean) {
        prefs.isDrivingDetectionEnabled = enabled
        _drivingDetectionEnabled.value = enabled
    }

    fun resetToDefaults() {
        setSmsCooldown(5)
        setUrgentWindow(2)
    }
}