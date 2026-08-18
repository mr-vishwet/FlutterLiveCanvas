package com.fluttercanvas.preview

import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.process.OSProcessHandler
import com.intellij.execution.process.ProcessEvent
import com.intellij.execution.process.ProcessListener
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Key
import com.intellij.util.Alarm
import com.fluttercanvas.core.Logging
import com.fluttercanvas.plugin.FlutterCanvasProjectService
import java.io.File

enum class RuntimeStatus {
    Stopped,
    Starting,
    Compiling,
    Running,
    Rebuilding,
    Error,
    HistoryLoading,
}

class PreviewRuntimeManager(private val project: Project) {

    var status: RuntimeStatus = RuntimeStatus.Stopped
        private set

    private var processHandler: OSProcessHandler? = null
    // The web server owns this port. Do not start an IPC listener on it.
    private var runtimePort: Int = 8765
    private var lastSourceFingerprint: String? = null
    private var currentPlan: PreviewPlan? = null
    
    private val logListeners = mutableListOf<(String) -> Unit>()
    
    fun addLogListener(listener: (String) -> Unit) {
        logListeners.add(listener)
    }

    private fun broadcastLog(text: String) {
        logListeners.forEach { it(text) }
    }

    private val changeClassifier = ChangeClassifier()
    private val reloadAlarm = Alarm(Alarm.ThreadToUse.POOLED_THREAD, project)
    private val bridge: PreviewBridge
        get() = FlutterCanvasProjectService.getInstance(project).previewBridge

    fun ensureRuntime(): Boolean {
        return when (status) {
            RuntimeStatus.Running -> {
                Logging.info("Runtime already running on port $runtimePort")
                true
            }
            RuntimeStatus.Starting, RuntimeStatus.Compiling, RuntimeStatus.Rebuilding -> {
                Logging.warn("Runtime is busy, waiting...")
                false
            }
            RuntimeStatus.Stopped, RuntimeStatus.Error -> startRuntime()
            RuntimeStatus.HistoryLoading -> {
                Logging.info("Runtime in history loading state")
                true
            }
        }
    }

    fun startPreview(plan: PreviewPlan): Boolean {
        if (status != RuntimeStatus.Stopped && status != RuntimeStatus.Error) {
            disposeRuntime()
        }
        currentPlan = plan
        Logging.info("Starting native headless preview for: ${plan.widgetCandidate.name}")

        val basePath = project.basePath ?: return failStart("No project base path")

        val generator = PreviewHarnessGenerator()
        generator.generate(plan, basePath)
        return startRuntime(target = "${PreviewHarnessGenerator.GENERATED_DIR}/generated_preview_test.dart")
    }

    fun handleFileChange(oldContent: String, newContent: String): Boolean {
        val classification = changeClassifier.classifyByStrings(oldContent, newContent)

        return when (classification.kind) {
            ChangeKind.Irrelevant -> {
                Logging.debug("File change ignored (irrelevant)")
                true
            }
            ChangeKind.UiOnly -> {
                Logging.info("UI change — native instant render")
                status = RuntimeStatus.Compiling
                hotReload()
            }
            ChangeKind.Structural -> {
                Logging.info("Structural change — native instant render")
                status = RuntimeStatus.Rebuilding
                rebuild()
            }
            ChangeKind.Unknown -> {
                Logging.warn("Unknown change — native instant render")
                rebuild()
            }
        }
    }

    fun handleHistoryNavigation(plan: PreviewPlan) {
        status = RuntimeStatus.HistoryLoading
        Logging.info("Navigating to history: ${plan.widgetCandidate.name}")
        disposeRuntime()
        startPreview(plan)
    }

    private fun startRuntime(target: String = ".dart_tool/plugin/.flutter_canvas/generated_preview_test.dart"): Boolean {
        status = RuntimeStatus.Compiling
        Logging.info("Starting native headless engine for project: ${project.name}")

        val basePath = project.basePath ?: return failStart("No project base path")

        val runCommand = GeneralCommandLine(
            "flutter", "test", "--no-pub",
            target,
        ).withWorkDirectory(basePath)
        broadcastLog(runCommand.commandLineString)

        return try {
            processHandler = OSProcessHandler(runCommand)

            processHandler?.addProcessListener(object : ProcessListener {
                override fun processTerminated(event: ProcessEvent) {
                    val msg = "Flutter engine finished: exit code=${event.exitCode}"
                    Logging.info(msg)
                    broadcastLog(msg)
                    
                    if (event.exitCode == 0) {
                        status = RuntimeStatus.Running
                    } else {
                        status = RuntimeStatus.Error
                    }
                }

                override fun processNotStarted() {
                    val msg = "Flutter engine failed to start"
                    Logging.warn(msg)
                    broadcastLog(msg)
                    status = RuntimeStatus.Error
                }

                override fun onTextAvailable(event: ProcessEvent, outputType: Key<*>) {
                    val text = event.text
                    broadcastLog(text.trimEnd())
                    
                    if (text.contains("Instant frame captured") || text.contains("All tests passed")) {
                        status = RuntimeStatus.Running
                    }
                    if (text.contains("Error:") || text.contains("error:")) {
                        Logging.warn("Flutter Engine: ${text.trim()}")
                    }
                }
            })

            processHandler?.startNotify()
            Logging.info("Flutter native engine started, rendering frame...")
            true
        } catch (e: Exception) {
            failStart("Failed to start native engine: ${e.message}", e)
        }
    }

