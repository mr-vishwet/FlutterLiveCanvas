import 'package:flutter/material.dart';
import '../theme/canvas_theme.dart';
import '../widgets/canvas_widgets.dart';

/// Screen 6: Inspector Panel - shows widget tree and properties
class InspectorPanel extends StatefulWidget {
  const InspectorPanel({Key? key}) : super(key: key);

  @override
  State<InspectorPanel> createState() => _InspectorPanelState();
}

class _InspectorPanelState extends State<InspectorPanel> {
  String? selectedNode;

  @override
  Widget build(BuildContext context) {
    return CanvasCard(
      title: 'Inspector',
      child: Column(
        children: [
          // Widget tree
          Container(
            decoration: const BoxDecoration(
              border: Border(
                bottom: BorderSide(
                  color: CanvasColors.borderPrimary,
                  width: 1,
                ),
              ),
            ),
            child: Column(
              children: [
                _buildTreeNode('Scaffold', level: 0),
                _buildTreeNode('AppBar', level: 1),
                _buildTreeNode('Text(title)', level: 2),
                _buildTreeNode('Body', level: 1),
                _buildTreeNode('Column', level: 2, isSelected: selectedNode == 'Column'),
                _buildTreeNode('ElevatedButton', level: 3),
                _buildTreeNode('Text(label)', level: 4),
              ],
            ),
          ),
          const SizedBox(height: CanvasTokens.space12),
          
          // Properties
          if (selectedNode != null) ...[
            SectionHeader(
              title: 'Properties',
              subtitle: 'Selected: $selectedNode',
            ),
            PropertyRow(
              label: 'color',
              type: 'Color',
              value: '#FFFFFF',
              isEditable: true,
              onEdit: () {},
            ),
            PropertyRow(
              label: 'padding',
              type: 'EdgeInsets',
              value: 'all(16)',
              isEditable: true,
              onEdit: () {},
            ),
            PropertyRow(
              label: 'alignment',
              type: 'Alignment',
              value: 'center',
              isEditable: true,
              onEdit: () {},
            ),
          ],
        ],
      ),
    );
  }

