import 'package:flutter_test/flutter_test.dart';
import 'package:my_flashlight_plugin/my_flashlight_plugin.dart';
import 'package:my_flashlight_plugin/my_flashlight_plugin_method_channel.dart';
import 'package:my_flashlight_plugin/my_flashlight_plugin_platform_interface.dart';
import 'package:plugin_platform_interface/plugin_platform_interface.dart';

class _MockFlashlightPlatform
    with MockPlatformInterfaceMixin
    implements MyFlashlightPluginPlatform {
  bool _isOn = false;

  @override
  Future<bool> toggle() async {
    _isOn = !_isOn;
    return _isOn;
  }

  @override
  Future<void> turnOff() async {
    _isOn = false;
  }
}

void main() {
  final initialPlatform = MyFlashlightPluginPlatform.instance;

  tearDown(() {
    MyFlashlightPluginPlatform.instance = initialPlatform;
  });

  test('default instance is MethodChannelMyFlashlightPlugin', () {
    expect(initialPlatform, isInstanceOf<MethodChannelMyFlashlightPlugin>());
  });

  test('toggle switches flashlight state via platform interface', () async {
    MyFlashlightPluginPlatform.instance = _MockFlashlightPlatform();

    expect(await MyFlashlightPlugin.toggle(), isTrue);
    expect(await MyFlashlightPlugin.toggle(), isFalse);
  });
}
