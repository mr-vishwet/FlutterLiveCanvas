import 'dart:ui' as ui;
import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';

class AccessibilityOverlay extends StatelessWidget {
  final Widget child;
  final AccessibilityConfig config;

  const AccessibilityOverlay({
    super.key,
    required this.child,
    required this.config,
  });

  @override
  Widget build(BuildContext context) {
    Widget current = child;

    if (config.colorBlindnessMode != 'none') {
      current = _ColorBlindnessSimulator(
        mode: config.colorBlindnessMode,
        child: current,
      );
    }

    if (config.highContrast) {
      current = _HighContrastWrapper(child: current);
    }

    if (config.forceRtl) {
      current = Directionality(
        textDirection: TextDirection.rtl,
        child: current,
      );
    }

    if (config.showTapTargets) {
      current = _TapTargetOverlay(child: current);
    }

    if (config.showOverflow) {
      current = _OverflowIndicator(child: current);
    }

    if (config.showSemantics) {
      current = _SemanticsOverlay(child: current);
    }

    if (config.textScale != 1.0) {
      current = MediaQuery(
        data: MediaQuery.of(context).copyWith(
          textScaleFactor: config.textScale,
        ),
        child: current,
      );
    }

    if (config.boldText) {
      current = MediaQuery(
        data: MediaQuery.of(context).copyWith(boldText: true),
        child: current,
      );
    }

    if (config.reduceMotion) {
      current = MediaQuery(
        data: MediaQuery.of(context).copyWith(disableAnimations: true),
        child: current,
      );
    }

    return current;
  }
}

class AccessibilityConfig {
  final double textScale;
  final bool highContrast;
  final bool forceRtl;
  final bool showTapTargets;
  final bool showOverflow;
  final bool showSemantics;
  final String colorBlindnessMode;
  final bool boldText;
  final bool reduceMotion;

  const AccessibilityConfig({
    this.textScale = 1.0,
    this.highContrast = false,
    this.forceRtl = false,
    this.showTapTargets = false,
    this.showOverflow = false,
    this.showSemantics = false,
    this.colorBlindnessMode = 'none',
    this.boldText = false,
    this.reduceMotion = false,
  });
}

class _ColorBlindnessSimulator extends StatelessWidget {
  final String mode;
  final Widget child;

  const _ColorBlindnessSimulator({
    required this.mode,
    required this.child,
  });

  @override
  Widget build(BuildContext context) {
    final matrix = _getColorMatrix(mode);
    if (matrix == null) return child;

    return ColorFiltered(
      colorFilter: ColorFilter.matrix(matrix),
      child: child,
    );
  }

  List<double>? _getColorMatrix(String mode) {
    switch (mode) {
      case 'protanopia':
        return [
          0.567, 0.433, 0.0, 0.0, 0.0,
          0.558, 0.442, 0.0, 0.0, 0.0,
          0.0, 0.242, 0.758, 0.0, 0.0,
          0.0, 0.0, 0.0, 1.0, 0.0,
        ];
      case 'deuteranopia':
        return [
          0.625, 0.375, 0.0, 0.0, 0.0,
          0.7, 0.3, 0.0, 0.0, 0.0,
          0.0, 0.3, 0.7, 0.0, 0.0,
          0.0, 0.0, 0.0, 1.0, 0.0,
        ];
      case 'tritanopia':
        return [
          0.95, 0.05, 0.0, 0.0, 0.0,
          0.0, 0.433, 0.567, 0.0, 0.0,
          0.0, 0.475, 0.525, 0.0, 0.0,
          0.0, 0.0, 0.0, 1.0, 0.0,
        ];
      case 'achromatopsia':
        return [
          0.299, 0.587, 0.114, 0.0, 0.0,
          0.299, 0.587, 0.114, 0.0, 0.0,
          0.299, 0.587, 0.114, 0.0, 0.0,
          0.0, 0.0, 0.0, 1.0, 0.0,
        ];
      default:
        return null;
    }
  }
}

class _HighContrastWrapper extends StatelessWidget {
  final Widget child;
  const _HighContrastWrapper({required this.child});

  @override
  Widget build(BuildContext context) {
    final theme = Theme.of(context);
    return Theme(
      data: theme.copyWith(
        colorScheme: theme.colorScheme.copyWith(
          brightness: Brightness.light,
        ),
      ),
      child: child,
    );
  }
}

