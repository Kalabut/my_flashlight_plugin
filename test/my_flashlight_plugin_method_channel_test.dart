import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:my_flashlight_plugin/flashlight_exception.dart';
import 'package:my_flashlight_plugin/my_flashlight_plugin_method_channel.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  final platform = MethodChannelMyFlashlightPlugin();
  const channel = MethodChannel('my_flashlight_plugin');

  tearDown(() {
    debugDefaultTargetPlatformOverride = null;
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, null);
  });

  test('toggle calls native channel on Android', () async {
    debugDefaultTargetPlatformOverride = TargetPlatform.android;
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(channel, (call) async {
          if (call.method == 'toggle') {
            return true;
          }
          return false;
        });

    expect(await platform.toggle(), isTrue);
  });

  test('toggle throws unsupportedPlatform on iOS without crashing', () async {
    debugDefaultTargetPlatformOverride = TargetPlatform.iOS;

    await expectLater(
      platform.toggle(),
      throwsA(
        isA<FlashlightException>().having(
          (e) => e.type,
          'type',
          FlashlightErrorType.unsupportedPlatform,
        ),
      ),
    );
  });
}
