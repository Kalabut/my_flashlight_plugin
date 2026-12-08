import 'package:material_ui/material_ui.dart';
import 'package:my_flashlight_plugin/my_flashlight_plugin.dart';

void main() {
  runApp(const MaterialApp(home: FlashlightExamplePage()));
}

class FlashlightExamplePage extends StatefulWidget {
  const FlashlightExamplePage({super.key});

  @override
  State<FlashlightExamplePage> createState() => _FlashlightExamplePageState();
}

class _FlashlightExamplePageState extends State<FlashlightExamplePage> {
  bool _isOn = false;

  Future<void> _toggleFlashlight() async {
    try {
      final enabled = await MyFlashlightPlugin.toggle();
      if (!mounted) return;
      setState(() => _isOn = enabled);
    } on FlashlightException catch (error) {
      if (!mounted) return;
      await showDialog<void>(
        context: context,
        builder: (context) => AlertDialog(
          title: const Text('Ліхтарик недоступний'),
          content: Text(error.message),
          actions: [
            TextButton(
              onPressed: () => Navigator.of(context).pop(),
              child: const Text('OK'),
            ),
          ],
        ),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Flashlight Plugin Example')),
      body: Center(
        child: ElevatedButton.icon(
          onPressed: _toggleFlashlight,
          icon: Icon(_isOn ? Icons.flashlight_on : Icons.flashlight_off),
          label: Text(_isOn ? 'Вимкнути ліхтарик' : 'Увімкнути ліхтарик'),
        ),
      ),
    );
  }
}
