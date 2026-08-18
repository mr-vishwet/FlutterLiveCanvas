import 'package:flutter/material.dart';
import '../theme/canvas_theme.dart';
import '../widgets/canvas_widgets.dart';

/// Screen 1: Empty State - shown when no preview is selected
class EmptyStateScreen extends StatelessWidget {
  const EmptyStateScreen({Key? key}) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return CanvasEmptyState(
      title: 'No preview selected',
      description: 'Open a Flutter widget file to begin. Flutter Canvas will auto-detect previewable widgets in the current file.',
      illustration: Container(
        width: 120,
        height: 120,
        decoration: BoxDecoration(
          border: Border.all(
            color: CanvasColors.borderPrimary,
            width: 2,
          ),
          borderRadius: BorderRadius.circular(CanvasTokens.radius12),
        ),
        child: const Icon(
          Icons.devices,
          size: 48,
          color: CanvasColors.textTertiary,
        ),
      ),
      primaryButtonLabel: 'Open sample',
      onPrimaryButtonPressed: () {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Opening sample app...')),
        );
      },
      secondaryButtonLabel: 'View limitations',
      onSecondaryButtonPressed: () {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Showing limitations...')),
        );
      },
    );
  }
}

/// Screen 2: Widget Discovery - shown when previewable widgets are detected
class DiscoveryScreen extends StatefulWidget {
  const DiscoveryScreen({Key? key}) : super(key: key);

  @override
  State<DiscoveryScreen> createState() => _DiscoveryScreenState();
}

class _DiscoveryScreenState extends State<DiscoveryScreen> {
  String selectedWidget = 'Counter';

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        // Discovery chip at top
        Container(
          color: CanvasColors.bgSecondary,
          padding: const EdgeInsets.all(CanvasTokens.space12),
          child: Row(
            children: [
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Row(
                      children: [
                        Text(
                          selectedWidget,
                          style: CanvasTypography.labelLarge,
                        ),
                        const SizedBox(width: CanvasTokens.space8),
                        StatusBadge(
                          label: 'Recommended',
                          color: CanvasColors.success,
                          icon: Icons.check_circle,
                        ),
                      ],
                    ),
                    const SizedBox(height: CanvasTokens.space4),
                    Text(
                      'lib/main.dart · Line 42',
                      style: CanvasTypography.bodySmall,
                    ),
                  ],
                ),
              ),
              PopupMenuButton<String>(
                itemBuilder: (context) => [
                  const PopupMenuItem(value: 'Counter', child: Text('Counter')),
                  const PopupMenuItem(value: 'Button', child: Text('Button')),
                  const PopupMenuItem(value: 'Card', child: Text('Card')),
                ],
                onSelected: (value) {
                  setState(() => selectedWidget = value);
                },
                child: const Icon(Icons.arrow_drop_down),
              ),
            ],
          ),
        ),
        Expanded(
          child: Center(
            child: SingleChildScrollView(
              child: CanvasCard(
                title: 'Preview setup required',
                subtitle: Text(
                  'This widget needs some inputs before preview',
                  style: CanvasTypography.bodySmall.copyWith(
                    color: CanvasColors.textSecondary,
                  ),
                ),
                child: Column(
                  children: [
                    PropertyRow(
                      label: 'initialCount',
                      type: 'int',
                      value: '0',
                      isEditable: true,
                      onEdit: () {},
                    ),
                    PropertyRow(
                      label: 'onCountChanged',
                      type: 'void Function(int)',
                      value: '(count) {}',
                      isEditable: true,
                      onEdit: () {},
                    ),
                  ],
                ),
              ),
            ),
          ),
        ),
      ],
    );
  }
}

/// Screen 3: Main Preview Canvas - the core experience
class MainPreviewScreen extends StatefulWidget {
  const MainPreviewScreen({Key? key}) : super(key: key);

  @override
  State<MainPreviewScreen> createState() => _MainPreviewScreenState();
}

