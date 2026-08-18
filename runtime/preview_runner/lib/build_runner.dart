/// Flutter Canvas Preview Registry Generator
///
/// Auto-detects all public Widget classes in lib/ and generates a registry.
/// No @preview annotation needed - just write normal Flutter code!
///
/// How to use:
/// 1. Add to pubspec.yaml dev_dependencies:
///    build_runner: ^2.4.0
///    source_gen: ^1.4.0
///    analyzer: ^6.2.0
///
/// 2. Create build.yaml in project root:
///    (See build.yaml file)
///
/// 3. Run code generator:
///    flutter pub run build_runner build
///
/// 4. Generated registry at:
///    lib/generated/preview_registry.g.dart
///
/// Detection Rules:
/// ✅ REGISTER: class HomeScreen extends StatelessWidget { }
/// ✅ REGISTER: class LoginForm extends StatefulWidget { }
/// ✅ REGISTER: class ProfileCard extends Widget { }
/// ❌ SKIP: class _HelperWidget extends StatelessWidget { }
/// ❌ SKIP: mixin MyMixin { }

import 'package:build/build.dart';
import 'package:glob/glob.dart';

/// Generates PreviewRegistry by auto-detecting public Widget classes
Builder previewRegistryBuilder(BuilderOptions options) =>
    PreviewRegistryBuilder();

/// Main code generator class
class DetectedWidget {
  final String className;
  final String importUri;

  DetectedWidget(this.className, this.importUri);
}

class PreviewRegistryBuilder extends Builder {
  /// Build the registry
  @override
  Future<void> build(BuildStep buildStep) async {
    // Find all Dart files in lib/ (glob must reach root-level lib/*.dart too)
    final dartFiles = (await buildStep.findAssets(
      Glob('lib/**'),
    ).toList())
        .where((a) => a.path.endsWith('.dart'))
        .toList();

    print('\n[PreviewGenerator] ═════════════════════════════════════════');
    print('[PreviewGenerator] Flutter Canvas Preview Registry Generator');
    print('[PreviewGenerator] ═════════════════════════════════════════');
    print('[PreviewGenerator] Scanning ${dartFiles.length} Dart files...\n');

    final widgets = <DetectedWidget>[];
    final imports = <String>{};

    // Parse each file to find public Widget classes
    for (final asset in dartFiles) {
      // Skip generated directory and build artifacts
      if (asset.path.contains('generated/') || 
          asset.path.contains('.dart_tool/')) {
        continue;
      }

      try {
        final content = await buildStep.readAsString(asset);
        final detectedNames = _extractWidgetClasses(content);

        if (detectedNames.isNotEmpty) {
          final relativePath = asset.path.substring(4); // Remove 'lib/' prefix
          final importUri = 'package:${asset.package}/$relativePath';
          imports.add(importUri);

          print('[PreviewGenerator] ✓ ${asset.path}');
          for (final widget in detectedNames) {
            print('[PreviewGenerator]   └─ $widget');
            widgets.add(DetectedWidget(widget, importUri));
          }
        }
      } catch (e) {
        print('[PreviewGenerator] ⚠ Error parsing ${asset.path}');
        print('[PreviewGenerator]   Error: $e');
      }
    }

    print('\n[PreviewGenerator] ─────────────────────────────────────────');
    print('[PreviewGenerator] Found ${widgets.length} previewable widgets');

    if (widgets.isNotEmpty) {
      print('[PreviewGenerator] Widgets: ${widgets.map((w) => w.className).join(', ')}');
    }

    print('[PreviewGenerator] ─────────────────────────────────────────\n');

    // Dedupe by class name across files (first file wins) and keep only
    // imports for files that actually contributed a widget. Without this,
    // widgets defined in multiple files (e.g. CanvasApp in main.dart and
    // main_integrated.dart) produce ambiguous imports in the registry.
    final seen = <String>{};
    final uniqueWidgets = <DetectedWidget>[];
    final usedImports = <String>{};
    for (final widget in widgets) {
      if (seen.add(widget.className)) {
        uniqueWidgets.add(widget);
        usedImports.add(widget.importUri);
      }
    }
    if (uniqueWidgets.length != widgets.length) {
      print('[PreviewGenerator] Deduped ${widgets.length - uniqueWidgets.length} '
          'duplicate class name(s) across files');
    }

    // Generate registry file
    final generatedCode = _generateRegistry(uniqueWidgets, usedImports);

    // Write to generated directory
    final outputAsset = AssetId(
      buildStep.inputId.package,
      'lib/generated/preview_registry.g.dart',
    );

    buildStep.writeAsString(outputAsset, generatedCode);
    print('[PreviewGenerator] ✓ Generated registry at ${outputAsset.path}\n');
  }

