package com.infiniteclone.app

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.os.Handler
import android.os.HandlerThread
import androidx.core.content.ContextCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Intruder selfie: real front-camera capture on a failed unlock.
 *
 * Privacy contract (shown to the user before enabling):
 * - Off by default, per clone. Enabling asks for the CAMERA permission.
 * - A photo is taken only after a failed PIN or biometric unlock of that
 *   clone, while Infinite Clone is in the foreground. There is no
 *   background or silent capture outside that moment.
 * - Photos and the attempt log live only inside that clone's private
 *   isolated tree (app-private storage). Nothing is uploaded, shared or
 *   added to the device gallery. Deleting the clone deletes them.
 * - If the permission is denied, the device has no front camera, or the
 *   camera errors, no photo is taken and the log says so plainly.
 */
object IntruderSelfie {
    const val PRIVACY_NOTICE =
        "When intruder selfie is on for a clone, a failed PIN or biometric " +
            "unlock takes one photo with the front camera.\n\n" +
            "• Photos and the attempt log are stored only in that clone's " +
            "private space inside Infinite Clone.\n" +
            "• Nothing is uploaded, shared, or added to your gallery.\n" +
            "• Capture happens only at a failed unlock, never in the background.\n" +
            "• Deleting the clone deletes its photos and log.\n" +
            "• You can turn this off at any time; turning it off stops future photos.\n\n" +
            "Android will ask for camera permission. If you deny it, no photo " +
            "can be taken and only the failed attempt is logged."

    fun hasCameraPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    fun hasFrontCamera(context: Context): Boolean {
        val manager = context.getSystemService(CameraManager::class.java) ?: return false
        return runCatching {
            manager.cameraIdList.any { id ->
                manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_FRONT
            }
        }.getOrDefault(false)
    }

    /** Directory holding this clone's intruder photos, inside its tree. */
    fun photoDir(store: CloneStore, cloneId: String): File =
        store.paths.resolveInside(cloneId, "files/intruder").apply { mkdirs() }

    fun photos(store: CloneStore, cloneId: String): List<File> =
        photoDir(store, cloneId).listFiles()
            ?.filter { it.isFile && it.name.endsWith(".jpg") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()

    fun logFile(store: CloneStore, cloneId: String): File =
        store.paths.resolveInside(cloneId, "files/intruder_attempts.log")

    fun photoFileName(nowMillis: Long): String = IntruderLogFormat.photoFileName(nowMillis)

    fun logLine(nowMillis: Long, reason: String, result: String, photoName: String?): String =
        IntruderLogFormat.logLine(nowMillis, reason, result, photoName)

    fun appendLog(
        store: CloneStore,
        cloneId: String,
        reason: String,
        result: String,
        photoName: String?,
        nowMillis: Long = System.currentTimeMillis(),
    ) {
        val log = logFile(store, cloneId)
        log.parentFile?.mkdirs()
        log.appendText(logLine(nowMillis, reason, result, photoName))
    }

    /**
     * Handles one failed unlock. Always appends a timestamped log entry.
     * Takes a photo only when the clone has intruder selfie enabled and
     * the camera permission is granted. [onDone] is called on the main
     * thread with a plain-English result for the user.
     */
    fun onFailedUnlock(
        context: Context,
        store: CloneStore,
        clone: CloneProfile,
        reason: String,
        onDone: (String) -> Unit,
    ) {
        if (!clone.intruderSelfie) {
            appendLog(store, clone.id, reason, "photo not taken: intruder selfie is off", null)
            onDone("Failed unlock logged. Intruder selfie is off for this clone.")
            return
        }
        if (!hasCameraPermission(context)) {
            appendLog(store, clone.id, reason, "photo not taken: camera permission not granted", null)
            onDone("Failed unlock logged. No photo: camera permission is not granted.")
            return
        }
        if (!hasFrontCamera(context)) {
            appendLog(store, clone.id, reason, "photo not taken: no front camera", null)
            onDone("Failed unlock logged. No photo: this device has no front camera.")
            return
        }
        val now = System.currentTimeMillis()
        val target = File(photoDir(store, clone.id), photoFileName(now))
        FrontCameraCapture(context).capture(target) { ok, detail ->
            if (ok) {
                appendLog(store, clone.id, reason, "photo saved", target.name, now)
                onDone("Failed unlock logged with a front-camera photo, stored privately in this clone.")
            } else {
                target.delete()
                appendLog(store, clone.id, reason, "photo failed: $detail", null, now)
                onDone("Failed unlock logged. No photo: $detail")
            }
        }
    }
}

/**
 * Minimal Camera2 still capture: front camera, JPEG via [ImageReader], no
 * preview surface and no extra dependencies. Runs on a background thread;
 * the result callback is delivered on the main thread. Every failure path
 * closes the camera and reports honestly instead of faking a photo.
 */
class FrontCameraCapture(private val context: Context) {

