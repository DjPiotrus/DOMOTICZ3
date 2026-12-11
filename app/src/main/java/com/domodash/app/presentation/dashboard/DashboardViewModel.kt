package com.domodash.app.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.domodash.app.data.local.ServerConfig
import com.domodash.app.data.local.SettingsDataStore
import com.domodash.app.domain.model.Device
import com.domodash.app.domain.repository.DomoticzRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

class DashboardViewModel(
    private val repository: DomoticzRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _devices = MutableStateFlow<List<Device>>(emptyList())
    val devices: StateFlow<List<Device>> = _devices.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _onlyFavorites = MutableStateFlow(false)
    val onlyFavorites: StateFlow<Boolean> = _onlyFavorites.asStateFlow()

    // Stan wygaszacza / Wake-on-Motion
    private val _isScreenDimmed = MutableStateFlow(false)
    val isScreenDimmed: StateFlow<Boolean> = _isScreenDimmed.asStateFlow()

    private var lastActivityTimestamp = System.currentTimeMillis()

    val serverConfig: StateFlow<ServerConfig> = settingsDataStore.serverConfigFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, ServerConfig())

    init {
        startPollingDevices()
        startInactivityWatcher()
    }

    private fun startPollingDevices() {
        viewModelScope.launch {
            while (isActive) {
                refreshNow()
                delay(3000)
            }
        }
    }

    private fun startInactivityWatcher() {
        viewModelScope.launch {
            while (isActive) {
                delay(1000)
                val config = serverConfig.value
                if (config.wakeOnMotionEnabled) {
                    val elapsedSeconds = (System.currentTimeMillis() - lastActivityTimestamp) / 1000
                    if (elapsedSeconds >= config.dimTimeoutSeconds && !_isScreenDimmed.value) {
                        _isScreenDimmed.value = true
                    }
                } else if (_isScreenDimmed.value) {
                    _isScreenDimmed.value = false
                }
            }
        }
    }

    fun onUserOrMotionActivity() {
        lastActivityTimestamp = System.currentTimeMillis()
        if (_isScreenDimmed.value) {
            _isScreenDimmed.value = false
        }
    }

    fun refreshNow() {
        viewModelScope.launch {
            try {
                val result = repository.getDevices()
                _devices.value = result
                _isConnected.value = true
                _errorMessage.value = null
            } catch (e: Exception) {
                _isConnected.value = false
                _errorMessage.value = e.localizedMessage ?: "Błąd połączenia z Domoticz"
            }
        }
    }

    fun toggleFavoritesFilter() {
        onUserOrMotionActivity()
        _onlyFavorites.value = !_onlyFavorites.value
    }

    fun toggleSwitch(device: Device.Switch) {
        onUserOrMotionActivity()
        viewModelScope.launch {
            val newState = !device.isOn
            _devices.value = _devices.value.map {
                if (it.idx == device.idx && it is Device.Switch) it.copy(isOn = newState) else it
            }
            repository.toggleSwitch(device.idx, newState)
        }
    }

    fun changeThermostatSetpoint(device: Device.Thermostat, delta: Double) {
        onUserOrMotionActivity()
        viewModelScope.launch {
            val rawSetpoint = (device.currentSetpoint + delta).coerceIn(5.0, 35.0)
            val roundedSetpoint = String.format(Locale.US, "%.1f", rawSetpoint).toDouble()
            _devices.value = _devices.value.map {
                if (it.idx == device.idx && it is Device.Thermostat) {
                    it.copy(currentSetpoint = roundedSetpoint)
                } else {
                    it
                }
            }
            repository.setThermostatSetpoint(device.idx, roundedSetpoint)
        }
    }

    fun triggerScene(device: Device.Scene) {
        onUserOrMotionActivity()
        viewModelScope.launch {
            repository.triggerScene(device.idx)
        }
    }

    fun saveServerSettings(
        url: String,
        user: String,
        pass: String,
        wakeOnMotion: Boolean,
        dimTimeout: Int,
        sensitivity: Int
    ) {
        onUserOrMotionActivity()
        viewModelScope.launch {
            settingsDataStore.saveConfig(url, user, pass, wakeOnMotion, dimTimeout, sensitivity)
            refreshNow()
        }
    }
}

class DashboardViewModelFactory(
    private val repository: DomoticzRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DashboardViewModel(repository, settingsDataStore) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
