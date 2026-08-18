package com.fluttercanvas.generation

import com.fluttercanvas.preview.DependencyPlan
import com.fluttercanvas.preview.FrameworkType
import com.fluttercanvas.preview.GeneratedMock

class RiverpodAdapterGenerator {

    fun generateRiverpodWrapper(deps: DependencyPlan, mocks: List<GeneratedMock>): String {
        val riverpodDeps = deps.wrappers.filter { it.framework == FrameworkType.Riverpod }
        if (riverpodDeps.isEmpty()) return ""

        val providerName = detectProviderName(riverpodDeps)
        val mock = findMock(mocks, riverpodDeps)

        val overrides = if (mock != null && providerName != null) {
            "\n    ${providerName}Provider.overrideWith((${providerName}Ref, ) => ${mock.mockClassName}()),"
        } else {
            ""
        }

        return """
import 'package:flutter_riverpod/flutter_riverpod.dart';

class _RiverpodPreviewScope extends ConsumerWidget {
  final Widget child;
  const _RiverpodPreviewScope({required this.child});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return child;
  }
}

Widget buildRiverpodPreview(Widget child) {
  return ProviderScope(
    overrides: [$overrides
    ],
    child: _RiverpodPreviewScope(child: child),
  );
}
""".trimIndent()
    }

    private fun detectProviderName(deps: List<com.fluttercanvas.preview.WrapperRequirement>): String? {
        for (dep in deps) {
            val name = dep.typeName
            if (name.isNotBlank() && name != "Ref" && name != "ConsumerWidget" && name != "ConsumerStatefulWidget") {
                val c = name.firstOrNull() ?: continue
                return c.uppercaseChar() + name.drop(1)
            }
        }
        return null
    }

    private fun findMock(mocks: List<GeneratedMock>, deps: List<com.fluttercanvas.preview.WrapperRequirement>): GeneratedMock? {
        for (dep in deps) {
            val match = mocks.find { dep.typeName.contains(it.className) || it.className.contains(dep.typeName) }
            if (match != null) return match
        }
        return null
    }
}