  /// Extract public Widget class names from Dart code
  ///
  /// Pattern matches:
  /// - class WidgetName extends StatelessWidget
  /// - class WidgetName extends StatefulWidget
  /// - class WidgetName extends Widget
  ///
  /// Skips private classes (starting with _) and classes whose constructor
  /// requires arguments (they cannot be instantiated as `const Name()`).
  static List<String> _extractWidgetClasses(String code) {
    final cleaned = _stripComments(code);
    final widgets = <String>[];

    // Regex pattern for Widget class detection
    const pattern = r'class\s+([A-Z]\w*)\s+extends\s+(StatelessWidget|StatefulWidget|Widget)\b';
    final regex = RegExp(pattern, multiLine: true);

    for (final match in regex.allMatches(cleaned)) {
      final className = match.group(1);

      // Skip private classes (starting with _)
      if (className != null && !className.startsWith('_')) {
        // Skip widgets that need constructor args — `const Name()` would not compile
        if (_hasRequiredConstructorParams(cleaned, className)) continue;
        // Avoid duplicates
        if (!widgets.contains(className)) {
          widgets.add(className);
        }
      }
    }

    return widgets;
  }

  /// Strip /* */ and // comments so doc examples are not matched as real classes.
  static String _stripComments(String code) {
    final withoutBlocks = code.replaceAll(RegExp(r'/\*[\s\S]*?\*/'), '');
    return withoutBlocks.replaceAll(RegExp(r'//[^\n]*', multiLine: true), '');
  }

  /// Detect constructors that cannot be invoked as `const Name()`:
  /// - `required` named params
  /// - any positional params (they are required in Dart)
  /// - explicit non-const factory/other constructors are out of scope (documented)
  static bool _hasRequiredConstructorParams(String code, String className) {
    final ctor = RegExp('$className\\s*\\(([^)]*)\\)').firstMatch(code);
    if (ctor == null) return false; // default constructor — safe
    final args = ctor.group(1) ?? '';
    final brace = args.indexOf('{');
    final bracket = args.indexOf('[');
    final end = brace == -1
        ? (bracket == -1 ? args.length : bracket)
        : (bracket == -1 ? brace : (brace < bracket ? brace : bracket));
    final positional = args.substring(0, end).trim();
    return positional.isNotEmpty || RegExp(r'\brequired\b').hasMatch(args);
  }

  /// Generate the complete registry file content
  static String _generateRegistry(List<DetectedWidget> widgets, Set<String> imports) {
    final buffer = StringBuffer();

    buffer.writeln('// ═════════════════════════════════════════════════════════');
    buffer.writeln('// GENERATED FILE - DO NOT EDIT');
    buffer.writeln('// Generated by Flutter Canvas Preview Registry Generator');
    buffer.writeln('// Run: flutter pub run build_runner build');
    buffer.writeln('// ═════════════════════════════════════════════════════════');
    buffer.writeln('');
    buffer.writeln('// ignore_for_file: directives_ordering');
    buffer.writeln('');
    buffer.writeln('import \'../preview/preview_registry.dart\';');
    
    // Add imports for each scanned file containing public widgets
    for (final importUri in imports) {
      buffer.writeln('import \'$importUri\';');
    }
    
    buffer.writeln('');
    buffer.writeln('/// Auto-generated preview registry initialization');
    buffer.writeln('/// Registers all public Widget classes found in lib/');
    buffer.writeln('/// Called from main() to initialize the preview system');
    buffer.writeln('void initializePreviewRegistry() {');

    if (widgets.isEmpty) {
      buffer.writeln('  // No public Widget classes found in lib/');
      buffer.writeln('  // Make sure your widgets extend StatelessWidget or StatefulWidget');
    } else {
      buffer.writeln('  // Auto-detected widgets (${widgets.length} total)');
      buffer.writeln('');

      for (int i = 0; i < widgets.length; i++) {
        final widget = widgets[i];
        final isLast = i == widgets.length - 1;

        buffer.writeln('  PreviewRegistry.register(');
        buffer.writeln('    \'${widget.className}\',');
        buffer.writeln('    (ctx) => const ${widget.className}(),'); // Use const constructor where possible
        buffer.writeln('  );');

        if (!isLast) buffer.writeln('');
      }
    }

    buffer.writeln('}');
    buffer.writeln('');
    buffer.writeln('// ═════════════════════════════════════════════════════════');
    buffer.writeln('// Registry Summary');
    buffer.writeln('// ═════════════════════════════════════════════════════════');
    buffer.writeln('// Total registered widgets: ${widgets.length}');

    if (widgets.isNotEmpty) {
      buffer.writeln('// Widgets:');
      for (int i = 0; i < widgets.length; i++) {
        final widget = widgets[i];
        final num = (i + 1).toString().padLeft(2);
        buffer.writeln('//   $num. ${widget.className}');
      }
    }

    buffer.writeln('// ═════════════════════════════════════════════════════════');

    return buffer.toString();
  }

  /// Define build extensions (which files trigger the builder)
  @override
  Map<String, List<String>> get buildExtensions => {
        // Triggers on pubspec.yaml changes
        'pubspec.yaml': [
          // Generates preview_registry.g.dart
          'lib/generated/preview_registry.g.dart',
        ],
      };
}