    fun capture(target: File, onResult: (Boolean, String) -> Unit) {
        val mainHandler = Handler(context.mainLooper)
        var finished = false
        fun finish(ok: Boolean, detail: String) {
            if (finished) return
            finished = true
            mainHandler.post { onResult(ok, detail) }
        }

        if (!IntruderSelfie.hasCameraPermission(context)) {
            finish(false, "camera permission not granted")
            return
        }
        val manager = context.getSystemService(CameraManager::class.java)
        if (manager == null) {
            finish(false, "camera service unavailable")
            return
        }
        val cameraId = runCatching {
            manager.cameraIdList.firstOrNull { id ->
                manager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_FRONT
            }
        }.getOrNull()
        if (cameraId == null) {
            finish(false, "no front camera")
            return
        }

        val characteristics = manager.getCameraCharacteristics(cameraId)
        val sizes = characteristics
            .get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            ?.getOutputSizes(ImageFormat.JPEG)
            ?.sortedBy { it.width.toLong() * it.height }
            ?: emptyList()
        // Smallest size that is still recognisable, capped for storage.
        val size = sizes.firstOrNull { it.width >= 640 } ?: sizes.lastOrNull()
        if (size == null) {
            finish(false, "front camera reports no JPEG sizes")
            return
        }
        val sensorOrientation =
            characteristics.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 270

        val thread = HandlerThread("intruder-camera").apply { start() }
        val handler = Handler(thread.looper)
        val reader = ImageReader.newInstance(size.width, size.height, ImageFormat.JPEG, 1)
        var device: CameraDevice? = null
        var session: CameraCaptureSession? = null

        fun cleanup() {
            runCatching { session?.close() }
            runCatching { device?.close() }
            runCatching { reader.close() }
            thread.quitSafely()
        }
        fun fail(detail: String) {
            cleanup()
            finish(false, detail)
        }

        // Hard timeout so a stuck camera never traps the unlock screen.
        handler.postDelayed({ fail("camera timed out") }, TIMEOUT_MS)

        reader.setOnImageAvailableListener({ r ->
            val image = runCatching { r.acquireLatestImage() }.getOrNull()
            if (image == null) {
                fail("camera returned no image")
                return@setOnImageAvailableListener
            }
            try {
                val buffer = image.planes[0].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                target.parentFile?.mkdirs()
                target.writeBytes(bytes)
                cleanup()
                finish(true, "saved")
            } catch (e: Exception) {
                fail("could not save photo (${e.message ?: "write error"})")
            } finally {
                image.close()
            }
        }, handler)

        try {
            @Suppress("MissingPermission") // checked above via hasCameraPermission
            manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    device = camera
                    try {
                        @Suppress("DEPRECATION") // createCaptureSession(List, ...) works on all API 26+
                        camera.createCaptureSession(
                            listOf(reader.surface),
                            object : CameraCaptureSession.StateCallback() {
                                override fun onConfigured(s: CameraCaptureSession) {
                                    session = s
                                    try {
                                        val request = camera.createCaptureRequest(
                                            CameraDevice.TEMPLATE_STILL_CAPTURE
                                        ).apply {
                                            addTarget(reader.surface)
                                            set(
                                                CaptureRequest.CONTROL_AF_MODE,
                                                CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
                                            )
                                            set(
                                                CaptureRequest.CONTROL_AE_MODE,
                                                CaptureRequest.CONTROL_AE_MODE_ON,
                                            )
                                            set(CaptureRequest.JPEG_ORIENTATION, sensorOrientation)
                                        }.build()
                                        s.capture(request, null, handler)
                                    } catch (e: Exception) {
                                        fail("capture request failed (${e.message ?: "error"})")
                                    }
                                }

                                override fun onConfigureFailed(s: CameraCaptureSession) =
                                    fail("camera session could not be configured")
                            },
                            handler,
                        )
                    } catch (e: Exception) {
                        fail("camera session failed (${e.message ?: "error"})")
                    }
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    fail("camera disconnected")
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    fail("camera error $error")
                }
            }, handler)
        } catch (e: Exception) {
            fail("could not open camera (${e.message ?: "error"})")
        }
    }

    companion object {
        private const val TIMEOUT_MS = 8_000L
    }
}

/** Pure formatting for intruder photo names and log lines (unit-tested). */
object IntruderLogFormat {
    fun photoFileName(nowMillis: Long): String =
        "intruder-" + SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US)
            .format(Date(nowMillis)) + ".jpg"

    /** One tab-separated line: epoch millis, timestamp, reason, result, photo. */
    fun logLine(nowMillis: Long, reason: String, result: String, photoName: String?): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US)
            .format(Date(nowMillis))
        fun clean(value: String) = value.replace('\t', ' ').replace('\n', ' ')
        return listOf(
            nowMillis.toString(), stamp, clean(reason), clean(result),
            photoName ?: "-",
        ).joinToString("\t") + "\n"
    }
}
