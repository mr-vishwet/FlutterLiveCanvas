package com.fluttercanvas.preview

import com.fluttercanvas.core.Logging
import com.fluttercanvas.discovery.ThemeInfo
import com.fluttercanvas.generation.*
import java.io.File

class PreviewHarnessGenerator {

    companion object {
        const val GENERATED_DIR = ".dart_tool/plugin/.flutter_canvas"
    }

    private val mockGenerator = MockGenerator()
    private val providerAdapterGenerator = ProviderAdapterGenerator()
    private val blocAdapterGenerator = BlocAdapterGenerator()
    private val riverpodAdapterGenerator = RiverpodAdapterGenerator()
    private val getItAdapterGenerator = GetItAdapterGenerator()
    private val navigatorAdapterGenerator = NavigatorAdapterGenerator()
    private val localizationAdapterGenerator = LocalizationAdapterGenerator()
    private val listPreviewGenerator = ListPreviewGenerator()

    fun generate(plan: PreviewPlan, projectBasePath: String): GeneratedHarness {
        Logging.info("Generating preview harness for: ${plan.widgetCandidate.name}")

        val outputDir = File(projectBasePath, GENERATED_DIR)
        outputDir.mkdirs()

        val projectDeps = com.fluttercanvas.discovery.ProjectDependencies.parse(projectBasePath)

        val manifestFile = File(outputDir, "preview_manifest.json")
        manifestFile.writeText(buildManifest(plan))

        val mocks = generateMocks(plan)
        val depWrappers = generateDependencyWrappers(plan, mocks)

        val adapterFile = File(outputDir, "generated_preview_adapter.dart")
        adapterFile.writeText(buildAdapter(plan, mocks, outputDir, projectDeps.packageName))

        val mocksFile = File(outputDir, "generated_preview_mocks.dart")
        mocksFile.writeText(mocks)

        val wrappersFile = File(outputDir, "generated_preview_wrappers.dart")
        wrappersFile.writeText(depWrappers)

        val entrypointFile = File(outputDir, "generated_preview_main.dart")
        entrypointFile.writeText(buildEntrypoint(plan, mocks, depWrappers, projectBasePath))

        val testFile = File(outputDir, "generated_preview_test.dart")
        testFile.writeText(buildTestEntrypoint(plan, mocks, depWrappers, projectBasePath))

        val appShellFile = File(outputDir, "generated_preview_app_shell.dart")
        appShellFile.writeText(buildAppShell(projectDeps.hasGoRouter, plan.themeInfo))

        val listPreviews = buildListPreviews(plan)
        if (listPreviews.isNotBlank()) {
            val listPreviewFile = File(outputDir, "generated_preview_list_data.dart")
            listPreviewFile.writeText(listPreviews)
        }

        return GeneratedHarness(
            manifestPath = manifestFile.absolutePath,
            adapterPath = adapterFile.absolutePath,
            entrypointPath = entrypointFile.absolutePath,
            appShellPath = appShellFile.absolutePath,
        )
    }

    fun clean(projectBasePath: String) {
        val outputDir = File(projectBasePath, GENERATED_DIR)
        if (outputDir.exists()) {
            outputDir.deleteRecursively()
            Logging.info("Cleaned generated files at: ${outputDir.absolutePath}")
        }
    }

    private fun generateMocks(plan: PreviewPlan): String {
        val depPlan = plan.dependencyPlan ?: return ""
        return mockGenerator.generateMockFile(depPlan.wrappers)
    }

    private fun generateDependencyWrappers(plan: PreviewPlan, mocksCode: String): String {
        val depPlan = plan.dependencyPlan ?: return ""
        val generatedMocks = parseGeneratedMocks(mocksCode)

        val parts = mutableListOf<String>()

        val providerWrapper = providerAdapterGenerator.generateProviderWrapper(depPlan, generatedMocks)
        if (providerWrapper.isNotBlank()) parts.add(providerWrapper)

        val blocWrapper = blocAdapterGenerator.generateBlocWrapper(depPlan, generatedMocks)
        if (blocWrapper.isNotBlank()) parts.add(blocWrapper)

        val riverpodWrapper = riverpodAdapterGenerator.generateRiverpodWrapper(depPlan, generatedMocks)
        if (riverpodWrapper.isNotBlank()) parts.add(riverpodWrapper)

        val getItWrapper = getItAdapterGenerator.generateGetItWrapper(depPlan, generatedMocks)
        if (getItWrapper.isNotBlank()) parts.add(getItWrapper)

        val navWrapper = navigatorAdapterGenerator.generateNavigatorWrapper(depPlan)
        if (navWrapper.isNotBlank()) parts.add(navWrapper)

        val locWrapper = localizationAdapterGenerator.generateLocalizationWrapper(depPlan)
        if (locWrapper.isNotBlank()) parts.add(locWrapper)

        return parts.joinToString("\n\n")
    }

