package com.domodash.app.domain.repository

import com.domodash.app.domain.model.Device

interface DomoticzRepository {
    suspend fun getDevices(): List<Device>
    suspend fun toggleSwitch(idx: String, turnOn: Boolean): Boolean
    suspend fun setThermostatSetpoint(idx: String, setpoint: Double): Boolean
    suspend fun triggerScene(idx: String): Boolean
}
