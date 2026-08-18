package com.fluttercanvas.generation

import com.fluttercanvas.preview.DependencyPlan
import com.fluttercanvas.preview.FrameworkType
import com.fluttercanvas.preview.GeneratedMock

class BlocAdapterGenerator {

    fun generateBlocWrapper(deps: DependencyPlan, mocks: List<GeneratedMock>): String {
        val blocDeps = deps.wrappers.filter { it.framework == FrameworkType.Bloc }
        if (blocDeps.isEmpty()) return ""

        val blocProviders = blocDeps.mapNotNull { dep ->
            val blocType = extractBlocType(dep.typeName)
            if (blocType == null || blocType == "MultiBlocProvider") return@mapNotNull null

            val stateType = "${blocType}State"
            val mock = findMockForType(mocks, blocType)

            if (mock != null) {
                """
        BlocProvider<$blocType>(
          create: (_) {
            final bloc = ${mock.mockClassName}();
            bloc.initialize();
            return bloc;
          },
        ),""".trimIndent()
            } else {
                """
        BlocProvider<$blocType>(
          create: (_) => throw UnimplementedError('Provide $blocType'),
        ),""".trimIndent()
            }
        }

        return if (blocProviders.isNotEmpty()) {
            """
import 'package:flutter_bloc/flutter_bloc.dart';

Widget _buildBlocWrappers(Widget child) {
  return MultiBlocProvider(
    providers: [${blocProviders.joinToString("\n")}
    ],
    child: child,
  );
}
""".trimIndent()
        } else {
            ""
        }
    }

    private fun extractBlocType(typeName: String): String? {
        val candidates = listOf("BlocProvider<", "BlocBuilder<", "BlocListener<", "BlocConsumer<", "BlocSelector<", "context.read<", "context.watch<")
        for (candidate in candidates) {
            if (typeName.startsWith(candidate)) {
                val inner = typeName.removePrefix(candidate)
                return inner.substringBefore(",").substringBefore(">").trim().ifEmpty { null }
            }
        }
        if (typeName.contains("<") && typeName.contains(">")) {
            return typeName.substringAfter("<").substringBefore(",").substringBefore(">").trim()
        }
        return typeName.takeIf { it.isNotBlank() }
    }

    private fun findMockForType(mocks: List<GeneratedMock>, typeName: String): GeneratedMock? {
        return mocks.find { typeName.contains(it.className) || it.className.contains(typeName) }
    }
}
