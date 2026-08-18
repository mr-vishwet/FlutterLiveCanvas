package com.fluttercanvas.generation

import com.fluttercanvas.preview.DependencyPlan
import com.fluttercanvas.preview.FrameworkType

class NavigatorAdapterGenerator {

    fun generateNavigatorWrapper(deps: DependencyPlan): String {
        val navDeps = deps.wrappers.filter { it.framework == FrameworkType.Navigator }
        if (navDeps.isEmpty()) return ""

        val hasGoRouter = navDeps.any { it.typeName.contains("GoRouter") || it.description.contains("GoRouter") }
        val hasPush = navDeps.any { it.typeName.contains("push") || it.typeName.contains("pushNamed") }

        val navigatorSetup = if (hasGoRouter) {
            ""
        } else if (hasPush) {
            """
import 'package:flutter/material.dart';

class _PreviewNavigatorObserver extends NavigatorObserver {
  @override
  void didPush(Route route, Route? previousRoute) {}
}
""".trimIndent()
        } else {
            ""
        }

        return if (navigatorSetup.isNotBlank()) {
            """
$navigatorSetup

/// Navigator dependencies detected — preview may need route configuration.
/// Consider providing a mock NavigatorObserver or routing stub.
""".trimIndent()
        } else {
            ""
        }
    }
}