    private fun buildListPreviews(plan: PreviewPlan): String {
        if (plan.listWidgets.isEmpty() || !plan.dataMimicConfig.enabled) return ""
        return listPreviewGenerator.generateAllListPreviews(plan.listWidgets, plan.dataMimicConfig)
    }

    private fun parseGeneratedMocks(mocksCode: String): List<GeneratedMock> {
        if (mocksCode.isBlank()) return emptyList()
        val mocks = mutableListOf<GeneratedMock>()
        val classPattern = Regex("""class\s+(Mock\w+)\s+(extends|implements)\s+(\w+)""")
        for (match in classPattern.findAll(mocksCode)) {
            mocks.add(
                GeneratedMock(
                    className = match.groupValues[3],
                    mockClassName = match.groupValues[1],
                    dartCode = match.value,
                    imports = emptyList(),
                )
            )
        }
        return mocks
    }

    private fun buildManifest(plan: PreviewPlan): String {
        return """
{
  "widgetId": "${plan.id}",
  "widgetName": "${plan.widgetCandidate.name}",
  "sourcePath": "${plan.widgetCandidate.filePath}",
  "generatorVersion": "0.1.0",
  "schemaVersion": 1,
  "variantDefaults": {
    "devicePreset": "pixel_8",
    "orientation": "portrait",
    "themeMode": "light",
    "locale": "en",
    "textScale": 1.0,
    "statePreset": "default"
  },
  "dataMimic": {
    "enabled": ${plan.dataMimicConfig.enabled},
    "itemCount": ${plan.dataMimicConfig.itemCount}
  },
  "listWidgets": [
${plan.listWidgets.joinToString(",\n") { "    {\"type\": \"${it.type.name}\", \"count\": ${it.itemCount}}" }}
  ]
}
""".trimIndent()
    }

    private fun buildAdapter(plan: PreviewPlan, mocks: String, outputDir: File, projectName: String? = null): String {
        val widgetName = plan.widgetCandidate.name
        val constructorPlan = plan.constructorPlan

        val params = if (constructorPlan != null && constructorPlan.parameters.isNotEmpty()) {
            constructorPlan.parameters.joinToString(", ") { param ->
                val value = param.suggestedValue ?: SampleValueGenerator.forType(param.type, param.name) ?: "null"
                if (param.isNamed) "${param.name}: $value" else value
            }
        } else {
            plan.widgetCandidate.constructorParams.joinToString(", ") { "$it: null" }
        }

        val extraImports = mutableListOf<String>()
        if (mocks.contains("import 'package:provider/provider.dart'")) {
            extraImports.add("import 'package:provider/provider.dart';")
        }
        if (mocks.contains("import 'package:flutter_bloc/flutter_bloc.dart'")) {
            extraImports.add("import 'package:flutter_bloc/flutter_bloc.dart';")
        }
        if (mocks.contains("import 'package:flutter_riverpod/flutter_riverpod.dart'")) {
            extraImports.add("import 'package:flutter_riverpod/flutter_riverpod.dart';")
        }
        if (mocks.contains("import 'package:get_it/get_it.dart'")) {
            extraImports.add("import 'package:get_it/get_it.dart';")
        }

        val sourceImport = sourceImportUri(plan.widgetCandidate.filePath, outputDir, projectName)

        return """
// Generated by Flutter Canvas v0.1.0
import 'package:flutter/material.dart';
import '$sourceImport';
${extraImports.joinToString("\n")}

class ${widgetName}Adapter extends StatelessWidget {
  const ${widgetName}Adapter({super.key});

  @override
  Widget build(BuildContext context) {
    return $widgetName($params);
  }
}
""".trimIndent()
    }

