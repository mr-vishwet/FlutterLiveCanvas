import 'package:flutter/material.dart';
import '../theme/canvas_theme.dart';
import 'preview_registry.dart';

/// Renders a single preview widget with device frame and variant context
class WidgetPreviewRenderer extends StatefulWidget {
  final String widgetId;
  final PreviewContext context;
  final VoidCallback? onError;

  const WidgetPreviewRenderer({
    Key? key,
    required this.widgetId,
    required this.context,
    this.onError,
  }) : super(key: key);

  @override
  State<WidgetPreviewRenderer> createState() => _WidgetPreviewRendererState();
}

class _WidgetPreviewRendererState extends State<WidgetPreviewRenderer> {
  late PreviewContext _context;
  String? _error;

  @override
  void initState() {
    super.initState();
    _context = widget.context;
  }

  @override
  void didUpdateWidget(WidgetPreviewRenderer oldWidget) {
    super.didUpdateWidget(oldWidget);
    _context = widget.context;
  }

  @override
  Widget build(BuildContext context) {
    // Check if widget is registered
    if (!PreviewRegistry.exists(widget.widgetId)) {
      return _buildError(
        'Widget not found',
        'Preview widget "${widget.widgetId}" is not registered.\n\n'
        'Make sure the widget is annotated with @preview and code generation has run.',
      );
    }

    try {
      final builder = PreviewRegistry.get(widget.widgetId);
      if (builder == null) {
        return _buildError(
          'Widget not available',
          'The widget builder for "${widget.widgetId}" could not be loaded.',
        );
      }

      // Get device specifications
      final device = DeviceFrame.getPreset(_context.deviceName);
      if (device == null) {
        return _buildError(
          'Invalid device',
          'Device "${_context.deviceName}" is not supported.',
        );
      }

      // Build the widget with context
      final previewWidget = builder(_context);

      // Render with device frame
      return _buildDeviceFrame(device, previewWidget);
    } catch (e, stackTrace) {
      print('Preview render error: $e\n$stackTrace');
      widget.onError?.call();
      return _buildError(
        'Render error',
        'Failed to render widget: ${e.toString()}',
      );
    }
  }