class _MainPreviewScreenState extends State<MainPreviewScreen> {
  String selectedDevice = 'Pixel 6';
  String selectedTheme = 'Light';
  String selectedLocale = 'English';
  double textScale = 1.0;
  bool isLoading = false;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        // Toolbar
        Container(
          color: CanvasColors.bgSecondary,
          padding: const EdgeInsets.symmetric(
            horizontal: CanvasTokens.space12,
            vertical: CanvasTokens.space8,
          ),
          child: Row(
            children: [
              // Device selector
              Tooltip(
                message: 'Device preset',
                child: DropdownButton<String>(
                  value: selectedDevice,
                  items: ['Pixel 6', 'iPhone 14', 'iPad Pro']
                      .map((d) => DropdownMenuItem(value: d, child: Text(d)))
                      .toList(),
                  onChanged: (value) => setState(() => selectedDevice = value!),
                  underline: Container(),
                ),
              ),
              const SizedBox(width: CanvasTokens.space8),
              
              // Theme selector
              Tooltip(
                message: 'Theme',
                child: DropdownButton<String>(
                  value: selectedTheme,
                  items: ['Light', 'Dark']
                      .map((t) => DropdownMenuItem(value: t, child: Text(t)))
                      .toList(),
                  onChanged: (value) => setState(() => selectedTheme = value!),
                  underline: Container(),
                ),
              ),
              const SizedBox(width: CanvasTokens.space8),
              
              // Locale selector
              Tooltip(
                message: 'Locale',
                child: DropdownButton<String>(
                  value: selectedLocale,
                  items: ['English', 'Spanish', 'Japanese']
                      .map((l) => DropdownMenuItem(value: l, child: Text(l)))
                      .toList(),
                  onChanged: (value) => setState(() => selectedLocale = value!),
                  underline: Container(),
                ),
              ),
              const Spacer(),
              
              // Text scale
              SizedBox(
                width: 120,
                child: Slider(
                  value: textScale,
                  min: 0.8,
                  max: 1.5,
                  onChanged: (value) => setState(() => textScale = value),
                ),
              ),
              Text('${textScale.toStringAsFixed(1)}x', style: CanvasTypography.labelSmall),
              const SizedBox(width: CanvasTokens.space8),
              
              // Action buttons
              CanvasToolButton(
                icon: Icons.refresh,
                label: 'Reload',
                onPressed: () => setState(() => isLoading = true),
              ),
              const SizedBox(width: CanvasTokens.space4),
              CanvasToolButton(
                icon: Icons.camera,
                label: 'Snapshot',
                onPressed: () {},
              ),
            ],
          ),
        ),
        
        // Canvas area
        Expanded(
          child: Container(
            color: CanvasColors.bgPrimary,
            child: Stack(
              alignment: Alignment.center,
              children: [
                // Preview content
                Container(
                  margin: const EdgeInsets.all(CanvasTokens.space16),
                  decoration: BoxDecoration(
                    border: Border.all(color: CanvasColors.borderPrimary),
                    borderRadius: BorderRadius.circular(CanvasTokens.radius8),
                    boxShadow: [
                      BoxShadow(
                        color: Colors.black.withOpacity(0.1),
                        blurRadius: 8,
                      ),
                    ],
                  ),
                  child: isLoading
                      ? Center(
                          child: Column(
                            mainAxisAlignment: MainAxisAlignment.center,
                            children: [
                              const SizedBox(
                                width: 48,
                                height: 48,
                                child: CircularProgressIndicator(),
                              ),
                              const SizedBox(height: CanvasTokens.space12),
                              Text(
                                'Reloading...',
                                style: CanvasTypography.bodySmall,
                              ),
                            ],
                          ),
                        )
                      : SingleChildScrollView(
                          child: Padding(
                            padding: const EdgeInsets.all(CanvasTokens.space24),
                            child: Column(
                              mainAxisAlignment: MainAxisAlignment.center,
                              children: [
                                Icon(
                                  Icons.widgets,
                                  size: 96,
                                  color: CanvasColors.textTertiary,
                                ),
                                const SizedBox(height: CanvasTokens.space12),
                                Text(
                                  'Preview of: Counter',
                                  style: CanvasTypography.headingSmall,
                                ),
                                const SizedBox(height: CanvasTokens.space8),
                                Text(
                                  'Device: $selectedDevice | Theme: $selectedTheme | Locale: $selectedLocale',
                                  style: CanvasTypography.bodySmall.copyWith(
                                    color: CanvasColors.textSecondary,
                                  ),
                                ),
                                const SizedBox(height: CanvasTokens.space24),
                                Container(
                                  padding: const EdgeInsets.all(CanvasTokens.space16),
                                  decoration: BoxDecoration(
                                    color: CanvasColors.bgSecondary,
                                    borderRadius: BorderRadius.circular(CanvasTokens.radius8),
                                  ),
                                  child: const Text('Your widget renders here'),
                                ),
                              ],
                            ),
                          ),
                        ),
                ),
              ],
            ),
          ),
        ),
      ],
    );
  }
}