    fun hotReload(): Boolean {
        Logging.info("Triggering instant native re-render")
        val basePath = project.basePath ?: return false
        return startRuntime(target = "${PreviewHarnessGenerator.GENERATED_DIR}/generated_preview_test.dart")
    }

    fun hotRestart(): Boolean {
        return hotReload()
    }

    fun rebuild(): Boolean {
        Logging.info("Triggering full rebuild")
        disposeRuntime()
        currentPlan?.let {
            return startPreview(it)
        }
        return ensureRuntime()
    }

    fun disposeRuntime() {
        Logging.info("Disposing runtime")
        bridge.disconnect()
        try {
            processHandler?.destroyProcess()
            processHandler?.waitFor(5000)
            // Force-kill if still alive
            if (processHandler?.isProcessTerminated == false) {
                Logging.warn("Force-killing Flutter process")
                processHandler?.process?.destroyForcibly()
            }
        } catch (e: Exception) {
            Logging.warn("Error disposing runtime: ${e.message}")
        }
        processHandler = null
        reloadAlarm.cancelAllRequests()
        // Also kill anything still holding the port
        killProcessOnPort(runtimePort)
        status = RuntimeStatus.Stopped
    }

    private fun killProcessOnPort(port: Int) {
        try {
            val pb = ProcessBuilder("lsof", "-ti", ":$port")
            pb.redirectErrorStream(true)
            val proc = pb.start()
            val pids = proc.inputStream.bufferedReader().readText().trim()
            proc.waitFor()
            if (pids.isNotBlank()) {
                for (pid in pids.lines().filter { it.isNotBlank() }) {
                    Logging.info("Killing stale process $pid on port $port")
                    broadcastLog("Killing stale process $pid on port $port")
                    ProcessBuilder("kill", "-9", pid).start().waitFor()
                }
                // Give OS a moment to release the port
                Thread.sleep(500)
            }
        } catch (e: Exception) {
            Logging.warn("Failed to kill process on port $port: ${e.message}")
        }
    }

    private fun findFreePort(preferred: Int): Int {
        return try {
            val socket = java.net.ServerSocket(preferred)
            socket.close()
            preferred
        } catch (_: Exception) {
            try {
                val socket = java.net.ServerSocket(0)
                val port = socket.localPort
                socket.close()
                Logging.info("Port $preferred occupied, using $port instead")
                broadcastLog("Port $preferred occupied, using $port instead")
                port
            } catch (e: Exception) {
                Logging.warn("Could not find free port: ${e.message}")
                preferred
            }
        }
    }

    fun getRuntimeUrl(): String {
        return "http://localhost:$runtimePort"
    }

    fun getRuntimePort(): Int = runtimePort

    fun startMultiScreenPreview(plan: PreviewPlan): Boolean {
        return startPreview(plan)
    }

    fun requestHotReload() {
        if (status != RuntimeStatus.Running) return
        reloadAlarm.cancelAllRequests()
        reloadAlarm.addRequest({ hotReload() }, 350)
    }

    private fun sendCommandToDaemon(command: String) {
        bridge.sendCommand(command)
        Logging.debug("Sent daemon command: $command")
    }

    private fun sendFlutterCommand(command: String) {
        try {
            val input = processHandler?.processInput ?: return
            input.write("$command\n".toByteArray())
            input.flush()
            Logging.debug("Sent Flutter command: $command")
        } catch (e: Exception) {
            Logging.warn("Unable to send Flutter command '$command': ${e.message}")
        }
    }

    private fun failStart(reason: String, e: Exception? = null): Boolean {
        Logging.error(reason, e)
        status = RuntimeStatus.Error
        return false
    }

