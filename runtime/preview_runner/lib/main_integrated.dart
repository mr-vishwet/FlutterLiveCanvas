import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'bridge.dart';
import 'preview_host.dart';
import 'theme/canvas_theme.dart';
import 'preview/preview_registry.dart';
import 'preview/widget_renderer.dart';
import 'screens/preview_screens.dart';
import 'screens/inspector_and_diagnostics.dart';
import 'generated/preview_registry.g.dart';

void main() {
  // Initialize auto-generated preview registry
  // This scans all public Widget classes in lib/ and registers them
  initializePreviewRegistry();

  // Also register example widgets for demo purposes
  ExamplePreviewWidgets.registerExamples();

  runApp(
    MultiProvider(
      providers: [
        ChangeNotifierProvider(create: (_) => AppState()),
      ],
      child: const CanvasApp(),
    ),
  );
}

/// Application state that tracks preview mode and current widget
class AppState extends ChangeNotifier {
  /// Modes: 'shell' = demo UI, 'preview' = real widget
  String _mode = 'shell';
  String? _selectedWidgetId;
  PreviewContext _previewContext = PreviewContext();

  String get mode => _mode;
  String? get selectedWidgetId => _selectedWidgetId;
  PreviewContext get previewContext => _previewContext;

  void switchMode(String mode) {
    _mode = mode;
    notifyListeners();
  }

  void selectWidget(String widgetId, {PreviewContext? context}) {
    _selectedWidgetId = widgetId;
    if (context != null) {
      _previewContext = context;
    }
    _mode = 'preview';
    notifyListeners();
  }

  void updatePreviewContext(PreviewContext context) {
    _previewContext = context;
    notifyListeners();
  }

  void backToShell() {
    _mode = 'shell';
    _selectedWidgetId = null;
    notifyListeners();
  }
}

/// Main Canvas Application
class CanvasApp extends StatelessWidget {
  const CanvasApp({Key? key}) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      title: 'Flutter Canvas',
      debugShowCheckedModeBanner: false,
      theme: CanvasTheme.lightTheme,
      home: const CanvasHome(),
    );
  }
}

/// Home screen with dual-mode operation:
/// - SHELL MODE: Demo UI showing all design system components
/// - PREVIEW MODE: Renders actual user widget with device frame
class CanvasHome extends StatefulWidget {
  const CanvasHome({Key? key}) : super(key: key);

  @override
  State<CanvasHome> createState() => _CanvasHomeState();
}

class _CanvasHomeState extends State<CanvasHome> {
  int _selectedScreenIndex = 0;

  final List<(String, Widget)> _demoScreens = [
    ('Empty', const EmptyStateScreen()),
    ('Discovery', const DiscoveryScreen()),
    ('Main Preview', const MainPreviewScreen()),
    ('Inspector', const InspectorPanel()),
    ('Diagnostics', const DiagnosticsPanel()),
  ];

