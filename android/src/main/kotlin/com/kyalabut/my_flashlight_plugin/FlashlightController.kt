package com.kyalabut.my_flashlight_plugin

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper

internal sealed class TorchResult {
    data class Success(val enabled: Boolean) : TorchResult()
    data class Failure(val code: String, val message: String) : TorchResult()
}

internal class FlashlightController(private val appContext: Context) {
    private var cameraManager: CameraManager? = null
    private var torchCameraId: String? = null
    private var torchCallback: CameraManager.TorchCallback? = null
    var isTorchOn: Boolean = false
        private set

    fun attach() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            torchCameraId = findFlashCameraId()
            val callback = object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    if (cameraId == torchCameraId) isTorchOn = enabled
                }
            }
            torchCallback = callback
            cameraManager?.registerTorchCallback(callback, Handler(Looper.getMainLooper()))
        }
    }

    fun detach() {
        turnOffSilently()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            torchCallback?.let { cameraManager?.unregisterTorchCallback(it) }
            torchCallback = null
        }
    }

    fun toggle(): TorchResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return TorchResult.Failure("UNSUPPORTED_SDK", "Керування ліхтариком потребує Android 6.0+.")
        }
        if (!appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            return TorchResult.Failure("NO_FLASH", "Пристрій не оснащений апаратним спалахом.")
        }
        if (!hasCameraPermissionDeclared()) {
            return TorchResult.Failure("PERMISSION_MISSING", "У AndroidManifest.xml відсутній дозвіл CAMERA.")
        }
        val manager = cameraManager
        val cameraId = torchCameraId ?: findFlashCameraId().also { torchCameraId = it }
        if (manager == null || cameraId == null) {
            return TorchResult.Failure("NO_FLASH", "Не знайдено камеру з підтримкою спалаху.")
        }
        return try {
            val nextState = !isTorchOn
            manager.setTorchMode(cameraId, nextState)
            isTorchOn = nextState
            TorchResult.Success(isTorchOn)
        } catch (e: CameraAccessException) {
            TorchResult.Failure("CAMERA_ACCESS_ERROR", "Камера зайнята іншим процесом: ${e.message}")
        } catch (e: SecurityException) {
            TorchResult.Failure("SECURITY_ERROR", "Недостатньо системних прав для ліхтарика: ${e.message}")
        } catch (e: IllegalArgumentException) {
            TorchResult.Failure("HARDWARE_ERROR", "Помилка апаратного модуля спалаху: ${e.message}")
        }
    }

    fun turnOffSilently() {
        val manager = cameraManager ?: return
        val cameraId = torchCameraId ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && isTorchOn) {
            try {
                manager.setTorchMode(cameraId, false)
                isTorchOn = false
            } catch (_: Exception) {
                // Ігноруємо при згортанні або звільненні ресурсів
            }
        }
    }

    private fun findFlashCameraId(): String? {
        val manager = cameraManager ?: return null
        return try {
            var fallbackId: String? = null
            for (id in manager.cameraIdList) {
                val chars = manager.getCameraCharacteristics(id)
                if (chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) != true) continue
                if (chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK) {
                    return id
                }
                fallbackId = fallbackId ?: id
            }
            fallbackId
        } catch (_: Exception) {
            null
        }
    }

    private fun hasCameraPermissionDeclared(): Boolean = try {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.packageManager.getPackageInfo(
                appContext.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            appContext.packageManager.getPackageInfo(appContext.packageName, PackageManager.GET_PERMISSIONS)
        }
        info.requestedPermissions?.contains(Manifest.permission.CAMERA) == true
    } catch (_: Exception) {
        false
    }
}
