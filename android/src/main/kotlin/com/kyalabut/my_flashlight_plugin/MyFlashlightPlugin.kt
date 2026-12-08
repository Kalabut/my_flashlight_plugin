package com.kyalabut.my_flashlight_plugin

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.MethodChannel.MethodCallHandler
import io.flutter.plugin.common.MethodChannel.Result

class MyFlashlightPlugin : FlutterPlugin, MethodCallHandler {
    private lateinit var channel: MethodChannel
    private lateinit var appContext: Context
    private var cameraManager: CameraManager? = null
    private var torchCameraId: String? = null
    private var isTorchOn = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId) {
                isTorchOn = enabled
            }
        }
    }

    private val lifecycleCallbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityStopped(activity: Activity) {
            if (!activity.isChangingConfigurations && isTorchOn) {
                turnOffSilently()
            }
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    override fun onAttachedToEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        appContext = binding.applicationContext
        channel = MethodChannel(binding.binaryMessenger, "my_flashlight_plugin")
        channel.setMethodCallHandler(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            torchCameraId = findFlashCameraId()
            cameraManager?.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
        }
        (appContext as? Application)?.registerActivityLifecycleCallbacks(lifecycleCallbacks)
    }

    override fun onMethodCall(call: MethodCall, result: Result) {
        when (call.method) {
            "toggle" -> handleToggle(result)
            "turnOff" -> {
                turnOffSilently()
                result.success(false)
            }
            else -> result.notImplemented()
        }
    }

    private fun handleToggle(result: Result) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            result.error("UNSUPPORTED_SDK", "Керування ліхтариком потребує Android 6.0+.", null)
            return
        }
        if (!appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) {
            result.error("NO_FLASH", "Пристрій не оснащений апаратним спалахом.", null)
            return
        }
        if (!hasCameraPermissionDeclared()) {
            result.error("PERMISSION_MISSING", "У AndroidManifest.xml відсутній дозвіл CAMERA.", null)
            return
        }

        val manager = cameraManager
        val cameraId = torchCameraId ?: findFlashCameraId().also { torchCameraId = it }
        if (manager == null || cameraId == null) {
            result.error("NO_FLASH", "Не знайдено камеру з підтримкою спалаху.", null)
            return
        }

        try {
            val nextState = !isTorchOn
            manager.setTorchMode(cameraId, nextState)
            isTorchOn = nextState
            result.success(isTorchOn)
        } catch (e: CameraAccessException) {
            result.error("CAMERA_ACCESS_ERROR", "Камера зайнята іншим процесом: ${e.message}", null)
        } catch (e: SecurityException) {
            result.error("SECURITY_ERROR", "Недостатньо системних прав для ліхтарика: ${e.message}", null)
        } catch (e: IllegalArgumentException) {
            result.error("HARDWARE_ERROR", "Помилка апаратного модуля спалаху: ${e.message}", null)
        }
    }

    private fun findFlashCameraId(): String? {
        val manager = cameraManager ?: return null
        return try {
            var fallbackId: String? = null
            for (id in manager.cameraIdList) {
                val chars = manager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                if (!hasFlash) continue
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (facing == CameraCharacteristics.LENS_FACING_BACK) return id
                fallbackId = fallbackId ?: id
            }
            fallbackId
        } catch (_: Exception) {
            null
        }
    }

    private fun hasCameraPermissionDeclared(): Boolean {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.packageManager.getPackageInfo(
                    appContext.packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                appContext.packageManager.getPackageInfo(
                    appContext.packageName,
                    PackageManager.GET_PERMISSIONS,
                )
            }
            info.requestedPermissions?.contains(Manifest.permission.CAMERA) == true
        } catch (_: Exception) {
            false
        }
    }

    private fun turnOffSilently() {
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

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        turnOffSilently()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            cameraManager?.unregisterTorchCallback(torchCallback)
        }
        (appContext as? Application)?.unregisterActivityLifecycleCallbacks(lifecycleCallbacks)
        channel.setMethodCallHandler(null)
    }
}
