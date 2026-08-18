package com.fluttercanvas.discovery.psi

import com.jetbrains.lang.dart.psi.DartMethodDeclaration
import com.fluttercanvas.preview.FrameworkType
import com.fluttercanvas.preview.WrapperRequirement

interface DependencyPatternFinder {
    val frameworkType: FrameworkType
    fun findPatterns(buildMethodText: String, buildMethod: DartMethodDeclaration): List<WrapperRequirement>

    fun findPatternMatches(
        text: String,
        patterns: List<String>,
        framework: FrameworkType,
        results: MutableList<WrapperRequirement>,
    ) {
        for (pattern in patterns) {
            var startIndex = 0
            while (true) {
                val idx = text.indexOf(pattern, startIndex)
                if (idx < 0) break

                val endIdx = text.indexOf('>', idx)
                val extracted = if (endIdx > idx) {
                    text.substring(idx, endIdx + 1)
                } else {
                    pattern
                }

                results.add(
                    WrapperRequirement(
                        framework = framework,
                        typeName = extracted,
                        description = "$framework dependency: $extracted",
                        sourceLine = idx,
                    )
                )
                startIndex = idx + 1
            }
        }
    }

    companion object {
        val PROVIDER_PATTERNS = listOf(
            "Provider.of<", "context.read<", "context.watch<",
            "Provider<", "ChangeNotifierProvider<",
        )

        val RIVERPOOD_PATTERNS = listOf(
            "ref.watch(", "ref.read(", "ref.listen(",
            "ref.notifier(", "ConsumerWidget", "ConsumerStatefulWidget",
        )

        val BLOC_PATTERNS = listOf(
            "BlocBuilder<", "BlocProvider.of<", "BlocListener<",
            "BlocConsumer<", "BlocProvider<", "BlocSelector<",
            "MultiBlocProvider", "context.watch<",
        )

        val GETIT_PATTERNS = listOf(
            "GetIt.I<", "sl<", "GetIt.instance<", "getIt<",
            "GetIt.instance.", "locator<",
        )

        val NAVIGATOR_PATTERNS = listOf(
            "Navigator.push", "Navigator.pop", "Navigator.pushNamed",
            "Navigator.pushReplacement", "Navigator.pushAndRemoveUntil",
            "context.push", "context.pop", "context.pushNamed",
            "GoRouter", "context.goRouter",
        )
    }
}
