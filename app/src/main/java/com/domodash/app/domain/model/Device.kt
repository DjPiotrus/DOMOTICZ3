package com.domodash.app.domain.model

sealed class Device(
    open val idx: String,
    open val name: String,
    open val isFavorite: Boolean
) {
    data class Switch(
        override val idx: String,
        override val name: String,
        override val isFavorite: Boolean,
        val isOn: Boolean,
        val switchType: String
    ) : Device(idx, name, isFavorite)

    data class Thermostat(
        override val idx: String,
        override val name: String,
        override val isFavorite: Boolean,
        val currentSetpoint: Double,
        val currentTemp: Double? = null
    ) : Device(idx, name, isFavorite)

    data class Scene(
        override val idx: String,
        override val name: String,
        override val isFavorite: Boolean,
        val isGroup: Boolean
    ) : Device(idx, name, isFavorite)

    data class Sensor(
        override val idx: String,
        override val name: String,
        override val isFavorite: Boolean,
        val displayValue: String,
        val sensorCategory: SensorCategory
    ) : Device(idx, name, isFavorite)
}

enum class SensorCategory { TEMPERATURE, HUMIDITY, POWER, SECURITY, OTHER }
