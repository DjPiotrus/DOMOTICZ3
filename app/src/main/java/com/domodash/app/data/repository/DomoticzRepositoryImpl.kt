package com.domodash.app.data.repository

import com.domodash.app.data.remote.DomoticzApi
import com.domodash.app.data.remote.dto.DeviceDto
import com.domodash.app.domain.model.Device
import com.domodash.app.domain.model.SensorCategory
import com.domodash.app.domain.repository.DomoticzRepository

class DomoticzRepositoryImpl(
    private val api: DomoticzApi
) : DomoticzRepository {

    override suspend fun getDevices(): List<Device> {
        val response = api.getDevices()
        if (response.status != "OK" || response.result == null) {
            return emptyList()
        }
        return response.result.mapNotNull { dto -> mapDtoToDevice(dto) }
    }

    override suspend fun toggleSwitch(idx: String, turnOn: Boolean): Boolean {
        val cmd = if (turnOn) "On" else "Off"
        return try {
            api.switchLight(idx = idx, switchCmd = cmd).status == "OK"
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun setThermostatSetpoint(idx: String, setpoint: Double): Boolean {
        return try {
            api.setThermostatSetpoint(idx = idx, setpoint = setpoint).status == "OK"
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun triggerScene(idx: String): Boolean {
        return try {
            api.switchScene(idx = idx, switchCmd = "On").status == "OK"
        } catch (e: Exception) {
            false
        }
    }

    private fun mapDtoToDevice(dto: DeviceDto): Device? {
        val isFav = dto.favorite == 1
        return when {
            dto.type.equals("Thermostat", ignoreCase = true) ||
                dto.subType.equals("SetPoint", ignoreCase = true) -> {
                val sp = dto.setPoint?.toDoubleOrNull() ?: dto.data.toDoubleOrNull() ?: 20.0
                Device.Thermostat(
                    idx = dto.idx,
                    name = dto.name,
                    isFavorite = isFav,
                    currentSetpoint = sp,
                    currentTemp = dto.temp
                )
            }

            dto.type.equals("Scene", ignoreCase = true) ||
                dto.type.equals("Group", ignoreCase = true) -> {
                Device.Scene(
                    idx = dto.idx,
                    name = dto.name,
                    isFavorite = isFav,
                    isGroup = dto.type.equals("Group", ignoreCase = true)
                )
            }

            dto.switchType != null || dto.type.startsWith("Light", ignoreCase = true) -> {
                val statusLower = dto.status?.lowercase() ?: ""
                val isOn = statusLower == "on" || statusLower.startsWith("set level") || statusLower == "open"
                Device.Switch(
                    idx = dto.idx,
                    name = dto.name,
                    isFavorite = isFav,
                    isOn = isOn,
                    switchType = dto.switchType ?: "On/Off"
                )
            }

            else -> {
                val category = when {
                    dto.type.contains("Temp", ignoreCase = true) -> SensorCategory.TEMPERATURE
                    dto.type.contains("Humidity", ignoreCase = true) -> SensorCategory.HUMIDITY
                    dto.type.contains("Usage", ignoreCase = true) ||
                        dto.subType?.contains("kWh", ignoreCase = true) == true -> SensorCategory.POWER
                    else -> SensorCategory.OTHER
                }
                Device.Sensor(
                    idx = dto.idx,
                    name = dto.name,
                    isFavorite = isFav,
                    displayValue = dto.data,
                    sensorCategory = category
                )
            }
        }
    }
}
