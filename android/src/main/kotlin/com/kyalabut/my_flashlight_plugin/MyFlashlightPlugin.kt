package com.kyalabut.my_flashlight_plugin

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.MethodChannel.MethodCallHandler
import io.flutter.plugin.common.MethodChannel.Result

class MyFlashlightPlugin : FlutterPlugin, MethodCallHandler {
    private lateinit var channel: MethodChannel
    private lateinit var appContext: Context
    private lateinit var controller: FlashlightController

    private val lifecycleCallbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityStopped(activity: Activity) {
            if (!activity.isChangingConfigurations && controller.isTorchOn) {
                controller.turnOffSilently()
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
        controller = FlashlightController(appContext).apply { attach() }
        channel = MethodChannel(binding.binaryMessenger, "my_flashlight_plugin")
        channel.setMethodCallHandler(this)
        (appContext as? Application)?.registerActivityLifecycleCallbacks(lifecycleCallbacks)
    }

    override fun onMethodCall(call: MethodCall, result: Result) {
        when (call.method) {
            "toggle" -> when (val res = controller.toggle()) {
                is TorchResult.Success -> result.success(res.enabled)
                is TorchResult.Failure -> result.error(res.code, res.message, null)
            }
            "turnOff" -> {
                controller.turnOffSilently()
                result.success(false)
            }
            else -> result.notImplemented()
        }
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        controller.detach()
        (appContext as? Application)?.unregisterActivityLifecycleCallbacks(lifecycleCallbacks)
        channel.setMethodCallHandler(null)
    }
}
