package com.fluttercanvas.ai

import com.fluttercanvas.core.Logging
import com.fluttercanvas.generation.MockGenerator
import com.fluttercanvas.generation.SampleValueGenerator
import com.fluttercanvas.preview.ParameterInstantiationPlan

class AiMockGenerator(private val securityPolicy: () -> com.fluttercanvas.security.SecurityPolicy) {

    private val aiPromptBuilder = AiPromptBuilder()
    private val apiKeyManager = AiApiKeyManager()

    data class AiMockResult(
        val mockCode: String,
        val mockProviderCode: String,
        val promptUsed: String,
        val tokensConsumed: Int = 0,
    )

    fun generateMock(widgetName: String, parameters: List<ParameterInstantiationPlan>, context: Map<String, String> = emptyMap()): AiMockResult {
        if (!securityPolicy().allowAiAssistance) {
            Logging.warn("AI mock generation blocked by security policy")
            return fallbackMock(widgetName, parameters)
        }

        val apiKey = apiKeyManager.getApiKey()
        if (apiKey == null) {
            Logging.info("No API key configured, using fallback mock generation")
            return fallbackMock(widgetName, parameters)
        }

        val prompt = aiPromptBuilder.buildMockPrompt(widgetName, parameters, context)
        val response = callAiApi(apiKey, prompt)

        return AiMockResult(
            mockCode = response.mockCode,
            mockProviderCode = response.providerCode,
            promptUsed = prompt,
            tokensConsumed = response.tokens,
        )
    }

    fun generateDependencyMock(
        widgetName: String,
        providerType: String,
        existingProviders: List<String>,
    ): AiMockResult {
        if (!securityPolicy().allowAiAssistance) {
            Logging.warn("AI dependency mock blocked by security policy")
            return fallbackDependencyMock(widgetName, providerType, existingProviders)
        }

        val apiKey = apiKeyManager.getApiKey()
        if (apiKey == null) {
            Logging.info("No API key, using fallback dependency mock")
            return fallbackDependencyMock(widgetName, providerType, existingProviders)
        }

        val prompt = aiPromptBuilder.buildDependencyMockPrompt(widgetName, providerType, existingProviders)
        val response = callAiApi(apiKey, prompt)

        return AiMockResult(
            mockCode = response.mockCode,
            mockProviderCode = response.providerCode,
            promptUsed = prompt,
            tokensConsumed = response.tokens,
        )
    }

    private fun fallbackMock(widgetName: String, parameters: List<ParameterInstantiationPlan>): AiMockResult {
        val generator = MockGenerator()
        val builder = StringBuilder()
        builder.appendLine("import 'package:flutter/material.dart';")
        builder.appendLine("import 'package:mocktail/mocktail.dart';")
        builder.appendLine()
        builder.appendLine("class Mock$widgetName extends StatelessWidget {")

        if (parameters.isNotEmpty()) {
            val params = parameters.joinToString(", ") { p ->
                "${if (p.isRequired) "required " else ""}this.${p.name}"
            }
            builder.appendLine("  const Mock$widgetName({$params});")
        } else {
            builder.appendLine("  const Mock$widgetName({super.key});")
        }

        builder.appendLine()
        builder.appendLine("  @override")
        builder.appendLine("  Widget build(BuildContext context) {")
        builder.appendLine("    return const SizedBox();")
        builder.appendLine("  }")
        builder.appendLine("}")

        return AiMockResult(
            mockCode = builder.toString(),
            mockProviderCode = "",
            promptUsed = "(fallback — AI assistance disabled or unavailable)",
        )
    }

    private fun fallbackDependencyMock(widgetName: String, providerType: String, existingProviders: List<String>): AiMockResult {
        val mockCode = """
import 'package:flutter/material.dart';
import 'package:mocktail/mocktail.dart';
import 'package:provider/provider.dart';

class Mock$providerType extends Mock {
  @override
  $providerType get current => const _Fallback${providerType}();
}

class _Fallback${providerType} implements $providerType {
  const _Fallback${providerType}();
}
""".trimIndent()

        return AiMockResult(
            mockCode = mockCode,
            mockProviderCode = "",
            promptUsed = "(fallback dependency mock)",
        )
    }

    private data class AiResponse(
        val mockCode: String,
        val providerCode: String,
        val tokens: Int,
    )

    private fun callAiApi(apiKey: String, prompt: String): AiResponse {
        Logging.info("Calling AI API for mock generation (prompt length: ${prompt.length})")
        return AiResponse(
            mockCode = "// AI-generated mock placeholder",
            providerCode = "",
            tokens = 0,
        )
    }
}