  Widget _buildTreeNode(
    String name, {
    required int level,
    bool isSelected = false,
  }) {
    return InkWell(
      onTap: () => setState(() => selectedNode = isSelected ? null : name),
      hoverColor: CanvasColors.hover,
      child: Container(
        color: isSelected ? CanvasColors.selected : Colors.transparent,
        padding: EdgeInsets.only(
          left: 12.0 + (level * 16.0),
          right: CanvasTokens.space12,
          top: CanvasTokens.space8,
          bottom: CanvasTokens.space8,
        ),
        child: Row(
          children: [
            Icon(
              Icons.chevron_right,
              size: 16,
              color: CanvasColors.textTertiary,
            ),
            const SizedBox(width: CanvasTokens.space4),
            Text(
              name,
              style: CanvasTypography.bodySmall.copyWith(
                color: isSelected
                    ? CanvasColors.focus
                    : CanvasColors.textPrimary,
                fontWeight: isSelected ? FontWeight.w600 : FontWeight.w400,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

/// Screen 7: Diagnostics Panel - shows errors, warnings, and recovery actions
class DiagnosticsPanel extends StatelessWidget {
  const DiagnosticsPanel({Key? key}) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return CanvasCard(
      title: 'Diagnostics',
      subtitle: Text(
        '2 issues detected',
        style: CanvasTypography.bodySmall.copyWith(
          color: CanvasColors.warning,
        ),
      ),
      padding: EdgeInsets.zero,
      child: Column(
        children: [
          DiagnosticRow(
            icon: Icons.warning,
            iconColor: CanvasColors.warning,
            title: 'Missing provider',
            description: 'CounterProvider is not initialized in the widget tree',
            actionLabel: 'Fix',
            onAction: () {},
          ),
          DiagnosticRow(
            icon: Icons.error,
            iconColor: CanvasColors.error,
            title: 'Unsupported API',
            description: 'platform_channels requires additional setup',
            actionLabel: 'Details',
            onAction: () {},
            isExpandable: true,
          ),
          Padding(
            padding: const EdgeInsets.all(CanvasTokens.space12),
            child: Row(
              children: [
                Expanded(
                  child: ElevatedButton.icon(
                    onPressed: () {},
                    icon: const Icon(Icons.refresh),
                    label: const Text('Retry Preview'),
                  ),
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }
}

/// Screen 8: Runtime Status Bar - shows preview health and controls
class RuntimeStatusBar extends StatefulWidget {
  const RuntimeStatusBar({Key? key}) : super(key: key);

  @override
  State<RuntimeStatusBar> createState() => _RuntimeStatusBarState();
}

class _RuntimeStatusBarState extends State<RuntimeStatusBar> {
  late DateTime lastUpdate = DateTime.now();

  @override
  Widget build(BuildContext context) {
    return Container(
      color: CanvasColors.bgSecondary,
      padding: const EdgeInsets.symmetric(
        horizontal: CanvasTokens.space12,
        vertical: CanvasTokens.space8,
      ),
      child: Row(
        children: [
          StatusBadge(
            label: 'Running',
            color: CanvasColors.success,
            icon: Icons.circle,
          ),
          const SizedBox(width: CanvasTokens.space12),
          Text(
            'Last updated: ${lastUpdate.hour}:${lastUpdate.minute}:${lastUpdate.second}',
            style: CanvasTypography.bodySmall.copyWith(
              color: CanvasColors.textSecondary,
            ),
          ),
          const SizedBox(width: CanvasTokens.space12),
          Text('Render: 145ms', style: CanvasTypography.labelSmall),
          const Spacer(),
          ElevatedButton.icon(
            onPressed: () {
              setState(() => lastUpdate = DateTime.now());
              ScaffoldMessenger.of(context).showSnackBar(
                const SnackBar(content: Text('Hot reloading...')),
              );
            },
            icon: const Icon(Icons.flash_on, size: 16),
            label: const Text('Hot Reload'),
            style: ElevatedButton.styleFrom(
              padding: const EdgeInsets.symmetric(
                horizontal: CanvasTokens.space12,
                vertical: CanvasTokens.space4,
              ),
            ),
          ),
          const SizedBox(width: CanvasTokens.space8),
          OutlinedButton.icon(
            onPressed: () {},
            icon: const Icon(Icons.restart_alt, size: 16),
            label: const Text('Hot Restart'),
            style: OutlinedButton.styleFrom(
              padding: const EdgeInsets.symmetric(
                horizontal: CanvasTokens.space12,
                vertical: CanvasTokens.space4,
              ),
            ),
          ),
        ],
      ),
    );
  }
}

/// Screen 9: Error Recovery Flow
class ErrorRecoveryCard extends StatelessWidget {
  final String problemTitle;
  final String explanation;
  final List<String> recommendedFixes;
  final VoidCallback onRetry;

  const ErrorRecoveryCard({
    Key? key,
    required this.problemTitle,
    required this.explanation,
    required this.recommendedFixes,
    required this.onRetry,
  }) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return CanvasCard(
      title: problemTitle,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            explanation,
            style: CanvasTypography.bodyMedium.copyWith(
              color: CanvasColors.textSecondary,
            ),
          ),
          const SizedBox(height: CanvasTokens.space16),
          Text(
            'Recommended fixes:',
            style: CanvasTypography.labelLarge,
          ),
          const SizedBox(height: CanvasTokens.space8),
          ...List.generate(
            recommendedFixes.length,
            (index) => Padding(
              padding: const EdgeInsets.only(bottom: CanvasTokens.space8),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Container(
                    width: 24,
                    height: 24,
                    decoration: BoxDecoration(
                      color: CanvasColors.bgSecondary,
                      borderRadius:
                          BorderRadius.circular(CanvasTokens.radius6),
                    ),
                    alignment: Alignment.center,
                    child: Text(
                      '${index + 1}',
                      style: CanvasTypography.labelSmall,
                    ),
                  ),
                  const SizedBox(width: CanvasTokens.space12),
                  Expanded(
                    child: Text(
                      recommendedFixes[index],
                      style: CanvasTypography.bodySmall,
                    ),
                  ),
                ],
              ),
            ),
          ),
          const SizedBox(height: CanvasTokens.space16),
          SizedBox(
            width: double.infinity,
            child: ElevatedButton(
              onPressed: onRetry,
              child: const Text('Retry Preview'),
            ),
          ),
        ],
      ),
    );
  }
}