class _TapTargetOverlay extends StatefulWidget {
  final Widget child;
  const _TapTargetOverlay({required this.child});

  @override
  State<_TapTargetOverlay> createState() => _TapTargetOverlayState();
}

class _TapTargetOverlayState extends State<_TapTargetOverlay> {
  List<Rect> _tapTargets = [];

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => _findTapTargets());
  }

  void _findTapTargets() {
    final renderObject = context.findRenderObject();
    if (renderObject == null) return;

    final targets = <Rect>[];
    _visitTapTargets(renderObject, targets, Matrix4.identity());
    setState(() => _tapTargets = targets);
  }

  void _visitTapTargets(
    RenderObject renderObject,
    List<Rect> targets,
    Matrix4 parentTransform,
  ) {
    final matrix = parentTransform.clone();
    final transform = renderObject.getTransformTo(null);
    matrix.multiply(transform);

    final paintBounds = renderObject.paintBounds;
    final topLeft = MatrixUtils.transformPoint(matrix, paintBounds.topLeft);
    final bottomRight = MatrixUtils.transformPoint(matrix, paintBounds.bottomRight);
    final rect = Rect.fromLTRB(topLeft.dx, topLeft.dy, bottomRight.dx, bottomRight.dy);

    if (renderObject is RenderProxyBox || renderObject is _RenderTapTargetSurface) {
      if (rect.width > 0 && rect.height > 0 && rect.width < 200 && rect.height < 200) {
        targets.add(rect);
      }
    }

    if (renderObject is RenderObjectWithChildMixin) {
      final child = renderObject.child;
      if (child != null) {
        _visitTapTargets(child, targets, matrix);
      }
    }

    if (renderObject is ContainerRenderObjectMixin) {
      renderObject.visitChildren((child) {
        _visitTapTargets(child, targets, matrix);
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Stack(
      children: [
        widget.child,
        if (_tapTargets.isNotEmpty)
          Positioned.fill(
            child: IgnorePointer(
              child: CustomPaint(
                painter: _TapTargetPainter(targets: _tapTargets),
              ),
            ),
          ),
        Positioned(
          right: 8,
          bottom: 8,
          child: Container(
            padding: const EdgeInsets.all(6),
            color: Colors.black87,
            child: Text(
              '${_tapTargets.length} tap targets',
              style: const TextStyle(color: Colors.white, fontSize: 10),
            ),
          ),
        ),
      ],
    );
  }
}

class _TapTargetPainter extends CustomPainter {
  final List<Rect> targets;

  _TapTargetPainter({required this.targets});

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()
      ..color = Colors.blue.withValues(alpha: 0.15)
      ..style = PaintingStyle.fill;
    final borderPaint = Paint()
      ..color = Colors.blue.withValues(alpha: 0.4)
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.5;

    for (final rect in targets) {
      canvas.drawRect(rect, paint);
      canvas.drawRect(rect, borderPaint);
    }
  }

  @override
  bool shouldRepaint(_TapTargetPainter oldDelegate) =>
      targets != oldDelegate.targets;
}

class _RenderTapTargetSurface extends RenderProxyBox {
  _RenderTapTargetSurface({RenderBox? child}) : super(child);
}

class _OverflowIndicator extends StatefulWidget {
  final Widget child;
  const _OverflowIndicator({required this.child});

  @override
  State<_OverflowIndicator> createState() => _OverflowIndicatorState();
}

class _OverflowIndicatorState extends State<_OverflowIndicator> {
  bool _isOverflowing = false;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) => _checkOverflow());
  }

  void _checkOverflow() {
    final renderBox = context.findRenderObject() as RenderBox?;
    if (renderBox == null || !renderBox.hasSize) return;
    if (renderBox.paintBounds.width > renderBox.size.width ||
        renderBox.paintBounds.height > renderBox.size.height) {
      setState(() => _isOverflowing = true);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Stack(
      children: [
        widget.child,
        if (_isOverflowing)
          Positioned(
            top: 0,
            left: 0,
            right: 0,
            child: Container(
              height: 3,
              color: Colors.red,
            ),
          ),
      ],
    );
  }
}

class _SemanticsOverlay extends StatelessWidget {
  final Widget child;
  const _SemanticsOverlay({required this.child});

  @override
  Widget build(BuildContext context) {
    return Semantics(
      explicitChildNodes: true,
      child: child,
    );
  }
}
