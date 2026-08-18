package com.fluttercanvas.generation

import com.fluttercanvas.preview.GeneratedMock
import com.fluttercanvas.preview.WrapperRequirement
import com.fluttercanvas.preview.FrameworkType
import com.fluttercanvas.preview.DependencyPlan

class ProviderAdapterGenerator {

    fun generateProviderWrapper(deps: DependencyPlan, mocks: List<GeneratedMock>): String {
        val providerDeps = deps.wrappers.filter { it.framework == FrameworkType.Provider }
        if (providerDeps.isEmpty()) return ""

        val mockProviders = providerDeps.mapNotNull { dep ->
            val cleanType = extractTypeName(dep.typeName)
            val mock = findMockForType(mocks, cleanType) ?: findMockForType(mocks, dep.typeName)

            if (mock != null) {
                """
        Provider<${mock.className}>.value(
          value: ${mock.mockClassName}(),
        ),""".trimIndent()
            } else {
                """
        Provider<$cleanType>.value(
          value: /* provide $cleanType */ null as $cleanType,
        ),""".trimIndent()
            }
        }

        return if (mockProviders.isNotEmpty()) {
            """
import 'package:provider/provider.dart';

Widget _buildProviderWrappers(Widget child) {
  return MultiProvider(
    providers: [${mockProviders.joinToString("\n")}
    ],
    child: child,
  );
}
""".trimIndent()
        } else {
            ""
        }
    }

    fun generateRiverpodWrapper(deps: DependencyPlan, mocks: List<GeneratedMock>): String {
        val riverpodDeps = deps.wrappers.filter { it.framework == FrameworkType.Riverpod }
        if (riverpodDeps.isEmpty()) return ""

        val overrides = riverpodDeps.mapNotNull { dep ->
            val providerName = extractRiverpodProviderName(dep)
            if (providerName != null) {
                "    $providerName.overrideWith((${providerName}Ref) => /* provide mock */),"
            } else {
                null
            }
        }

        return """
import 'package:flutter_riverpod/flutter_riverpod.dart';

Widget _buildRiverpodScope(Widget child) {
  return ProviderScope(
    overrides: [${if (overrides.isNotEmpty()) "\n${overrides.joinToString("\n")}\n  " else ""}
    ],
    child: child,
  );
}
""".trimIndent()
    }

    fun generateGetItWrapper(deps: DependencyPlan, mocks: List<GeneratedMock>): String {
        val getItDeps = deps.wrappers.filter { it.framework == FrameworkType.GetIt }
        if (getItDeps.isEmpty()) return ""

        val setupCalls = getItDeps.mapNotNull { dep ->
            val cleanType = extractTypeName(dep.typeName)
            val mock = findMockForType(mocks, cleanType) ?: findMockForType(mocks, dep.typeName)
            if (mock != null) {
                "  getIt.registerFactory<${mock.className}>(() => ${mock.mockClassName}());"
            } else {
                "  getIt.registerFactory<$cleanType>(() => throw UnimplementedError('provide $cleanType'));"
            }
        }

        return if (setupCalls.isNotEmpty()) {
            """
import 'package:get_it/get_it.dart';

void _setupPreviewGetIt() {
  final getIt = GetIt.instance;
${setupCalls.joinToString("\n")}
}
""".trimIndent()
        } else {
            ""
        }
    }

    private fun extractTypeName(typeName: String): String {
        return typeName
            .removePrefix("Provider<").removeSuffix(">")
            .removePrefix("context.read<").removeSuffix(">")
            .removePrefix("context.watch<").removeSuffix(">")
            .removePrefix("ChangeNotifierProvider<").removeSuffix(">")
            .removePrefix("GetIt.I<").removeSuffix(">")
            .removePrefix("sl<").removeSuffix(">")
            .trim()
            .ifEmpty { typeName }
    }

    private fun extractRiverpodProviderName(dep: WrapperRequirement): String? {
        val source = dep.typeName
        if (source.isBlank() || source == "Ref" || source == "ConsumerWidget") return null
        val c = source.firstOrNull() ?: return null
        return c.uppercaseChar() + source.drop(1) + "Provider"
    }

    private fun findMockForType(mocks: List<GeneratedMock>, typeName: String): GeneratedMock? {
        return mocks.find { it.className == typeName || typeName.contains(it.className) }
    }
}
