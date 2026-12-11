package com.domodash.app.data.remote

import com.domodash.app.data.remote.dto.DomoticzCommandResponse
import com.domodash.app.data.remote.dto.DomoticzDevicesResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface DomoticzApi {

    @GET("json.htm")
    suspend fun getDevices(
        @Query("type") type: String = "command",
        @Query("param") param: String = "getdevices",
        @Query("filter") filter: String = "all",
        @Query("used") used: String = "true"
    ): DomoticzDevicesResponse

    @GET("json.htm")
    suspend fun switchLight(
        @Query("type") type: String = "command",
        @Query("param") param: String = "switchlight",
        @Query("idx") idx: String,
        @Query("switchcmd") switchCmd: String
    ): DomoticzCommandResponse

    @GET("json.htm")
    suspend fun setThermostatSetpoint(
        @Query("type") type: String = "command",
        @Query("param") param: String = "setsetpoint",
        @Query("idx") idx: String,
        @Query("setpoint") setpoint: Double
    ): DomoticzCommandResponse

    @GET("json.htm")
    suspend fun switchScene(
        @Query("type") type: String = "command",
        @Query("param") param: String = "switchscene",
        @Query("idx") idx: String,
        @Query("switchcmd") switchCmd: String = "On"
    ): DomoticzCommandResponse
}