  @override
  Widget build(BuildContext context) {
    return Consumer<AppState>(
      builder: (context, appState, _) {
        // PREVIEW MODE: Show real widget rendering
        if (appState.mode == 'preview' && appState.selectedWidgetId != null) {
          return Scaffold(
            appBar: AppBar(
              title: Text(appState.selectedWidgetId!),
              leading: IconButton(
                icon: const Icon(Icons.arrow_back),
                onPressed: () => appState.backToShell(),
              ),
              actions: [
                // Device selector
                Padding(
                  padding: const EdgeInsets.symmetric(
                      horizontal: CanvasTokens.space8),
                  child: DropdownButton<String>(
                    value: appState.previewContext.deviceName,
                    items: DeviceFrame.presets.keys
                        .map((d) =>
                            DropdownMenuItem(value: d, child: Text(d)))
                        .toList(),
                    onChanged: (value) {
                      appState.updatePreviewContext(
                        appState.previewContext.copyWith(deviceName: value),
                      );
                    },
                    underline: Container(),
                  ),
                ),
                // Theme selector
                Padding(
                  padding: const EdgeInsets.symmetric(
                      horizontal: CanvasTokens.space8),
                  child: DropdownButton<String>(
                    value: appState.previewContext.themeName,
                    items: const [
                      DropdownMenuItem(value: 'Light', child: Text('Light')),
                      DropdownMenuItem(value: 'Dark', child: Text('Dark')),
                    ],
                    onChanged: (value) {
                      appState.updatePreviewContext(
                        appState.previewContext.copyWith(themeName: value),
                      );
                    },
                    underline: Container(),
                  ),
                ),
              ],
            ),
            body: WidgetPreviewRenderer(
              widgetId: appState.selectedWidgetId!,
              context: appState.previewContext,
            ),
          );
        }

        // SHELL MODE: Show demo UI
        return Scaffold(
          backgroundColor: CanvasColors.bgPrimary,
          body: Row(
            children: [
              // Left sidebar: Navigation
              Container(
                width: 200,
                color: CanvasColors.bgSecondary,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    // Header
                    Container(
                      padding: const EdgeInsets.all(CanvasTokens.space16),
                      decoration: const BoxDecoration(
                        border: Border(
                          bottom: BorderSide(
                            color: CanvasColors.borderPrimary,
                            width: 1,
                          ),
                        ),
                      ),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            'Flutter Canvas',
                            style: CanvasTypography.headingSmall,
                          ),
                          const SizedBox(height: CanvasTokens.space4),
                          Text(
                            'Preview System',
                            style: CanvasTypography.bodySmall.copyWith(
                              color: CanvasColors.textSecondary,
                            ),
                          ),
                        ],
                      ),
                    ),
                    
                    // Demo Screens
                    Padding(
                      padding: const EdgeInsets.all(CanvasTokens.space12),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Text(
                            'DEMO SCREENS',
                            style: CanvasTypography.labelSmall.copyWith(
                              color: CanvasColors.textTertiary,
                            ),
                          ),
                          const SizedBox(height: CanvasTokens.space8),
                          ...List.generate(
                            _demoScreens.length,
                            (index) {
                              final (label, _) = _demoScreens[index];
                              return Container(
                                decoration: BoxDecoration(
                                  color: _selectedScreenIndex == index
                                      ? CanvasColors.bgCard
                                      : Colors.transparent,
                                  border: _selectedScreenIndex == index
                                      ? const Border(
                                          left: BorderSide(
                                            color: CanvasColors.focus,
                                            width: 3,
                                          ),
                                        )
                                      : null,
                                  borderRadius: BorderRadius.circular(
                                      CanvasTokens.radius6),
                                ),
                                child: ListTile(
                                  dense: true,
                                  contentPadding: const EdgeInsets.symmetric(
                                    horizontal: CanvasTokens.space8,
                                  ),
                                  title: Text(
                                    label,
                                    style: CanvasTypography.bodySmall.copyWith(
                                      color: _selectedScreenIndex == index
                                          ? CanvasColors.focus
                                          : CanvasColors.textPrimary,
                                      fontWeight: _selectedScreenIndex == index
                                          ? FontWeight.w600
                                          : FontWeight.w400,
                                    ),
                                  ),
                                  onTap: () => setState(
                                      () => _selectedScreenIndex = index),
                                ),
                              );
                            },
                          ),
                        ],
                      ),
                    ),
                    
                    // Example Preview Widgets
                    const Divider(color: CanvasColors.borderPrimary),
                    Padding(
                      padding: const EdgeInsets.all(CanvasTokens.space12),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Text(
                            'EXAMPLE WIDGETS',
                            style: CanvasTypography.labelSmall.copyWith(
                              color: CanvasColors.textTertiary,
                            ),
                          ),
                          const SizedBox(height: CanvasTokens.space8),
                          ...PreviewRegistry.getAll().map((widgetId) {
                            return Container(
                              margin: const EdgeInsets.only(
                                  bottom: CanvasTokens.space4),
                              child: ElevatedButton.icon(
                                onPressed: () {
                                  appState.selectWidget(widgetId);
                                },
                                icon: const Icon(Icons.preview, size: 16),
                                label: Text(widgetId),
                                style: ElevatedButton.styleFrom(
                                  padding: const EdgeInsets.symmetric(
                                    horizontal: CanvasTokens.space8,
                                    vertical: CanvasTokens.space4,
                                  ),
                                  alignment: Alignment.centerLeft,
                                ),
                              ),
                            );
                          }).toList(),
                        ],
                      ),
                    ),
                    
                    const Spacer(),
                    
                    // Footer
                    Container(
                      padding: const EdgeInsets.all(CanvasTokens.space12),
                      decoration: const BoxDecoration(
                        border: Border(
                          top: BorderSide(
                            color: CanvasColors.borderPrimary,
                            width: 1,
                          ),
                        ),
                      ),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          Text(
                            'Mode',
                            style: CanvasTypography.labelMedium,
                          ),
                          const SizedBox(height: CanvasTokens.space8),
                          StatusBadge(
                            label: 'Shell Demo',
                            color: CanvasColors.info,
                            icon: Icons.edit,
                          ),
                        ],
                      ),
                    ),
                  ],
                ),
              ),
              
              // Right side: Content
              Expanded(
                child: Column(
                  children: [
                    // Top bar
                    Container(
                      color: CanvasColors.bgSecondary,
                      padding: const EdgeInsets.symmetric(
                        horizontal: CanvasTokens.space16,
                        vertical: CanvasTokens.space12,
                      ),
                      child: Row(
                        children: [
                          Text(
                            _demoScreens[_selectedScreenIndex].$1,
                            style: CanvasTypography.headingSmall,
                          ),
                          const Spacer(),
                          Text(
                            'Design System Demo',
                            style: CanvasTypography.bodySmall.copyWith(
                              color: CanvasColors.textSecondary,
                            ),
                          ),
                        ],
                      ),
                    ),
                    
                    // Content
                    Expanded(
                      child: _demoScreens[_selectedScreenIndex].$2,
                    ),
                  ],
                ),
              ),
            ],
          ),
        );
      },
    );
  }
}

/// Extension to provide status badge in main.dart
class StatusBadge extends StatelessWidget {
  final String label;
  final Color color;
  final IconData? icon;

  const StatusBadge({
    Key? key,
    required this.label,
    required this.color,
    this.icon,
  }) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(
        horizontal: CanvasTokens.space8,
        vertical: CanvasTokens.space4,
      ),
      decoration: BoxDecoration(
        color: color.withOpacity(0.1),
        border: Border.all(color: color, width: 1),
        borderRadius: BorderRadius.circular(CanvasTokens.radius6),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          if (icon != null) ...[
            Icon(icon, size: 14, color: color),
            const SizedBox(width: CanvasTokens.space4),
          ],
          Text(
            label,
            style: CanvasTypography.labelSmall.copyWith(color: color),
          ),
        ],
      ),
    );
  }
}
