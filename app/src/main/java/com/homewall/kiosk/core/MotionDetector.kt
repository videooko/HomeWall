package com.homewall.kiosk.core

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.Image
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.util.Size
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Low-overhead front camera motion detector using Camera2 YUV_420_888 smallest supported resolution.
 */
class MotionDetector(
    private val context: Context,
    private val onMotionDetected: () -> Unit
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val analyzer = FrameDiffAnalyzer(sampleStep = 4)
    private val running = AtomicBoolean(false)

    private var handlerThread: HandlerThread? = null
    private var backgroundHandler: Handler? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null

    @Volatile private var sensitivity: Int = 70
    @Volatile private var intervalMs: Long = 600L
    @Volatile private var lastAnalyzedAt: Long = 0L
    @Volatile private var requestCamshot: Boolean = false

    fun updateConfig(sensitivity: Int, intervalMs: Int) {
        this.sensitivity = sensitivity.coerceIn(1, 100)
        this.intervalMs = intervalMs.coerceIn(200, 5000).toLong()
    }

    @SuppressLint("MissingPermission")
    fun start(sensitivity: Int, intervalMs: Int): Boolean {
        updateConfig(sensitivity, intervalMs)
        if (running.get()) return true
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "Camera permission not granted; motion detector not started")
            return false
        }
        val camInfo = selectFrontCamera() ?: run {
            Log.w(TAG, "No suitable camera found for motion detection")
            return false
        }

        running.set(true)
        analyzer.reset()
        handlerThread = HandlerThread("HomeWallMotion").also { it.start() }
        backgroundHandler = Handler(handlerThread!!.looper)

        val size = camInfo.second
        imageReader = ImageReader.newInstance(size.width, size.height, ImageFormat.YUV_420_888, 2).apply {
            setOnImageAvailableListener({ reader ->
                val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
                try {
                    handleImage(image)
                } catch (e: Exception) {
                    Log.w(TAG, "Frame processing error", e)
                } finally {
                    image.close()
                }
            }, backgroundHandler)
        }

        return try {
            cameraManager.openCamera(camInfo.first, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    if (!running.get()) {
                        camera.close()
                        return
                    }
                    cameraDevice = camera
                    createSession(camera)
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    cameraDevice = null
                    running.set(false)
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    Log.e(TAG, "Camera error: $error")
                    camera.close()
                    cameraDevice = null
                    running.set(false)
                }
            }, backgroundHandler)
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to open camera", e)
            stop()
            false
        }
    }

    fun requestFreshCamshot() {
        requestCamshot = true
    }

    fun stop() {
        running.set(false)
        try { captureSession?.close() } catch (_: Exception) {}
        captureSession = null
        try { cameraDevice?.close() } catch (_: Exception) {}
        cameraDevice = null
        try { imageReader?.close() } catch (_: Exception) {}
        imageReader = null
        handlerThread?.quitSafely()
        handlerThread = null
        backgroundHandler = null
        analyzer.reset()
    }

    private fun createSession(camera: CameraDevice) {
        val surface = imageReader?.surface ?: return
        try {
            @Suppress("DEPRECATION")
            camera.createCaptureSession(
                listOf(surface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        if (!running.get()) return
                        captureSession = session
                        try {
                            val req = camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                                addTarget(surface)
                                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                            }
                            session.setRepeatingRequest(req.build(), null, backgroundHandler)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed starting repeating request", e)
                        }
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        Log.e(TAG, "Camera capture session configuration failed")
                    }
                },
                backgroundHandler
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed creating camera session", e)
        }
    }

    private fun handleImage(image: Image) {
        val now = System.currentTimeMillis()
        val captureShot = requestCamshot
        if (!captureShot && (now - lastAnalyzedAt) < intervalMs) {
            return
        }
        lastAnalyzedAt = now

        val yPlane = image.planes[0]
        val yBuffer = yPlane.buffer
        val rowStride = yPlane.rowStride
        val pixelStride = yPlane.pixelStride
        val width = image.width
        val height = image.height

        val yBytes = ByteArray(width * height)
        if (pixelStride == 1 && rowStride == width) {
            yBuffer.get(yBytes, 0, yBytes.size)
        } else {
            val rowData = ByteArray(rowStride)
            var outIdx = 0
            for (row in 0 until height) {
                yBuffer.position(row * rowStride)
                val remaining = yBuffer.remaining().coerceAtMost(rowStride)
                yBuffer.get(rowData, 0, remaining)
                var col = 0
                while (col < width) {
                    yBytes[outIdx++] = rowData[(col * pixelStride).coerceAtMost(remaining - 1)]
                    col++
                }
            }
        }

        if (captureShot || KioskState.lastCamshotJpeg == null) {
            requestCamshot = false
            KioskState.lastCamshotJpeg = encodeYuvToJpeg(image)
        }

        // Ignore transient illumination shifts caused by our own screen turning off/dimming
        if (now < KioskState.motionSuppressUntilMs) {
            analyzer.reset()
            return
        }

        if (analyzer.analyze(yBytes, sensitivity)) {
            KioskState.lastMotionTimestamp = now
            KioskState.motionActive = true
            onMotionDetected()
        }
    }

    private fun encodeYuvToJpeg(image: Image): ByteArray? {
        return try {
            val width = image.width
            val height = image.height
            val yPlane = image.planes[0]
            val uPlane = image.planes[1]
            val vPlane = image.planes[2]

            val nv21 = ByteArray(width * height * 3 / 2)
            // Copy Y
            val yBuf = yPlane.buffer
            yBuf.rewind()
            var pos = 0
            if (yPlane.rowStride == width && yPlane.pixelStride == 1) {
                yBuf.get(nv21, 0, width * height)
                pos = width * height
            } else {
                for (row in 0 until height) {
                    yBuf.position(row * yPlane.rowStride)
                    yBuf.get(nv21, pos, width)
                    pos += width
                }
            }
            // Interleave V and U into NV21
            val uBuf = uPlane.buffer
            val vBuf = vPlane.buffer
            val uvHeight = height / 2
            val uvWidth = width / 2
            for (row in 0 until uvHeight) {
                for (col in 0 until uvWidth) {
                    val vIdx = row * vPlane.rowStride + col * vPlane.pixelStride
                    val uIdx = row * uPlane.rowStride + col * uPlane.pixelStride
                    if (vIdx < vBuf.limit() && uIdx < uBuf.limit() && pos + 1 < nv21.size) {
                        nv21[pos++] = vBuf.get(vIdx)
                        nv21[pos++] = uBuf.get(uIdx)
                    }
                }
            }
            val out = ByteArrayOutputStream()
            val yuv = YuvImage(nv21, ImageFormat.NV21, width, height, null)
            yuv.compressToJpeg(Rect(0, 0, width, height), 75, out)
            out.toByteArray()
        } catch (e: Exception) {
            Log.w(TAG, "Failed encoding camshot JPEG", e)
            null
        }
    }

    private fun selectFrontCamera(): Pair<String, Size>? {
        return try {
            var fallbackId: String? = null
            var chosenId: String? = null
            for (id in cameraManager.cameraIdList) {
                val chars = cameraManager.getCameraCharacteristics(id)
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (facing == CameraCharacteristics.LENS_FACING_FRONT) {
                    chosenId = id
                    break
                } else if (fallbackId == null) {
                    fallbackId = id
                }
            }
            val id = chosenId ?: fallbackId ?: return null
            val chars = cameraManager.getCameraCharacteristics(id)
            val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP) ?: return null
            val sizes = map.getOutputSizes(ImageFormat.YUV_420_888) ?: return null
            val preferred = sizes
                .filter { it.width >= 160 && it.height >= 120 }
                .minByOrNull { it.width * it.height }
                ?: sizes.minByOrNull { it.width * it.height }
                ?: return null
            Pair(id, preferred)
        } catch (e: Exception) {
            Log.e(TAG, "Error selecting camera", e)
            null
        }
    }

    companion object {
        private const val TAG = "HomeWallMotion"
    }
}
