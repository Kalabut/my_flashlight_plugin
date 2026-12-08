enum FlashlightErrorType {
  unsupportedPlatform,
  noFlashHardware,
  permissionMissing,
  hardwareError,
}

class FlashlightException implements Exception {
  const FlashlightException({required this.type, required this.message});

  final FlashlightErrorType type;
  final String message;

  bool get isUnsupportedPlatform =>
      type == FlashlightErrorType.unsupportedPlatform;

  @override
  String toString() => 'FlashlightException($type): $message';
}
