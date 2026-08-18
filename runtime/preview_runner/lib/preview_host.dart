import 'package:flutter/material.dart';
import 'package:web_socket_channel/web_socket_channel.dart';
import 'bridge.dart';
import 'variants.dart';
import 'matrix_host.dart';
import 'accessibility_overlay.dart';

class FlutterCanvasHost extends StatefulWidget {
  final PreviewBridge bridge;

  const FlutterCanvasHost({super.key, required this.bridge});

  @override
  State<FlutterCanvasHost> createState() => _FlutterCanvasHostState();
}

class _FlutterCanvasHostState extends State<FlutterCanvasHost> {
  PreviewVariant _variant = PreviewVariant();
  AccessibilityConfig _a11yConfig = const AccessibilityConfig();
  String _status = 'initializing';
  bool _connected = false;
  String? _selectedWidgetId;

  bool _matrixMode = false;
  List<MatrixTileConfig> _matrixTiles = [];
  int _matrixColumns = 2;

  String _statePreset = 'default';

  @override
  void initState() {
    super.initState();
    widget.bridge.addListener(_handleMessage);
    _connect();
  }

  Future<void> _connect() async {
    setState(() => _status = 'connecting');
    final port = const String.fromEnvironment('FC_PORT', defaultValue: '8765');
    final uri = Uri.parse('ws://127.0.0.1:$port');
    try {
      final channel = WebSocketChannel.connect(uri);
      widget.bridge.setChannel(channel);
      await channel.ready;
      setState(() {
        _connected = true;
        _status = 'ready';
      });
    } catch (e) {
      setState(() {
        _connected = false;
        _status = 'no_connection';
      });
    }
  }

  void _handleMessage(PreviewMessage message) {
    switch (message.type) {
      case 'selectWidget':
        setState(() {
          _selectedWidgetId = message.widgetId;
          _matrixMode = false;
          if (message.variant != null) {
            _variant = PreviewVariant.fromMap(message.variant!);
          }
        });
        widget.bridge.send(PreviewResponse(
          type: 'renderResult',
          requestId: message.requestId,
          status: 'ok',
        ));
        break;

      case 'applyVariant':
        if (message.variant != null) {
          setState(() {
            _variant = PreviewVariant.fromMap(message.variant!);
          });
          widget.bridge.send(PreviewResponse(
            type: 'renderResult',
            requestId: message.requestId,
            status: 'ok',
          ));
        }
        break;

      case 'applyState':
        if (message.status != null) {
          setState(() {
            _statePreset = message.status!;
          });
          widget.bridge.send(PreviewResponse(
            type: 'stateApplied',
            requestId: message.requestId,
            status: 'ok',
          ));
        }
        break;

      case 'matrixUpdate':
        _handleMatrixUpdate(message);
        break;

      case 'a11yUpdate':
        _handleA11yUpdate(message);
        break;

      case 'hotReload':
        _handleHotReload(message);
        break;

      case 'hotRestart':
        _handleHotRestart(message);
        break;

      case 'ping':
        widget.bridge.send(PreviewResponse(type: 'pong'));
        break;
    }
  }

  void _handleMatrixUpdate(PreviewMessage message) {
    final config = message.matrixConfig;
    if (config == null) return;

    final enabled = config['enabled'] as bool? ?? false;
    if (!enabled) {
      setState(() {
        _matrixMode = false;
        _matrixTiles = [];
      });
      widget.bridge.send(PreviewResponse(
        type: 'matrixUpdate',
        requestId: message.requestId,
        status: 'ok',
      ));
      return;
    }

    final columns = config['columns'] as int? ?? 2;
    final tilesRaw = config['tiles'] as List<dynamic>? ?? [];
    final tiles = tilesRaw.map((t) {
      final tile = t as Map<String, dynamic>;
      final deviceKey = _normalizeDeviceKey(tile['device'] as String? ?? 'pixel_8');
      final preset = DevicePresets.get(deviceKey);
      return MatrixTileConfig(
        devicePreset: deviceKey,
        themeMode: tile['themeMode'] as String? ?? 'light',
        locale: tile['locale'] as String? ?? 'en',
        textScale: (tile['textScale'] as num?)?.toDouble() ?? 1.0,
        statePreset: tile['state'] as String? ?? 'default',
        label: tile['label'] as String? ?? '',
        viewportSize: Size(
          preset.width.toDouble(),
          preset.height.toDouble(),
        ),
        devicePixelRatio: preset.dpr,
      );
    }).toList();

    setState(() {
      _matrixMode = true;
      _matrixTiles = tiles;
      _matrixColumns = columns;
    });

    widget.bridge.send(PreviewResponse(
      type: 'matrixUpdate',
      requestId: message.requestId,
      status: 'ok',
    ));
  }

