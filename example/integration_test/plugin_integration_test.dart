import 'package:flutter_test/flutter_test.dart';
import 'package:integration_test/integration_test.dart';
import 'package:my_flashlight_plugin/my_flashlight_plugin.dart';

void main() {
  IntegrationTestWidgetsFlutterBinding.ensureInitialized();

  testWidgets('toggle handles hardware or unsupported platform safely', (
    WidgetTester tester,
  ) async {
    try {
      final result = await MyFlashlightPlugin.toggle();
      expect(result, isA<bool>());
      await MyFlashlightPlugin.turnOff();
    } on FlashlightException catch (error) {
      expect(error.message, isNotEmpty);
    }
  });
}
