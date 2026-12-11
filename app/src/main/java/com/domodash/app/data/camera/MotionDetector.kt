package com.domodash.app.data.camera

import android.content.Context
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Lekki detektor ruchu oparty o analizę płaszczyzny luminancji (Y z YUV_420_888).
 * Działa w niskiej rozdzielczości (160x120) przy ~3 FPS, minimalizując zużycie CPU.
 */
class MotionDetector(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val onMotionDetected: () -> Unit
) {
    private val executor = Executors.newSingleThreadExecutor()
    private var previousFrame: ByteArray? = null
    private var lastProcessedTimestamp = 0L
    private var cameraProvider: ProcessCameraProvider? = null

    @Volatile
    var sensitivity: Int = 25 // 5..95

    @Volatile
    var isEnabled: Boolean = true

    fun start() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()
                bindAnalysisUseCase()
            } catch (_: Exception) {
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun bindAnalysisUseCase() {
        val provider = cameraProvider ?: return
        provider.unbindAll()

        val resolutionSelector = ResolutionSelector.Builder()
            .setResolutionStrategy(
                ResolutionStrategy(
                    Size(160, 120),
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                )
            )
            .build()

        val imageAnalysis = ImageAnalysis.Builder()
            .setResolutionSelector(resolutionSelector)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()

        imageAnalysis.setAnalyzer(executor) { imageProxy ->
            analyzeFrame(imageProxy)
        }

        val cameraSelector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }

        try {
            provider.bindToLifecycle(lifecycleOwner, cameraSelector, imageAnalysis)
        } catch (_: Exception) {
        }
    }

    private fun analyzeFrame(imageProxy: ImageProxy) {
        try {
            if (!isEnabled) return

            val now = System.currentTimeMillis()
            // Ograniczenie analizy do ~3 klatek na sekundę (oszczędność procesora i baterii)
            if (now - lastProcessedTimestamp < 320L) return
            lastProcessedTimestamp = now

            val yBuffer = imageProxy.planes[0].buffer
            val dataSize = yBuffer.remaining()
            val currentFrame = ByteArray(dataSize)
            yBuffer.get(currentFrame)

            val prev = previousFrame
            if (prev != null && prev.size == currentFrame.size) {
                // Próg różnicy jasności pojedynczego piksela (im wyższa czułość, tym niższy próg)
                val pixelDiffThreshold = (110 - sensitivity).coerceIn(15, 95)
                var changedPixels = 0
                val step = 4 // Próbkowanie co 4 piksel
                var sampledCount = 0

                for (i in currentFrame.indices step step) {
                    val lumaCurr = currentFrame[i].toInt() and 0xFF
                    val lumaPrev = prev[i].toInt() and 0xFF
                    if (abs(lumaCurr - lumaPrev) > pixelDiffThreshold) {
                        changedPixels++
                    }
                    sampledCount++
                }

                // Jeśli ponad 4% próbkowanych pikseli zmieniło jasność -> wykryto ruch
                if (sampledCount > 0 && (changedPixels.toFloat() / sampledCount) > 0.04f) {
                    onMotionDetected()
                }
            }
            previousFrame = currentFrame
        } finally {
            imageProxy.close()
        }
    }

    fun stop() {
        cameraProvider?.unbindAll()
        executor.shutdown()
    }
}