  /// Build device frame with widget inside
  Widget _buildDeviceFrame(DeviceFrame device, Widget child) {
    // Scale to fit screen
    final screenSize = MediaQuery.of(context).size;
    final maxWidth = screenSize.width - (CanvasTokens.space16 * 2);
    final scale = maxWidth / device.width;

    return Center(
      child: Transform.scale(
        scale: scale,
        alignment: Alignment.topCenter,
        child: SizedBox(
          width: device.width,
          height: device.height,
          child: Stack(
            children: [
              // Device frame border
              Container(
                decoration: BoxDecoration(
                  border: Border.all(
                    color: CanvasColors.borderPrimary,
                    width: 1,
                  ),
                  borderRadius: BorderRadius.circular(20),
                  boxShadow: [
                    BoxShadow(
                      color: Colors.black.withOpacity(0.2),
                      blurRadius: 16,
                    ),
                  ],
                ),
              ),
              
              // Status bar
              if (device.notchHeight > 0)
                Positioned(
                  top: 0,
                  left: 0,
                  right: 0,
                  height: device.notchHeight,
                  child: Container(
                    decoration: BoxDecoration(
                      color: Colors.black87,
                      borderRadius: const BorderRadius.vertical(
                        bottom: Radius.circular(12),
                      ),
                    ),
                    padding: const EdgeInsets.symmetric(horizontal: 12),
                    child: Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text(
                          '9:41',
                          style: CanvasTypography.labelSmall.copyWith(
                            color: Colors.white,
                          ),
                        ),
                        Expanded(child: Container()),
                        Icon(
                          Icons.signal_cellular_4_bar,
                          size: 12,
                          color: Colors.white,
                        ),
                        const SizedBox(width: 2),
                        Icon(
                          Icons.wifi,
                          size: 12,
                          color: Colors.white,
                        ),
                        const SizedBox(width: 2),
                        Icon(
                          Icons.battery_full,
                          size: 12,
                          color: Colors.white,
                        ),
                      ],
                    ),
                  ),
                ),
              
              // Widget content
              Padding(
                padding: EdgeInsets.only(
                  top: device.notchHeight,
                ),
                child: _buildPreviewContent(device, child),
              ),
            ],
          ),
        ),
      ),
    );
  }

  /// Build the actual preview content with theme and locale applied
  Widget _buildPreviewContent(DeviceFrame device, Widget child) {
    return MediaQuery(
      data: MediaQuery.of(context).copyWith(
        size: Size(
          device.width,
          device.height - device.notchHeight,
        ),
        devicePixelRatio: device.pixelRatio,
        textScaleFactor: _context.textScale,
      ),
      child: MaterialApp(
        theme: _getTheme(_context.themeName),
        darkTheme: ThemeData.dark(),
        locale: _parseLocale(_context.locale),
        home: child,
        debugShowCheckedModeBanner: false,
        showSemanticsDebugger: false,
      ),
    );
  }

  /// Get theme based on theme name
  ThemeData _getTheme(String? themeName) {
    switch (themeName?.toLowerCase()) {
      case 'dark':
        return ThemeData.dark();
      case 'light':
      default:
        return ThemeData.light();
    }
  }

  /// Parse locale string to Locale object
  Locale? _parseLocale(String? localeString) {
    if (localeString == null || localeString.isEmpty) return null;
    final parts = localeString.split('_');
    return parts.length == 2
        ? Locale(parts[0], parts[1])
        : Locale(parts[0]);
  }

  /// Build error UI
  Widget _buildError(String title, String message) {
    return Center(
      child: Container(
        margin: const EdgeInsets.all(CanvasTokens.space16),
        padding: const EdgeInsets.all(CanvasTokens.space16),
        decoration: BoxDecoration(
          border: Border.all(color: CanvasColors.error, width: 2),
          borderRadius: BorderRadius.circular(CanvasTokens.radius8),
          color: CanvasColors.error.withOpacity(0.05),
        ),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(Icons.error, color: CanvasColors.error, size: 48),
            const SizedBox(height: CanvasTokens.space12),
            Text(
              title,
              style: CanvasTypography.headingSmall.copyWith(
                color: CanvasColors.error,
              ),
            ),
            const SizedBox(height: CanvasTokens.space8),
            Text(
              message,
              style: CanvasTypography.bodySmall,
              textAlign: TextAlign.center,
            ),
          ],
        ),
      ),
    );
  }
}

/// Full-screen preview of a single widget with controls
class FullWidgetPreview extends StatefulWidget {
  final String widgetId;

  const FullWidgetPreview({
    Key? key,
    required this.widgetId,
  }) : super(key: key);

  @override
  State<FullWidgetPreview> createState() => _FullWidgetPreviewState();
}

class _FullWidgetPreviewState extends State<FullWidgetPreview> {
  late PreviewContext _context = PreviewContext();

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: Text(widget.widgetId),
        actions: [
          // Device selector
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: CanvasTokens.space8),
            child: DropdownButton<String>(
              value: _context.deviceName,
              items: DeviceFrame.presets.keys
                  .map((d) => DropdownMenuItem(value: d, child: Text(d)))
                  .toList(),
              onChanged: (value) {
                setState(() {
                  _context = _context.copyWith(deviceName: value);
                });
              },
              underline: Container(),
            ),
          ),
          
          // Theme selector
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: CanvasTokens.space8),
            child: DropdownButton<String>(
              value: _context.themeName,
              items: const [
                DropdownMenuItem(value: 'Light', child: Text('Light')),
                DropdownMenuItem(value: 'Dark', child: Text('Dark')),
              ],
              onChanged: (value) {
                setState(() {
                  _context = _context.copyWith(themeName: value);
                });
              },
              underline: Container(),
            ),
          ),
          
          // Text scale slider
          SizedBox(
            width: 120,
            child: Slider(
              value: _context.textScale,
              min: 0.8,
              max: 1.5,
              onChanged: (value) {
                setState(() {
                  _context = _context.copyWith(textScale: value);
                });
              },
            ),
          ),
          const SizedBox(width: CanvasTokens.space8),
        ],
      ),
      body: SingleChildScrollView(
        child: WidgetPreviewRenderer(
          widgetId: widget.widgetId,
          context: _context,
          onError: () {
            ScaffoldMessenger.of(context).showSnackBar(
              const SnackBar(
                content: Text('Error rendering widget'),
                backgroundColor: Color(0xFFEF4444),
              ),
            );
          },
        ),
      ),
    );
  }
}
