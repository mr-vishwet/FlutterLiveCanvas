import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'bridge.dart';
import 'preview_host.dart';
import 'variants.dart';
import 'theme/canvas_theme.dart';
import 'screens/preview_screens.dart';
import 'screens/inspector_and_diagnostics.dart';
import 'widgets/canvas_widgets.dart';

void main() {
  runApp(
    MultiProvider(
      providers: [
        ChangeNotifierProvider(create: (_) => PreviewAppState()),
      ],
      child: const CanvasApp(),
    ),
  );
}

/// Application state management
class PreviewAppState extends ChangeNotifier {
  PreviewScreenState _currentScreen = PreviewScreenState.empty;
  
  PreviewScreenState get currentScreen => _currentScreen;
  
  void switchScreen(PreviewScreenState screen) {
    _currentScreen = screen;
    notifyListeners();
  }
}

enum PreviewScreenState {
  empty,
  discovery,
  main,
  inspector,
  diagnostics,
  error,
}

/// Main Canvas App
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

/// Home screen with layout
class CanvasHome extends StatefulWidget {
  const CanvasHome({Key? key}) : super(key: key);

  @override
  State<CanvasHome> createState() => _CanvasHomeState();
}

class _CanvasHomeState extends State<CanvasHome> {
  int _selectedScreenIndex = 0;

  final List<(String, PreviewScreenState, Widget)> _screens = [
    ('Empty', PreviewScreenState.empty, const EmptyStateScreen()),
    ('Discovery', PreviewScreenState.discovery, const DiscoveryScreen()),
    ('Main Preview', PreviewScreenState.main, const MainPreviewScreen()),
    ('Inspector', PreviewScreenState.inspector, const InspectorPanel()),
    ('Diagnostics', PreviewScreenState.diagnostics, const DiagnosticsPanel()),
  ];

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: CanvasColors.bgPrimary,
      body: Row(
        children: [
          // Sidebar navigation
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
                        'Design System Demo',
                        style: CanvasTypography.bodySmall.copyWith(
                          color: CanvasColors.textSecondary,
                        ),
                      ),
                    ],
                  ),
                ),
                
                // Navigation items
                Expanded(
                  child: ListView.builder(
                    itemCount: _screens.length,
                    itemBuilder: (context, index) {
                      final (label, _, _) = _screens[index];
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
                        ),
                        child: ListTile(
                          dense: true,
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
                          onTap: () => setState(() => _selectedScreenIndex = index),
                        ),
                      );
                    },
                  ),
                ),
                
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
                        'Status',
                        style: CanvasTypography.labelMedium,
                      ),
                      const SizedBox(height: CanvasTokens.space8),
                      Row(
                        children: [
                          StatusBadge(
                            label: 'Connected',
                            color: CanvasColors.success,
                            icon: Icons.circle,
                          ),
                        ],
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
          
          // Main content area
          Expanded(
            child: Column(
              children: [
                // Top toolbar
                Container(
                  color: CanvasColors.bgSecondary,
                  padding: const EdgeInsets.symmetric(
                    horizontal: CanvasTokens.space12,
                    vertical: CanvasTokens.space8,
                  ),
                  child: Row(
                    children: [
                      Text(
                        _screens[_selectedScreenIndex].$1,
                        style: CanvasTypography.headingSmall,
                      ),
                      const Spacer(),
                      Tooltip(
                        message: 'Settings',
                        child: IconButton(
                          icon: const Icon(Icons.settings),
                          onPressed: () {
                            ScaffoldMessenger.of(context).showSnackBar(
                              const SnackBar(
                                content: Text('Settings would open here'),
                              ),
                            );
                          },
                        ),
                      ),
                    ],
                  ),
                ),
                
                // Content area
                Expanded(
                  child: _screens[_selectedScreenIndex].$3,
                ),
                
                // Status bar (shown for main preview screen)
                if (_selectedScreenIndex == 2)
                  const RuntimeStatusBar(),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

