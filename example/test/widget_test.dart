import 'package:material_ui/material_ui.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:my_flashlight_plugin_example/main.dart';

void main() {
  testWidgets('Renders flashlight toggle button', (WidgetTester tester) async {
    await tester.pumpWidget(const MaterialApp(home: FlashlightExamplePage()));

    expect(find.text('Увімкнути ліхтарик'), findsOneWidget);
  });
}
