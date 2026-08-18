import 'package:flutter/material.dart';
import '../theme/canvas_theme.dart';

/// Compact button for toolbar actions
class CanvasToolButton extends StatelessWidget {
  final IconData icon;
  final String label;
  final VoidCallback onPressed;
  final bool isActive;
  final String? tooltip;

  const CanvasToolButton({
    Key? key,
    required this.icon,
    required this.label,
    required this.onPressed,
    this.isActive = false,
    this.tooltip,
  }) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return Tooltip(
      message: tooltip ?? label,
      child: Material(
        color: Colors.transparent,
        child: InkWell(
          onTap: onPressed,
          hoverColor: CanvasColors.hover,
          borderRadius: BorderRadius.circular(CanvasTokens.radius6),
          child: Container(
            padding: const EdgeInsets.symmetric(
              horizontal: CanvasTokens.space8,
              vertical: CanvasTokens.space8,
            ),
            decoration: BoxDecoration(
              color: isActive ? CanvasColors.selected : Colors.transparent,
              borderRadius: BorderRadius.circular(CanvasTokens.radius6),
              border: Border.all(
                color: isActive ? CanvasColors.focus : Colors.transparent,
                width: 1,
              ),
            ),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                Icon(
                  icon,
                  size: 18,
                  color: isActive ? CanvasColors.focus : CanvasColors.textPrimary,
                ),
                const SizedBox(height: CanvasTokens.space4),
                Text(
                  label,
                  style: CanvasTypography.labelSmall.copyWith(
                    color: isActive
                        ? CanvasColors.focus
                        : CanvasColors.textSecondary,
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}

/// Compact chip for state/variant selection
class CanvasChip extends StatelessWidget {
  final String label;
  final bool isSelected;
  final VoidCallback? onPressed;
  final bool isClickable;

  const CanvasChip({
    Key? key,
    required this.label,
    this.isSelected = false,
    this.onPressed,
    this.isClickable = true,
  }) : super(key: key);

  @override
  Widget build(BuildContext context) {
    final child = Container(
      padding: const EdgeInsets.symmetric(
        horizontal: CanvasTokens.space8,
        vertical: CanvasTokens.space4,
      ),
      decoration: BoxDecoration(
        color: isSelected ? CanvasColors.focus : CanvasColors.bgSecondary,
        border: Border.all(
          color: isSelected ? CanvasColors.focus : CanvasColors.borderPrimary,
          width: 1,
        ),
        borderRadius: BorderRadius.circular(CanvasTokens.radius6),
      ),
      child: Text(
        label,
        style: CanvasTypography.labelSmall.copyWith(
          color: isSelected ? Colors.white : CanvasColors.textPrimary,
          fontWeight: FontWeight.w500,
        ),
      ),
    );

    if (!isClickable || onPressed == null) {
      return child;
    }

    return Material(
      color: Colors.transparent,
      child: InkWell(
        onTap: onPressed,
        borderRadius: BorderRadius.circular(CanvasTokens.radius6),
        child: child,
      ),
    );
  }
}

/// Card for displaying content panels
class CanvasCard extends StatelessWidget {
  final String? title;
  final Widget? subtitle;
  final Widget child;
  final EdgeInsets? padding;
  final Widget? trailing;

  const CanvasCard({
    Key? key,
    this.title,
    this.subtitle,
    required this.child,
    this.padding = const EdgeInsets.all(CanvasTokens.space16),
    this.trailing,
  }) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: padding ?? EdgeInsets.zero,
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          mainAxisSize: MainAxisSize.min,
          children: [
            if (title != null)
              Padding(
                padding: const EdgeInsets.only(bottom: CanvasTokens.space12),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text(
                          title!,
                          style: CanvasTypography.headingSmall,
                        ),
                        if (subtitle != null) ...[
                          const SizedBox(height: CanvasTokens.space4),
                          subtitle!,
                        ],
                      ],
                    ),
                    if (trailing != null) trailing!,
                  ],
                ),
              ),
            if (title != null)
              const Divider(
                color: CanvasColors.borderPrimary,
                height: 1,
              ),
            if (title != null)
              const SizedBox(height: CanvasTokens.space12),
            child,
          ],
        ),
      ),
    );
  }
}

/// Empty state card for idle/inactive states
class CanvasEmptyState extends StatelessWidget {
  final String title;
  final String description;
  final Widget? illustration;
  final String? primaryButtonLabel;
  final VoidCallback? onPrimaryButtonPressed;
  final String? secondaryButtonLabel;
  final VoidCallback? onSecondaryButtonPressed;