    /** Convert source path into package: URI (if inside project lib/) or fallback to relative URI. */
    private fun sourceImportUri(sourcePath: String, outputDir: File, projectName: String? = null): String {
        val sourceFile = File(sourcePath).canonicalFile
        if (!projectName.isNullOrBlank()) {
            val projectRoot = outputDir.parentFile?.parentFile?.parentFile?.canonicalFile
                ?: outputDir.parentFile?.parentFile?.canonicalFile
            if (projectRoot != null) {
                val libDir = File(projectRoot, "lib").canonicalFile
                if (sourceFile.absolutePath.startsWith(libDir.absolutePath)) {
                    val relativePath = sourceFile.absolutePath.substring(libDir.absolutePath.length)
                        .trimStart(File.separatorChar, '/')
                        .replace(File.separatorChar, '/')
                    return "package:$projectName/$relativePath"
                }
            }
        }
        val generated = outputDir.toPath().toAbsolutePath().normalize()
        return try {
            generated.relativize(sourceFile.toPath()).toString().replace(File.separatorChar, '/')
        } catch (_: IllegalArgumentException) {
            sourceFile.toURI().toString()
        }
    }

    private fun buildEntrypoint(plan: PreviewPlan, mocks: String, depWrappers: String, projectBasePath: String): String {
        val widgetName = plan.widgetCandidate.name
        val hasDeps = depWrappers.isNotBlank()
        val frameworks = plan.dependencyPlan?.wrappers?.map { it.framework }?.toSet().orEmpty()

        val projectDeps = com.fluttercanvas.discovery.ProjectDependencies.parse(projectBasePath)

        val imports = mutableListOf(
            "import 'package:flutter/material.dart';",
            "import 'package:flutter/services.dart';",
            "import 'dart:async';",
            "import 'dart:html' as html;",
            "import 'generated_preview_adapter.dart';",
            "import 'generated_preview_app_shell.dart';",
        )
        val outputDir = File(projectBasePath, GENERATED_DIR)

        if (projectDeps.hasSharedPreferences) {
            imports.add("import 'package:shared_preferences/shared_preferences.dart';")
        }
        if (projectDeps.cacheHelperPath != null) {
            val cacheImport = sourceImportUri(projectDeps.cacheHelperPath, outputDir)
            imports.add("import '$cacheImport';")
        }
        if (projectDeps.socketHelperPath != null) {
            val socketImport = sourceImportUri(projectDeps.socketHelperPath, outputDir)
            imports.add("import '$socketImport';")
        }
        if (hasDeps) {
            imports.add("import 'generated_preview_wrappers.dart';")
        }
        if (mocks.isNotBlank()) {
            imports.add("import 'generated_preview_mocks.dart';")
        }
        if (projectDeps.hasRiverpod) {
            imports.add("import 'package:flutter_riverpod/flutter_riverpod.dart';")
        }

        val wrapperCalls = buildList {
            if (FrameworkType.Provider in frameworks) add("    preview = _buildProviderWrappers(preview);")
            if (FrameworkType.Bloc in frameworks) add("    preview = _buildBlocWrappers(preview);")
            if (FrameworkType.Riverpod in frameworks) add("    preview = buildRiverpodPreview(preview);")
            if (FrameworkType.GetIt in frameworks) add("    preview = wrapWithGetIt(preview);")
        }.joinToString("\n") + if (projectDeps.hasRiverpod && FrameworkType.Riverpod !in frameworks) {
            "\n    preview = ProviderScope(child: preview);"
        } else {
            ""
        }

        // Firebase is never really initialized in generated harnesses: under
        // flutter_test's FakeAsync zone the platform channel never responds and
        // .timeout() timers never fire, so the await hangs until the test times
        // out. Channels are mocked to return null instead; widgets that require
        // Firebase fail fast and render the _CanvasErrorView.
        val firebaseInitCode = ""

        val sharedPrefsInitCode = if (projectDeps.hasSharedPreferences) """
  try {
    SharedPreferences.setMockInitialValues({});
    await SharedPreferences.getInstance().timeout(const Duration(seconds: 10));
  } catch (_) {}
""" else ""

        val socketInitCode = ""

        // Build dynamic list of channels to mock from pubspec dependencies
        val dynamicChannels = mutableSetOf(
            "plugins.flutter.io/firebase_core",
            "plugins.flutter.io/firebase_analytics",
            "plugins.flutter.io/firebase_messaging",
            "plugins.flutter.io/firebase_auth",
            "plugins.flutter.io/cloud_firestore",
            "plugins.flutter.io/fluttertoast",
            "plugins.flutter.io/shared_preferences",
            "plugins.flutter.io/path_provider",
            "plugins.flutter.io/url_launcher",
            "notification_center"
        )
        for (dep in projectDeps.rawDependencies) {
            dynamicChannels.add("plugins.flutter.io/$dep")
            dynamicChannels.add("dev.flutter.pigeon.$dep")
            dynamicChannels.add(dep)
        }

        val channelsDartList = dynamicChannels.joinToString(",\n    ") { "'$it'" }

        val body = """
Future<void> _setupPreviewEnvironment() async {
  WidgetsFlutterBinding.ensureInitialized();

  $firebaseInitCode
  $sharedPrefsInitCode
  $socketInitCode

  // 1. Inject JS stubs for Web interop calls
  try {
    final script = html.ScriptElement()
      ..innerHtml = '''
        if (typeof window.firebase === 'undefined') {
          window.firebase = {
            initializeApp: function() { return this; },
            analytics: function() { return { logEvent: function(){}, logScreenView: function(){}, setCurrentScreen: function(){} }; },
            auth: function() { return {}; },
            messaging: function() { return {}; },
            firestore: function() { return {}; }
          };
        }
        if (typeof window.dataLayer === 'undefined') {
          window.dataLayer = [];
        }
      ''';
    html.document.head?.append(script);
  } catch (_) {}

  // 2. Intercept MethodChannels tailored specifically to pubspec.yaml dependencies
  final mockChannels = [
    $channelsDartList
  ];

  for (final channelName in mockChannels) {
    try {
      MethodChannel(channelName).setMethodCallHandler((MethodCall call) async {
        return null;
      });
    } catch (_) {}
  }
}

void main() {
  runZonedGuarded(() async {
    await _setupPreviewEnvironment();
    runApp(const FlutterCanvasPreviewApp());
  }, (Object error, StackTrace stack) {
    debugPrint("🛡️ [Flutter Canvas Async Interceptor]: ${'$'}error");
  });
}

class FlutterCanvasPreviewApp extends StatelessWidget {
  const FlutterCanvasPreviewApp({super.key});

  @override
  Widget build(BuildContext context) {
    ${if (hasDeps || projectDeps.hasRiverpod) """
    Widget preview = const ${widgetName}Adapter();
$wrapperCalls
    return FlutterCanvasAppShell(
      child: preview,
    );
""" else """
    return const FlutterCanvasAppShell(
      child: ${widgetName}Adapter(),
    );
"""}
  }
}
""".trimIndent()

        return """
// Generated by Flutter Canvas v0.1.0
${imports.joinToString("\n")}

$body
""".trimIndent()
    }

