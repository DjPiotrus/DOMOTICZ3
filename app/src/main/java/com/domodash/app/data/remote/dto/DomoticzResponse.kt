package com.domodash.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class DomoticzDevicesResponse(
    @SerializedName("status") val status: String,
    @SerializedName("result") val result: List<DeviceDto>?
)

data class DeviceDto(
    @SerializedName("idx") val idx: String,
    @SerializedName("Name") val name: String,
    @SerializedName("Type") val type: String,
    @SerializedName("SubType") val subType: String?,
    @SerializedName("Status") val status: String?,
    @SerializedName("Data") val data: String,
    @SerializedName("SetPoint") val setPoint: String?,
    @SerializedName("Temp") val temp: Double?,
    @SerializedName("Humidity") val humidity: Int?,
    @SerializedName("SwitchType") val switchType: String?,
    @SerializedName("Level") val level: Int?,
    @SerializedName("Favorite") val favorite: Int
)

data class DomoticzCommandResponse(
    @SerializedName("status") val status: String,
    @SerializedName("title") val title: String
)
