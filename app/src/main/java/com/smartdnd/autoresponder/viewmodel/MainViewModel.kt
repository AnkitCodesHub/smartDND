package com.smartdnd.autoresponder.viewmodel

import android.app.Application
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.smartdnd.autoresponder.data.AppConstants
import com.smartdnd.autoresponder.data.PreferencesManager
import com.smartdnd.autoresponder.data.UserStatus
import com.smartdnd.autoresponder.utils.DndHelper
import com.smartdnd.autoresponder.utils.PermissionHelper

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PreferencesManager(application)

    private val _isAppEnabled = MutableLiveData(prefs.isAppEnabled)
    val isAppEnabled: LiveData<Boolean> = _isAppEnabled

    private val _selectedStatus = MutableLiveData(UserStatus.fromId(prefs.selectedStatusId))
    val selectedStatus: LiveData<UserStatus?> = _selectedStatus

    private val _currentMessage = MutableLiveData(prefs.getCurrentMessage())
    val currentMessage: LiveData<String> = _currentMessage

    private val _dndStatus = MutableLiveData(DndHelper.getDndStatusText(application))
    val dndStatus: LiveData<String> = _dndStatus

    private val _hasAllPermissions = MutableLiveData(PermissionHelper.hasAllPermissions(application))
    val hasAllPermissions: LiveData<Boolean> = _hasAllPermissions

    private val _missingPermissions = MutableLiveData(PermissionHelper.getMissingPermissions(application))
    val missingPermissions: LiveData<List<String>> = _missingPermissions

    val statuses: List<UserStatus> = UserStatus.allStatuses()

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        when (key) {
            AppConstants.KEY_APP_ENABLED -> _isAppEnabled.postValue(prefs.isAppEnabled)
            AppConstants.KEY_SELECTED_STATUS -> {
                _selectedStatus.postValue(UserStatus.fromId(prefs.selectedStatusId))
                _currentMessage.postValue(prefs.getCurrentMessage())
            }
        }
    }

    init {
        prefs.registerListener(prefListener)
    }

    fun setAppEnabled(enabled: Boolean) {
        prefs.isAppEnabled = enabled
        _isAppEnabled.value = enabled
    }

    fun selectStatus(statusId: String) {
        prefs.selectedStatusId = statusId
        _selectedStatus.value = UserStatus.fromId(statusId)
        _currentMessage.value = prefs.getCurrentMessage()
    }

    fun saveCurrentMessage(message: String) {
        prefs.setMessageForStatus(prefs.selectedStatusId, message)
        _currentMessage.value = message
    }

    fun getMessageForStatus(statusId: String): String {
        return prefs.getMessageForStatus(statusId)
    }

    fun refreshDndStatus() {
        _dndStatus.value = DndHelper.getDndStatusText(getApplication())
    }

    fun refreshPermissions() {
        val app = getApplication<Application>()
        _hasAllPermissions.value = PermissionHelper.hasAllPermissions(app)
        _missingPermissions.value = PermissionHelper.getMissingPermissions(app)
    }

    override fun onCleared() {
        super.onCleared()
        prefs.unregisterListener(prefListener)
    }
    fun getDndSyncEnabled(): Boolean = prefs.isDndSyncEnabled

    fun setDndSyncEnabled(enabled: Boolean) {
        prefs.isDndSyncEnabled = enabled
    }
}