    private fun buildTestEntrypoint(plan: PreviewPlan, mocks: String, depWrappers: String, projectBasePath: String): String {
        val widgetName = plan.widgetCandidate.name
        val hasDeps = depWrappers.isNotBlank()
        val frameworks = plan.dependencyPlan?.wrappers?.map { it.framework }?.toSet().orEmpty()

        val projectDeps = com.fluttercanvas.discovery.ProjectDependencies.parse(projectBasePath)
        val outputDir = File(projectBasePath, GENERATED_DIR)

        val imports = mutableListOf(
            "import 'package:flutter/material.dart';",
            "import 'package:flutter/rendering.dart';",
            "import 'package:flutter/services.dart';",
            "import 'package:flutter_test/flutter_test.dart';",
            "import 'dart:async';",
            "import 'dart:ui' as ui;",
            "import 'dart:io';",
            "import 'generated_preview_adapter.dart';",
            "import 'generated_preview_app_shell.dart';",
        )

        if (projectDeps.hasSharedPreferences) {
            imports.add("import 'package:shared_preferences/shared_preferences.dart';")
        }
        if (projectDeps.cacheHelperPath != null) {
            val cacheImport = sourceImportUri(projectDeps.cacheHelperPath, outputDir)
            imports.add("import '$cacheImport';")
        }
        if (projectDeps.socketHelperPath != null) {
            val socketImport = sourceImportUri(projectDeps.socketHelperPath, outputDir)
            imports.add("import '$socketImport';")
        }
        if (hasDeps) {
            imports.add("import 'generated_preview_wrappers.dart';")
        }
        if (mocks.isNotBlank()) {
            imports.add("import 'generated_preview_mocks.dart';")
        }
        if (projectDeps.hasRiverpod) {
            imports.add("import 'package:flutter_riverpod/flutter_riverpod.dart';")
        }

        val wrapperCalls = buildList {
            if (FrameworkType.Provider in frameworks) add("    preview = _buildProviderWrappers(preview);")
            if (FrameworkType.Bloc in frameworks) add("    preview = _buildBlocWrappers(preview);")
            if (FrameworkType.Riverpod in frameworks) add("    preview = buildRiverpodPreview(preview);")
            if (FrameworkType.GetIt in frameworks) add("    preview = wrapWithGetIt(preview);")
        }.joinToString("\n") + if (projectDeps.hasRiverpod && FrameworkType.Riverpod !in frameworks) {
            "\n    preview = ProviderScope(child: preview);"
        } else {
            ""
        }

        // Firebase is never really initialized in generated harnesses: under
        // flutter_test's FakeAsync zone the platform channel never responds and
        // .timeout() timers never fire, so the await hangs until the test times
        // out. Channels are mocked to return null instead; widgets that require
        // Firebase fail fast and render the _CanvasErrorView.
        val firebaseInitCode = ""

        val sharedPrefsInitCode = if (projectDeps.hasSharedPreferences) """
  try {
    SharedPreferences.setMockInitialValues({});
    await SharedPreferences.getInstance().timeout(const Duration(seconds: 10));
  } catch (_) {}
""" else ""

        val socketInitCode = ""

        val dynamicChannels = mutableSetOf(
            "plugins.flutter.io/firebase_core",
            "plugins.flutter.io/firebase_analytics",
            "plugins.flutter.io/firebase_messaging",
            "plugins.flutter.io/firebase_auth",
            "plugins.flutter.io/cloud_firestore",
            "plugins.flutter.io/fluttertoast",
            "plugins.flutter.io/shared_preferences",
            "plugins.flutter.io/path_provider",
            "plugins.flutter.io/url_launcher",
            "notification_center"
        )
        for (dep in projectDeps.rawDependencies) {
            dynamicChannels.add("plugins.flutter.io/$dep")
            dynamicChannels.add("dev.flutter.pigeon.$dep")
            dynamicChannels.add(dep)
        }

        val channelsDartList = dynamicChannels.joinToString(",\n    ") { "'$it'" }

        return """
// Generated by Flutter Canvas v0.1.0 (Headless Native Engine Test Harness)
${imports.joinToString("\n")}

Future<void> _setupTestPreviewEnvironment() async {
  TestWidgetsFlutterBinding.ensureInitialized();

  // 1. Mock platform channels FIRST — any real await below would otherwise
  //    hit an unanswered platform message and hang the test forever.
  final mockChannels = [
    $channelsDartList
  ];

  for (final channelName in mockChannels) {
    try {
      TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger.setMockMethodCallHandler(
        MethodChannel(channelName),
        (MethodCall call) async => null,
      );
    } catch (_) {}
  }

  // 2. Real async platform work AFTER mocking, each with a hard timeout.
  $firebaseInitCode
  $sharedPrefsInitCode
}

void main() {
  testWidgets(
    'Flutter Canvas Instant Render',
    timeout: const Timeout(Duration(seconds: 45)),
    (WidgetTester tester) async {
      tester.view.physicalSize = const Size(1080, 2400);
      tester.view.devicePixelRatio = 2.0;
      addTearDown(tester.view.resetPhysicalSize);
      addTearDown(tester.view.resetDevicePixelRatio);

      // Sandbox widgets may misbehave (missing services, provider writes
      // during build). Log instead of failing the harness — the rendered
      // error card communicates the problem visually.
      final oldErrorHandler = FlutterError.onError;
      FlutterError.onError = (FlutterErrorDetails details) {
        debugPrint("🛡️ [Flutter Canvas Sandbox]: ${'$'}{details.exceptionAsString()}");
      };
      addTearDown(() => FlutterError.onError = oldErrorHandler);

      await _setupTestPreviewEnvironment();

      final GlobalKey boundaryKey = GlobalKey();

      // Real-async context: initState chains (provider writes, sockets,
      // firebase reads) complete on real boundaries. Under FakeAsync they
      // hang or throw "Tried to modify a provider while building". The
      // guarded zone swallows uncaught async errors from the app's own
      // initState chains (e.g. missing SharedPreferences bootstrap).
      await tester.runAsync(() async {
        await runZonedGuarded<Future<void>>(() async {
    ${if (hasDeps || projectDeps.hasRiverpod) """
    Widget preview = const ${widgetName}Adapter();
$wrapperCalls
    final rootApp = RepaintBoundary(
      key: boundaryKey,
      child: FlutterCanvasAppShell(child: preview),
    );
    await tester.pumpWidget(rootApp);
""" else """
    final rootApp = RepaintBoundary(
      key: boundaryKey,
      child: const FlutterCanvasAppShell(child: ${widgetName}Adapter()),
    );
    await tester.pumpWidget(rootApp);
"""}

          // Let async init chains settle before capturing.
          await Future<void>.delayed(const Duration(milliseconds: 500));

          try {
            final RenderRepaintBoundary boundary = boundaryKey.currentContext!.findRenderObject() as RenderRepaintBoundary;
            final ui.Image image = await boundary.toImage(pixelRatio: 2.0);
            final byteData = await image.toByteData(format: ui.ImageByteFormat.png);

            if (byteData != null) {
              final outputFile = File('.dart_tool/plugin/.flutter_canvas/preview_frame.png');
              await outputFile.parent.create(recursive: true);
              await outputFile.writeAsBytes(byteData.buffer.asUint8List());
              debugPrint("📸 [Flutter Canvas]: Instant frame captured cleanly");
            }
          } catch (err) {
            debugPrint("📸 [Flutter Canvas Error]: ${'$'}err");
          }
        }, (Object error, StackTrace st) {
          debugPrint("🛡️ [Flutter Canvas Sandbox]: ${'$'}error");
        });
      });
    },
  );
}
""".trimIndent()
    }

