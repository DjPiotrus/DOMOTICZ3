package com.domodash.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.domodash.app.data.camera.MotionDetector
import com.domodash.app.data.local.ServerConfig
import com.domodash.app.data.local.SettingsDataStore
import com.domodash.app.data.remote.DomoticzApi
import com.domodash.app.data.remote.DynamicConnectionInterceptor
import com.domodash.app.data.repository.DomoticzRepositoryImpl
import com.domodash.app.presentation.dashboard.DashboardScreen
import com.domodash.app.presentation.dashboard.DashboardViewModel
import com.domodash.app.presentation.dashboard.DashboardViewModelFactory
import com.domodash.app.presentation.theme.DomoDashTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private var currentConfig = ServerConfig()
    private var motionDetector: MotionDetector? = null
    private lateinit var viewModel: DashboardViewModel

    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startMotionDetection()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemUI()

        val settingsDataStore = SettingsDataStore(applicationContext)
        currentConfig = runBlocking { settingsDataStore.serverConfigFlow.first() }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(DynamicConnectionInterceptor { currentConfig })
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(currentConfig.baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val api = retrofit.create(DomoticzApi::class.java)
        val repository = DomoticzRepositoryImpl(api)
        val factory = DashboardViewModelFactory(repository, settingsDataStore)
        viewModel = ViewModelProvider(this, factory)[DashboardViewModel::class.java]

        // Obserwacja zmian ustawień (IP, czułość ruchu, włączenie/wyłączenie kamery)
        lifecycleScope.launch {
            viewModel.serverConfig.collect { config ->
                currentConfig = config
                motionDetector?.isEnabled = config.wakeOnMotionEnabled
                motionDetector?.sensitivity = config.motionSensitivity
            }
        }

        checkAndStartCameraMotion()

        setContent {
            DomoDashTheme {
                DashboardScreen(viewModel = viewModel)
            }
        }
    }

    private fun checkAndStartCameraMotion() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startMotionDetection()
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startMotionDetection() {
        if (motionDetector != null) return
        motionDetector = MotionDetector(
            context = this,
            lifecycleOwner = this,
            onMotionDetected = {
                runOnUiThread {
                    viewModel.onUserOrMotionActivity()
                }
            }
        ).apply {
            isEnabled = currentConfig.wakeOnMotionEnabled
            sensitivity = currentConfig.motionSensitivity
            start()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        motionDetector?.stop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUI()
    }

    private fun hideSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).let { controller ->
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}
