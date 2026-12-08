import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:my_flashlight_plugin/flashlight_exception.dart';
import 'package:my_flashlight_plugin/my_flashlight_plugin_platform_interface.dart';

class MethodChannelMyFlashlightPlugin extends MyFlashlightPluginPlatform {
  @visibleForTesting
  final methodChannel = const MethodChannel('my_flashlight_plugin');

  @override
  Future<bool> toggle() async {
    if (kIsWeb || defaultTargetPlatform != TargetPlatform.android) {
      throw const FlashlightException(
        type: FlashlightErrorType.unsupportedPlatform,
        message:
            'Керування апаратним ліхтариком підтримується лише на Android.',
      );
    }

    try {
      final enabled = await methodChannel.invokeMethod<bool>('toggle');
      return enabled ?? false;
    } on MissingPluginException {
      throw const FlashlightException(
        type: FlashlightErrorType.unsupportedPlatform,
        message: 'Нативний модуль ліхтарика недоступний на цій платформі.',
      );
    } on PlatformException catch (error) {
      throw _mapPlatformException(error);
    }
  }

  @override
  Future<void> turnOff() async {
    if (kIsWeb || defaultTargetPlatform != TargetPlatform.android) {
      return;
    }
    try {
      await methodChannel.invokeMethod<bool>('turnOff');
    } on PlatformException {
      // Безпечне вимкнення без переривання життєвого циклу
    }
  }

  FlashlightException _mapPlatformException(PlatformException error) {
    final message =
        error.message ?? 'Не вдалося змінити стан апаратного ліхтарика.';
    switch (error.code) {
      case 'NO_FLASH':
        return FlashlightException(
          type: FlashlightErrorType.noFlashHardware,
          message: message,
        );
      case 'PERMISSION_MISSING':
      case 'SECURITY_ERROR':
        return FlashlightException(
          type: FlashlightErrorType.permissionMissing,
          message: message,
        );
      case 'UNSUPPORTED_SDK':
        return FlashlightException(
          type: FlashlightErrorType.unsupportedPlatform,
          message: message,
        );
      default:
        return FlashlightException(
          type: FlashlightErrorType.hardwareError,
          message: message,
        );
    }
  }
}