    private fun buildAppShell(hasGoRouter: Boolean = false, themeInfo: ThemeInfo? = null): String {
        val routerImport = if (hasGoRouter) "import 'package:go_router/go_router.dart';" else ""

        // Build theme from extracted user theme data
        val brightness = if (themeInfo?.brightness == "Brightness.dark") "Brightness.dark" else "Brightness.light"
        val scaffoldBgColor = if (themeInfo?.brightness == "Brightness.dark") "Color(0xFF1E1E1E)" else "Colors.white"
        val fontFamily = themeInfo?.fontFamily
        val useMaterial3 = themeInfo?.useMaterial3 ?: true

        val themeParams = buildString {
            append("      theme: ThemeData(\n")
            append("        brightness: $brightness,\n")
            if (fontFamily != null) {
                append("        fontFamily: '$fontFamily',\n")
            }
            append("        useMaterial3: $useMaterial3,\n")
            append("        scaffoldBackgroundColor: const $scaffoldBgColor,\n")
            append("      ),\n")
        }

        return """
// Generated by Flutter Canvas v0.1.0
import 'package:flutter/material.dart';
$routerImport

class FlutterCanvasAppShell extends StatefulWidget {
  final Widget child;

  const FlutterCanvasAppShell({required this.child, super.key});

  @override
  State<FlutterCanvasAppShell> createState() => _FlutterCanvasAppShellState();
}

class _FlutterCanvasAppShellState extends State<FlutterCanvasAppShell> {
${if (hasGoRouter) """
  late final GoRouter _previewRouter = GoRouter(
    initialLocation: '/',
    routes: [
      GoRoute(
        path: '/',
        builder: (context, state) => Scaffold(
          backgroundColor: const $scaffoldBgColor,
          body: widget.child,
        ),
      ),
      GoRoute(
        path: '/:location(.*)',
        builder: (context, state) => Scaffold(
          backgroundColor: const $scaffoldBgColor,
          body: widget.child,
        ),
      ),
    ],
  );
""" else ""}

  @override
  void initState() {
    super.initState();
    ErrorWidget.builder = (FlutterErrorDetails details) {
      return _CanvasErrorView(details: details, isDark: $brightness == Brightness.dark);
    };
  }

  @override
  Widget build(BuildContext context) {
${if (hasGoRouter) """
    return MaterialApp.router(
      routerConfig: _previewRouter,
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        brightness: $brightness,
        ${if (fontFamily != null) "fontFamily: '$fontFamily'," else ""}
        useMaterial3: $useMaterial3,
        scaffoldBackgroundColor: const $scaffoldBgColor,
      ),
    );
""" else """
    return MaterialApp(
      debugShowCheckedModeBanner: false,
$themeParams
      home: Scaffold(
        backgroundColor: const $scaffoldBgColor,
        body: widget.child,
      ),
    );
"""}
  }
}

class _CanvasErrorView extends StatelessWidget {
  final FlutterErrorDetails details;
  final bool isDark;

  const _CanvasErrorView({required this.details, this.isDark = true});

  @override
  Widget build(BuildContext context) {
    String exceptionStr;
    try {
      exceptionStr = details.exception.toString();
    } catch (_) {
      exceptionStr = "Native service uninitialized in preview sandbox";
    }
    final isFirebase = exceptionStr.contains("Firebase") || exceptionStr.contains("JavaScriptObject");
    final isSocket = exceptionStr.contains("Socket") || exceptionStr.contains("socket");

    final bgColor = isDark ? const Color(0xFF1E1E1E) : Colors.white;
    final textColor = isDark ? Colors.white : Colors.black87;
    final subTextColor = isDark ? Colors.white70 : Colors.black54;
    final codeBgColor = isDark ? const Color(0xFF2D2D2D) : const Color(0xFFF5F5F5);

    return Container(
      color: bgColor,
      padding: const EdgeInsets.all(24),
      child: Center(
        child: SingleChildScrollView(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Icon(Icons.warning_amber_rounded, color: Colors.orangeAccent, size: 52),
              const SizedBox(height: 14),
              Text(
                "Runtime Preview Exception",
                style: TextStyle(
                  color: textColor,
                  fontSize: 17,
                  fontWeight: FontWeight.bold,
                  decoration: TextDecoration.none,
                ),
              ),
              const SizedBox(height: 8),
              Text(
                isFirebase
                    ? "Firebase is uninitialized in the Web preview runtime."
                    : (isSocket
                        ? "Socket service uninitialized or disconnected in preview runtime."
                        : "An exception occurred while building or running this widget."),
                textAlign: TextAlign.center,
                style: TextStyle(
                  color: subTextColor,
                  fontSize: 13,
                  decoration: TextDecoration.none,
                ),
              ),
              const SizedBox(height: 16),
              Container(
                width: double.infinity,
                padding: const EdgeInsets.all(12),
                decoration: BoxDecoration(
                  color: codeBgColor,
                  borderRadius: BorderRadius.circular(8),
                  border: Border.all(color: Colors.redAccent.withOpacity(0.4)),
                ),
                child: SelectableText(
                  exceptionStr,
                  style: TextStyle(
                    color: Colors.redAccent,
                    fontFamily: 'monospace',
                    fontSize: 12,
                  ),
                ),
              ),
              if (isFirebase || isSocket) ...[
                const SizedBox(height: 14),
                Container(
                  width: double.infinity,
                  padding: const EdgeInsets.all(12),
                  decoration: BoxDecoration(
                    color: isDark ? const Color(0xFF1E2838) : const Color(0xFFE3F2FD),
                    borderRadius: BorderRadius.circular(8),
                    border: Border.all(color: Colors.blueAccent.withOpacity(0.3)),
                  ),
                  child: Text(
                    isFirebase
                        ? "💡 Tip: Calls to Firebase / Analytics inside initState() can be guarded or mocked for isolated widget previewing."
                        : "💡 Tip: Socket initialized with mock fallback for isolated widget preview.",
                    style: TextStyle(color: isDark ? Colors.lightBlueAccent : Colors.blue, fontSize: 12, decoration: TextDecoration.none),
                  ),
                ),
              ],
            ],
          ),
        ),
      ),
    );
  }
}
""".trimIndent()
    }
}
