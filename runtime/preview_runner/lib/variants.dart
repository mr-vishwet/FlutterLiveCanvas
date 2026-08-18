import 'package:flutter/material.dart';

class PreviewVariant {
  final String devicePreset;
  final String orientation;
  final ThemeMode themeMode;
  final Locale locale;
  final double textScale;
  final String statePreset;

  PreviewVariant({
    this.devicePreset = 'pixel_8',
    this.orientation = 'portrait',
    this.themeMode = ThemeMode.light,
    Locale? locale,
    this.textScale = 1.0,
    this.statePreset = 'default',
  }) : locale = locale ?? const Locale('en');

  MediaQueryData get mediaQueryData {
    final device = DevicePresets.get(devicePreset);
    final width = orientation == 'portrait'
        ? device.width.toDouble()
        : device.height.toDouble();
    final height = orientation == 'portrait'
        ? device.height.toDouble()
        : device.width.toDouble();

    return MediaQueryData(
      size: Size(width, height),
      devicePixelRatio: device.dpr,
      textScaleFactor: textScale,
      platformBrightness:
          themeMode == ThemeMode.dark ? Brightness.dark : Brightness.light,
      padding: EdgeInsets.zero,
      viewPadding: EdgeInsets.zero,
      viewInsets: EdgeInsets.zero,
    );
  }

  PreviewVariant copyWith({
    String? devicePreset,
    String? orientation,
    ThemeMode? themeMode,
    Locale? locale,
    double? textScale,
    String? statePreset,
  }) {
    return PreviewVariant(
      devicePreset: devicePreset ?? this.devicePreset,
      orientation: orientation ?? this.orientation,
      themeMode: themeMode ?? this.themeMode,
      locale: locale ?? this.locale,
      textScale: textScale ?? this.textScale,
      statePreset: statePreset ?? this.statePreset,
    );
  }

  factory PreviewVariant.fromMap(Map<String, dynamic> map) {
    final rawDevice = map['device'] as String? ?? 'pixel_8';
    final deviceKey = DevicePresets.normalizeKey(rawDevice);
    return PreviewVariant(
      devicePreset: deviceKey,
      orientation: map['orientation'] as String? ?? 'portrait',
      themeMode: map['themeMode'] == 'dark' ? ThemeMode.dark : ThemeMode.light,
      locale: map['locale'] != null ? Locale(map['locale'] as String) : null,
      textScale: (map['textScale'] as num?)?.toDouble() ?? 1.0,
      statePreset: map['state'] as String? ?? 'default',
    );
  }
}

class DevicePreset {
  final String name;
  final int width;
  final int height;
  final double dpr;

  const DevicePreset({
    required this.name,
    required this.width,
    required this.height,
    required this.dpr,
  });
}

class DevicePresets {
  static const Map<String, DevicePreset> _presets = {
    'pixel_compact': DevicePreset(name: 'Pixel Compact', width: 360, height: 800, dpr: 3.0),
    'pixel_8': DevicePreset(name: 'Pixel 8', width: 412, height: 915, dpr: 2.625),
    'samsung_s': DevicePreset(name: 'Samsung S', width: 360, height: 780, dpr: 3.0),
    'oneplus_large': DevicePreset(name: 'OnePlus Large', width: 412, height: 919, dpr: 2.75),
    'android_tablet': DevicePreset(name: 'Android Tablet', width: 800, height: 1280, dpr: 2.0),
    'foldable_inner': DevicePreset(name: 'Foldable Inner', width: 673, height: 841, dpr: 2.5),
    'iphone_compact': DevicePreset(name: 'iPhone Compact', width: 375, height: 812, dpr: 3.0),
    'iphone_large': DevicePreset(name: 'iPhone Large', width: 430, height: 932, dpr: 3.0),
    'desktop_web': DevicePreset(name: 'Desktop Web', width: 1440, height: 900, dpr: 1.0),
  };

  static const Map<String, String> _displayToKey = {
    'Pixel Compact': 'pixel_compact',
    'Pixel 8': 'pixel_8',
    'Samsung S': 'samsung_s',
    'OnePlus Large': 'oneplus_large',
    'Android Tablet': 'android_tablet',
    'Foldable Inner': 'foldable_inner',
    'iPhone Compact': 'iphone_compact',
    'iPhone Large': 'iphone_large',
    'Desktop Web': 'desktop_web',
  };

  static String normalizeKey(String raw) {
    return _displayToKey[raw] ?? raw;
  }

  static DevicePreset get(String name) {
    return _presets[name] ?? _presets['pixel_8']!;
  }

  static List<String> get names => _presets.keys.toList();
}