    private fun buildGeneratedEntrypoint(plan: PreviewPlan): String {
        val widgetName = plan.widgetCandidate.name
        val hasDeps = plan.dependencyPlan != null

        val imports = mutableListOf(
            "import 'package:flutter/material.dart';",
            "import 'generated_preview_adapter.dart';",
            "import 'generated_preview_app_shell.dart';",
        )
        if (hasDeps) {
            imports.add("import 'generated_preview_wrappers.dart';")
        }

        return """
// Auto-generated by Flutter Canvas — do not edit
${imports.joinToString("\n")}

void main() {
  runApp(const FlutterCanvasPreviewApp());
}

class FlutterCanvasPreviewApp extends StatelessWidget {
  const FlutterCanvasPreviewApp({super.key});

  @override
  Widget build(BuildContext context) {
    Widget preview = const ${widgetName}Adapter();
${if (hasDeps) """
    preview = _buildProviderWrappers(preview);
    preview = _buildBlocWrappers(preview);
    preview = buildRiverpodPreview(preview);
    preview = wrapWithGetIt(preview);
""" else ""}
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
      home: Scaffold(
        body: Center(
          child: preview,
        ),
      ),
    );
  }
}
""".trimIndent()
    }

    private fun buildMultiScreenEntrypoint(plan: PreviewPlan): String {
        val widgetName = plan.widgetCandidate.name
        val hasDeps = plan.dependencyPlan != null

        val imports = mutableListOf(
            "import 'package:flutter/material.dart';",
            "import 'generated_preview_adapter.dart';",
        )
        if (hasDeps) {
            imports.add("import 'generated_preview_wrappers.dart';")
        }

        return """
// Auto-generated by Flutter Canvas — Multi-Screen Overview
${imports.joinToString("\n")}

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const FlutterCanvasMultiScreenApp());
}

class FlutterCanvasMultiScreenApp extends StatelessWidget {
  const FlutterCanvasMultiScreenApp({super.key});

  @override
  Widget build(BuildContext context) {
    return MaterialApp(
      debugShowCheckedModeBanner: false,
      theme: ThemeData(
        colorSchemeSeed: Colors.blue,
        brightness: Brightness.light,
        useMaterial3: true,
      ),
      home: Scaffold(
        backgroundColor: Colors.grey.shade200,
        body: SafeArea(
          child: MultiScreenGrid(
            child: const ${widgetName}Adapter(),
          ),
        ),
      ),
    );
  }
}

class MultiScreenGrid extends StatelessWidget {
  final Widget child;

  const MultiScreenGrid({required this.child, super.key});

  @override
  Widget build(BuildContext context) {
    final devices = [
      _DeviceConfig('Pixel 8', 412, 915, 2.625),
      _DeviceConfig('iPhone 15', 393, 852, 3.0),
      _DeviceConfig('Samsung S24', 360, 780, 3.0),
      _DeviceConfig('iPad Mini', 744, 1133, 2.0),
      _DeviceConfig('Desktop', 1440, 900, 1.0),
      _DeviceConfig('Pixel Fold', 673, 841, 2.5),
    ];

    return LayoutBuilder(
      builder: (context, constraints) {
        final columns = constraints.maxWidth > 1200 ? 3 : (constraints.maxWidth > 800 ? 2 : 2);
        final tileWidth = (constraints.maxWidth - (columns + 1) * 8) / columns;
        final tileHeight = tileWidth * 1.8;

        return SingleChildScrollView(
          child: Wrap(
            spacing: 8,
            runSpacing: 8,
            children: devices.map((device) {
              final scale = tileWidth / device.width;
              return SizedBox(
                width: tileWidth,
                height: tileHeight + 24,
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
                      decoration: BoxDecoration(
                        color: Colors.grey.shade800,
                        borderRadius: const BorderRadius.vertical(top: Radius.circular(4)),
                      ),
                      child: Row(
                        children: [
                          Text(
                            ${'$'}{device.name},
                            style: const TextStyle(color: Colors.white70, fontSize: 9),
                          ),
                          const Spacer(),
                          Text(
                            ${'$'}{device.width.toInt()}x${'$'}{device.height.toInt()},
                            style: const TextStyle(color: Colors.white38, fontSize: 8),
                          ),
                        ],
                      ),
                    ),
                    Expanded(
                      child: Container(
                        decoration: BoxDecoration(
                          border: Border.all(color: Colors.grey.shade400),
                          borderRadius: const BorderRadius.vertical(bottom: Radius.circular(4)),
                        ),
                        child: ClipRRect(
                          borderRadius: const BorderRadius.vertical(bottom: Radius.circular(4)),
                          child: FittedBox(
                            fit: BoxFit.contain,
                            child: SizedBox(
                              width: device.width.toDouble(),
                              height: device.height.toDouble(),
                              child: MediaQuery(
                                data: MediaQueryData(
                                  size: Size(device.width.toDouble(), device.height.toDouble()),
                                  devicePixelRatio: device.dpr,
                                ),
                                child: Directionality(
                                  textDirection: TextDirection.ltr,
                                  child: child,
                                ),
                              ),
                            ),
                          ),
                        ),
                      ),
                    ),
                  ],
                ),
              );
            }).toList(),
          ),
        );
      },
    );
  }
}

class _DeviceConfig {
  final String name;
  final int width;
  final int height;
  final double dpr;

  const _DeviceConfig(this.name, this.width, this.height, this.dpr);
}
""".trimIndent()
    }
}
