import 'package:my_flashlight_plugin/my_flashlight_plugin_platform_interface.dart';

export 'flashlight_exception.dart';

abstract final class MyFlashlightPlugin {
  static Future<bool> toggle() => MyFlashlightPluginPlatform.instance.toggle();

  static Future<void> turnOff() =>
      MyFlashlightPluginPlatform.instance.turnOff();
}