  void _handleA11yUpdate(PreviewMessage message) {
    final config = message.accessibilityConfig;
    if (config == null) return;

    setState(() {
      _a11yConfig = AccessibilityConfig(
        textScale: (config['textScale'] as num?)?.toDouble() ?? 1.0,
        highContrast: config['highContrast'] as bool? ?? false,
        forceRtl: config['forceRtl'] as bool? ?? false,
        showTapTargets: config['showTapTargets'] as bool? ?? false,
        showOverflow: config['showOverflow'] as bool? ?? false,
        showSemantics: config['showSemantics'] as bool? ?? false,
      );
    });

    widget.bridge.send(PreviewResponse(
      type: 'a11yUpdate',
      requestId: message.requestId,
      status: 'ok',
    ));
  }

  void _handleHotReload(PreviewMessage message) {
    widget.bridge.send(PreviewResponse(
      type: 'hotReload',
      requestId: message.requestId,
      status: 'ok',
    ));
  }

  void _handleHotRestart(PreviewMessage message) {
    widget.bridge.send(PreviewResponse(
      type: 'hotRestart',
      requestId: message.requestId,
      status: 'ok',
    ));
  }

  String _normalizeDeviceKey(String key) {
    final map = {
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
    return map[key] ?? key;
  }

  @override
  void dispose() {
    widget.bridge.removeListener(_handleMessage);
    widget.bridge.disconnect();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    if (_matrixMode && _matrixTiles.isNotEmpty) {
      return MatrixPreviewHost(
        tiles: _matrixTiles,
        columns: _matrixColumns,
      );
    }

    Widget content = _buildContent();
    content = _applyStatePreset(content);

    return _VariantShell(
      variant: _variant,
      child: AccessibilityOverlay(
        child: content,
        config: _a11yConfig,
      ),
    );
  }

  Widget _buildContent() {
    if (!_connected) {
      return const Center(
        child: Column(
          mainAxisAlignment: MainAxisAlignment.center,
          children: [
            CircularProgressIndicator(),
            SizedBox(height: 16),
            Text('Connecting to Flutter Canvas...'),
          ],
        ),
      );
    }

    if (_selectedWidgetId == null) {
      return const Center(
        child: Text('Select a widget to preview'),
      );
    }

    return Center(
      child: Text(
        'Preview: $_selectedWidgetId\nStatus: $_status\nState: $_statePreset',
        textAlign: TextAlign.center,
      ),
    );
  }

  Widget _applyStatePreset(Widget child) {
    switch (_statePreset) {
      case 'loading':
        return const Center(
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              CircularProgressIndicator(),
              SizedBox(height: 16),
              Text('Loading...'),
            ],
          ),
        );
      case 'empty':
        return const Center(
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            children: [
              Icon(Icons.inbox_outlined, size: 48, color: Colors.grey),
              SizedBox(height: 8),
              Text('No data available'),
            ],
          ),
        );
      case 'error':
        return Stack(
          children: [
            child,
            Positioned(
              top: 0,
              left: 0,
              right: 0,
              child: Container(
                color: Colors.red.shade800,
                padding: const EdgeInsets.all(8),
                child: const Row(
                  children: [
                    Icon(Icons.error_outline, color: Colors.white, size: 16),
                    SizedBox(width: 8),
                    Text('Error state', style: TextStyle(color: Colors.white)),
                  ],
                ),
              ),
            ),
          ],
        );
      default:
        return child;
    }
  }
}

class _VariantShell extends StatelessWidget {
  final PreviewVariant variant;
  final Widget child;

  const _VariantShell({
    required this.variant,
    required this.child,
  });

  @override
  Widget build(BuildContext context) {
    Widget current = child;

    current = Directionality(
      textDirection: variant.locale.languageCode == 'ar'
          ? TextDirection.rtl
          : TextDirection.ltr,
      child: current,
    );

    current = MediaQuery(
      data: variant.mediaQueryData,
      child: current,
    );

    return MaterialApp(
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorSchemeSeed: Colors.blue,
        brightness: Brightness.light,
        useMaterial3: true,
      ),
      darkTheme: ThemeData(
        colorSchemeSeed: Colors.blue,
        brightness: Brightness.dark,
        useMaterial3: true,
      ),
      themeMode: variant.themeMode,
      locale: variant.locale,
      home: Scaffold(
        body: current,
      ),
    );
  }
}
