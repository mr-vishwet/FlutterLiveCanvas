package com.fluttercanvas.generation

import com.fluttercanvas.preview.DependencyPlan
import com.fluttercanvas.preview.FrameworkType
import com.fluttercanvas.preview.GeneratedMock

class GetItAdapterGenerator {

    fun generateGetItWrapper(deps: DependencyPlan, mocks: List<GeneratedMock>): String {
        val getItDeps = deps.wrappers.filter { it.framework == FrameworkType.GetIt }
        if (getItDeps.isEmpty()) return ""

        val setupCalls = getItDeps.mapNotNull { dep ->
            val cleanType = extractTypeName(dep.typeName)
            val mock = findMock(mocks, cleanType)

            if (mock != null) {
                "  getIt.registerFactory<${mock.className}>(() => ${mock.mockClassName}());"
            } else {
                "  getIt.registerFactory<$cleanType>(() => throw UnimplementedError('Provide $cleanType for preview'));"
            }
        }

        return if (setupCalls.isNotEmpty()) {
            """
import 'package:get_it/get_it.dart';

void _setupPreviewGetIt() {
  final getIt = GetIt.instance;
${setupCalls.joinToString("\n")}
}

Widget wrapWithGetIt(Widget child) {
  _setupPreviewGetIt();
  return child;
}
""".trimIndent()
        } else {
            ""
        }
    }

    private fun extractTypeName(typeName: String): String {
        return typeName
            .removePrefix("GetIt.I<").removeSuffix(">")
            .removePrefix("sl<").removeSuffix(">")
            .removePrefix("GetIt.instance<").removeSuffix(">")
            .removePrefix("getIt<").removeSuffix(">")
            .removePrefix("locator<").removeSuffix(">")
            .trim()
            .ifEmpty { typeName }
    }

    private fun findMock(mocks: List<GeneratedMock>, typeName: String): GeneratedMock? {
        return mocks.find { typeName.contains(it.className) || it.className.contains(typeName) }
    }
}
