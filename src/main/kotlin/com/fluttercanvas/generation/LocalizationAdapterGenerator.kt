package com.fluttercanvas.generation

import com.fluttercanvas.preview.DependencyPlan
import com.fluttercanvas.preview.FrameworkType

class LocalizationAdapterGenerator {

    fun generateLocalizationWrapper(deps: DependencyPlan): String {
        val locDeps = deps.wrappers.filter { it.framework == FrameworkType.Localization }
        if (locDeps.isEmpty()) return ""

        return """
import 'package:flutter/material.dart';
import 'package:flutter_gen/gen_l10n/app_localizations.dart';

Widget _buildLocalizationScope(Widget child) {
  return MaterialApp(
    localizationsDelegates: AppLocalizations.localizationsDelegates,
    supportedLocales: AppLocalizations.supportedLocales,
    home: child,
  );
}
""".trimIndent()
    }
}
