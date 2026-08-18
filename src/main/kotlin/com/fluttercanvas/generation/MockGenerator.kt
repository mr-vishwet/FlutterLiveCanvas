package com.fluttercanvas.generation

import com.fluttercanvas.preview.FrameworkType
import com.fluttercanvas.preview.GeneratedMock
import com.fluttercanvas.preview.WrapperRequirement

class MockGenerator {

    fun generateMock(requirement: WrapperRequirement): GeneratedMock? {
        val typeName = requirement.typeName
        val mockName = computeMockName(typeName)

        return when (requirement.framework) {
            FrameworkType.Provider -> generateProviderMock(typeName, mockName)
            FrameworkType.Bloc -> generateBlocMock(typeName, mockName)
            FrameworkType.Riverpod -> generateRiverpodMock(typeName, mockName)
            FrameworkType.GetIt -> generateGetItMock(typeName, mockName)
            FrameworkType.Navigator -> generateNavigatorMock(typeName, mockName)
            else -> null
        }
    }

    fun generateMockFile(wrappers: List<WrapperRequirement>): String {
        val mocks = wrappers.mapNotNull { generateMock(it) }
        if (mocks.isEmpty()) return ""

        val allImports = mocks.flatMap { it.imports }.distinct()
        val importsBlock = allImports.joinToString("\n")

        val mockClasses = mocks.joinToString("\n\n") { it.dartCode }

        return """
$importsBlock

// Generated mocks for Flutter Canvas preview
// These are minimal fakes — replace with real implementations as needed.
$mockClasses
""".trimIndent()
    }

    fun generateFreezedMock(className: String, variants: List<String>): GeneratedMock {
        val variantClasses = variants.joinToString("\n") { variant ->
            "  const factory $className.$variant() = _${className}$variant;"
        }

        return GeneratedMock(
            className = className,
            mockClassName = "Mock$className",
            imports = listOf("import 'package:freezed_annotation/freezed_annotation.dart';"),
            dartCode = """
@freezed
class $className with _$$$className {
  const factory $className.initial() = _${className}Initial;
  const factory $className.loading() = _${className}Loading;
  const factory $className.success() = _${className}Success;
  const factory $className.error(String message) = _${className}Error;
}
""".trimIndent(),
        )
    }

    fun generateSealedClassMock(className: String, variants: List<String>): GeneratedMock {
        val variantCode = variants.joinToString("\n\n") { variant ->
          """
class ${className}$variant extends $className {
  const ${className}$variant();
}
""".trimIndent()
        }

        return GeneratedMock(
            className = className,
            mockClassName = "Mock$className",
            imports = emptyList(),
            dartCode = """
sealed class $className {
  const $className();
}

$variantCode

const ${className}Initial = ${className}InitialMock();

class ${className}InitialMock extends $className {
  const ${className}InitialMock();
}
""".trimIndent(),
        )
    }

    fun generateMocktailMock(className: String): GeneratedMock {
        return GeneratedMock(
            className = className,
            mockClassName = "Mock$className",
            imports = listOf("import 'package:mocktail/mocktail.dart';"),
            dartCode = """
class Mock$className extends Mock implements $className {}
""".trimIndent(),
        )
    }

    private fun generateProviderMock(typeName: String, mockName: String): GeneratedMock {
        val cleanType = typeName.removePrefix("Provider<").removeSuffix(">")
            .ifEmpty { typeName }

        return GeneratedMock(
            className = cleanType,
            mockClassName = mockName,
            imports = listOf("import 'package:flutter/foundation.dart';"),
            dartCode = """
class $mockName implements $cleanType {
  @override
  String toString() => 'Mock($cleanType)';
}
""".trimIndent(),
        )
    }

    private fun generateBlocMock(typeName: String, mockName: String): GeneratedMock {
        val cleanType = typeName
            .removePrefix("BlocProvider<").removeSuffix(">")
            .removePrefix("BlocBuilder<").removeSuffix(">")
            .removePrefix("BlocListener<").removeSuffix(">")
            .removePrefix("BlocConsumer<").removeSuffix(">")
            .removePrefix("BlocSelector<").removeSuffix(">")
            .removePrefix("context.read<").removeSuffix(">")
            .removePrefix("context.watch<").removeSuffix(">")
            .trim()
            .ifEmpty { typeName }

        val stateType = "${cleanType}State"

        return GeneratedMock(
            className = cleanType,
            mockClassName = mockName,
            imports = listOf(
                "import 'package:flutter/foundation.dart';",
                "import 'package:flutter/widgets.dart';",
            ),
            dartCode = """
class ${mockName}State {
  final String status;
  const ${mockName}State({this.status = 'initial'});
}

class $mockName extends ChangeNotifier {
  ${mockName}State _state = const ${mockName}State();
  ${mockName}State get state => _state;

  void initialize() {
    _state = const ${mockName}State(status: 'success');
    notifyListeners();
  }

  @override
  void dispose() {
    super.dispose();
  }
}
""".trimIndent(),
        )
    }

    private fun generateRiverpodMock(typeName: String, mockName: String): GeneratedMock {
        return GeneratedMock(
            className = typeName,
            mockClassName = mockName,
            imports = listOf(
                "import 'package:flutter/foundation.dart';",
            ),
            dartCode = """
class $mockName implements $typeName {
  @override
  String toString() => 'Mock($typeName)';
}
""".trimIndent(),
        )
    }

    private fun generateGetItMock(typeName: String, mockName: String): GeneratedMock {
        val cleanType = typeName
            .removePrefix("GetIt.I<").removeSuffix(">")
            .removePrefix("sl<").removeSuffix(">")
            .trim()
            .ifEmpty { typeName }

        return GeneratedMock(
            className = cleanType,
            mockClassName = mockName,
            imports = listOf("import 'package:flutter/foundation.dart';"),
            dartCode = """
class $mockName implements $cleanType {
  @override
  String toString() => 'Mock($cleanType)';
}
""".trimIndent(),
        )
    }

    private fun generateNavigatorMock(typeName: String, mockName: String): GeneratedMock? {
        if (typeName.contains("push") || typeName.contains("pop") || typeName.contains("GoRouter")) {
            return null
        }
        return null
    }

    private fun computeMockName(typeName: String): String {
        val clean = typeName
            .removePrefix("BlocProvider<").removeSuffix(">")
            .removePrefix("BlocBuilder<").removeSuffix(">")
            .removePrefix("BlocListener<").removeSuffix(">")
            .removePrefix("BlocConsumer<").removeSuffix(">")
            .removePrefix("BlocSelector<").removeSuffix(">")
            .removePrefix("Provider<").removeSuffix(">")
            .removePrefix("context.read<").removeSuffix(">")
            .removePrefix("context.watch<").removeSuffix(">")
            .removePrefix("ChangeNotifierProvider<").removeSuffix(">")
            .removePrefix("GetIt.I<").removeSuffix(">")
            .removePrefix("sl<").removeSuffix(">")
            .trim()
        val baseName = clean.ifEmpty { typeName }
        return "Mock${baseName.removePrefix("Mock")}"
    }
}
