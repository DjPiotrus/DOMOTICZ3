package com.domodash.app.data.remote

import com.domodash.app.data.local.ServerConfig
import okhttp3.Credentials
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

class DynamicConnectionInterceptor(
    private val configProvider: () -> ServerConfig
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val config = configProvider()
        var request = chain.request()

        val targetBaseUrl = config.baseUrl.toHttpUrlOrNull()
        if (targetBaseUrl != null) {
            val newUrl = request.url.newBuilder()
                .scheme(targetBaseUrl.scheme)
                .host(targetBaseUrl.host)
                .port(targetBaseUrl.port)
                .build()
            request = request.newBuilder().url(newUrl).build()
        }

        if (config.username.isNotBlank() || config.password.isNotBlank()) {
            val credentials = Credentials.basic(config.username, config.password)
            request = request.newBuilder()
                .header("Authorization", credentials)
                .build()
        }

        return chain.proceed(request)
    }
}