  const CanvasEmptyState({
    Key? key,
    required this.title,
    required this.description,
    this.illustration,
    this.primaryButtonLabel,
    this.onPrimaryButtonPressed,
    this.secondaryButtonLabel,
    this.onSecondaryButtonPressed,
  }) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Card(
        child: Padding(
          padding: const EdgeInsets.all(CanvasTokens.space24),
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 400),
            child: Column(
              mainAxisSize: MainAxisSize.min,
              children: [
                if (illustration != null) ...[
                  illustration!,
                  const SizedBox(height: CanvasTokens.space24),
                ],
                Text(
                  title,
                  style: CanvasTypography.displaySmall,
                  textAlign: TextAlign.center,
                ),
                const SizedBox(height: CanvasTokens.space8),
                Text(
                  description,
                  style: CanvasTypography.bodyMedium.copyWith(
                    color: CanvasColors.textSecondary,
                  ),
                  textAlign: TextAlign.center,
                ),
                if (primaryButtonLabel != null) ...[
                  const SizedBox(height: CanvasTokens.space24),
                  Row(
                    children: [
                      if (secondaryButtonLabel != null)
                        Expanded(
                          child: OutlinedButton(
                            onPressed: onSecondaryButtonPressed,
                            child: Text(secondaryButtonLabel!),
                          ),
                        ),
                      if (secondaryButtonLabel != null)
                        const SizedBox(width: CanvasTokens.space8),
                      Expanded(
                        child: ElevatedButton(
                          onPressed: onPrimaryButtonPressed,
                          child: Text(primaryButtonLabel!),
                        ),
                      ),
                    ],
                  ),
                ],
              ],
            ),
          ),
        ),
      ),
    );
  }
}

/// Diagnostic message row
class DiagnosticRow extends StatelessWidget {
  final IconData icon;
  final Color iconColor;
  final String title;
  final String description;
  final String? actionLabel;
  final VoidCallback? onAction;
  final bool isExpandable;

  const DiagnosticRow({
    Key? key,
    required this.icon,
    required this.iconColor,
    required this.title,
    required this.description,
    this.actionLabel,
    this.onAction,
    this.isExpandable = false,
  }) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(CanvasTokens.space12),
      decoration: BoxDecoration(
        border: Border(
          bottom: BorderSide(
            color: CanvasColors.borderSecondary,
            width: 1,
          ),
        ),
      ),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Icon(icon, color: iconColor, size: 18),
          const SizedBox(width: CanvasTokens.space12),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(
                  title,
                  style: CanvasTypography.labelLarge,
                ),
                const SizedBox(height: CanvasTokens.space4),
                Text(
                  description,
                  style: CanvasTypography.bodySmall,
                ),
              ],
            ),
          ),
          if (actionLabel != null) ...[
            const SizedBox(width: CanvasTokens.space12),
            TextButton(
              onPressed: onAction,
              child: Text(actionLabel!),
            ),
          ],
          if (isExpandable) ...[
            const SizedBox(width: CanvasTokens.space8),
            const Icon(
              Icons.expand_more,
              size: 18,
              color: CanvasColors.textSecondary,
            ),
          ],
        ],
      ),
    );
  }
}

/// Status indicator badge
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

/// Section header with optional subtitle and actions
class SectionHeader extends StatelessWidget {
  final String title;
  final String? subtitle;
  final Widget? trailing;

  const SectionHeader({
    Key? key,
    required this.title,
    this.subtitle,
    this.trailing,
  }) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(
        horizontal: CanvasTokens.space16,
        vertical: CanvasTokens.space12,
      ),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(title, style: CanvasTypography.headingSmall),
              if (subtitle != null) ...[
                const SizedBox(height: CanvasTokens.space4),
                Text(
                  subtitle!,
                  style: CanvasTypography.bodySmall.copyWith(
                    color: CanvasColors.textTertiary,
                  ),
                ),
              ],
            ],
          ),
          if (trailing != null) trailing!,
        ],
      ),
    );
  }
}

/// Property row for inspector
class PropertyRow extends StatelessWidget {
  final String label;
  final String value;
  final String? type;
  final bool isEditable;
  final VoidCallback? onEdit;

  const PropertyRow({
    Key? key,
    required this.label,
    required this.value,
    this.type,
    this.isEditable = false,
    this.onEdit,
  }) : super(key: key);

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(
        horizontal: CanvasTokens.space12,
        vertical: CanvasTokens.space8,
      ),
      decoration: const BoxDecoration(
        border: Border(
          bottom: BorderSide(
            color: CanvasColors.borderSecondary,
            width: 1,
          ),
        ),
      ),
      child: Row(
        children: [
          Expanded(
            flex: 1,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(
                  label,
                  style: CanvasTypography.labelMedium,
                ),
                if (type != null) ...[
                  const SizedBox(height: CanvasTokens.space2),
                  Text(
                    type!,
                    style: CanvasTypography.labelSmall.copyWith(
                      color: CanvasColors.textTertiary,
                    ),
                  ),
                ],
              ],
            ),
          ),
          const SizedBox(width: CanvasTokens.space12),
          Expanded(
            flex: 1,
            child: Text(
              value,
              style: CanvasTypography.monoSmall,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
            ),
          ),
          if (isEditable) ...[
            const SizedBox(width: CanvasTokens.space8),
            Tooltip(
              message: 'Edit',
              child: IconButton(
                icon: const Icon(Icons.edit, size: 16),
                onPressed: onEdit,
                constraints: const BoxConstraints(
                  minWidth: CanvasTokens.controlHeightMin,
                  minHeight: CanvasTokens.controlHeightMin,
                ),
                padding: const EdgeInsets.all(CanvasTokens.space4),
              ),
            ),
          ],
        ],
      ),
    );
  }
}
