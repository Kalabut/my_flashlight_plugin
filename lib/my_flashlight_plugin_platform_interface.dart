import 'package:my_flashlight_plugin/my_flashlight_plugin_method_channel.dart';
import 'package:plugin_platform_interface/plugin_platform_interface.dart';

abstract class MyFlashlightPluginPlatform extends PlatformInterface {
  MyFlashlightPluginPlatform() : super(token: _token);

  static final Object _token = Object();
  static MyFlashlightPluginPlatform _instance =
      MethodChannelMyFlashlightPlugin();

  static MyFlashlightPluginPlatform get instance => _instance;

  static set instance(MyFlashlightPluginPlatform instance) {
    PlatformInterface.verifyToken(instance, _token);
    _instance = instance;
  }

  Future<bool> toggle() {
    throw UnimplementedError('toggle() has not been implemented.');
  }

  Future<void> turnOff() {
    throw UnimplementedError('turnOff() has not been implemented.');
  }
}
