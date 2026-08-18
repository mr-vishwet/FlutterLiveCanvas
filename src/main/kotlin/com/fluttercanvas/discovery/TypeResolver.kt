package com.fluttercanvas.discovery

import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.psi.PsiManager
import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.lang.dart.psi.DartClass
import com.jetbrains.lang.dart.psi.DartClassDefinition
import com.jetbrains.lang.dart.psi.DartFile
import com.jetbrains.lang.dart.psi.DartFormalParameterList
import com.jetbrains.lang.dart.psi.DartType
import com.jetbrains.lang.dart.psi.DartImportStatement
import com.fluttercanvas.core.Logging

data class ResolvedTypeInfo(
    val className: String,
    val filePath: String,
    val fields: List<TypeFieldInfo>,
)

data class TypeFieldInfo(
    val name: String,
    val type: String,
    val isRequired: Boolean,
    val hasDefault: Boolean,
)

class TypeResolver {

    fun resolveType(
        project: Project,
        typeText: String,
        sourceFile: VirtualFile,
    ): ResolvedTypeInfo? {
        val cleanType = typeText.trim().removeSuffix("?").removePrefix("final ").removePrefix("const ")
        if (isBuiltInType(cleanType)) return null

        val psiManager = PsiManager.getInstance(project)
        val sourcePsi = psiManager.findFile(sourceFile) as? DartFile ?: return null

        val classDef = findClassDefinition(project, sourcePsi, cleanType) ?: return null
        val className = classDef.name ?: return null

        val fields = extractFields(classDef)

        return ResolvedTypeInfo(
            className = className,
            filePath = classDef.containingFile?.virtualFile?.path ?: sourceFile.path,
            fields = fields,
        )
    }

    fun isUserDefinedType(project: Project, typeText: String, sourceFile: VirtualFile): Boolean {
        val cleanType = typeText.trim().removeSuffix("?").removePrefix("final ").removePrefix("const ")
        if (isBuiltInType(cleanType)) return false

        val psiManager = PsiManager.getInstance(project)
        val sourcePsi = psiManager.findFile(sourceFile) as? DartFile ?: return false

        return findClassDefinition(project, sourcePsi, cleanType) != null
    }

    private fun findClassDefinition(
        project: Project,
        sourcePsi: DartFile,
        className: String,
    ): DartClassDefinition? {
        val localClasses = PsiTreeUtil.collectElementsOfType(sourcePsi, DartClassDefinition::class.java)
        val localMatch = localClasses.firstOrNull { it.name == className }
        if (localMatch != null) return localMatch

        return findInImports(project, sourcePsi, className)
    }

    private fun findInImports(
        project: Project,
        sourcePsi: DartFile,
        className: String,
    ): DartClassDefinition? {
        val imports = PsiTreeUtil.collectElementsOfType<DartImportStatement>(sourcePsi, DartImportStatement::class.java)

        for (import in imports) {
            val importPath = import.uriString ?: continue
            if (importPath.startsWith("dart:") || importPath.startsWith("package:flutter")) continue

            val resolvedFile = resolveImportPath(sourcePsi, importPath) ?: continue
            val psiManager = PsiManager.getInstance(project)
            val importedPsi = psiManager.findFile(resolvedFile) as? DartFile ?: continue

            val classes = PsiTreeUtil.collectElementsOfType(importedPsi, DartClassDefinition::class.java)
            val match = classes.firstOrNull { it.name == className }
            if (match != null) return match
        }

        return null
    }

    private fun resolveImportPath(sourcePsi: DartFile, importPath: String): VirtualFile? {
        if (importPath.startsWith("package:")) {
            val sourcePath = sourcePsi.virtualFile?.path ?: return null
            val libIndex = sourcePath.indexOf("/lib/")
            if (libIndex < 0) return null
            val packageRoot = sourcePath.substring(0, libIndex)
            val relativePath = importPath.substringAfter("/")
            val libPath = "$packageRoot/$relativePath"
            val file = com.intellij.openapi.vfs.LocalFileSystem.getInstance().findFileByPath(libPath)
            if (file != null) return file

            val altPath = "$packageRoot/lib/${importPath.substringAfter("package:").substringAfter("/")}"
            return com.intellij.openapi.vfs.LocalFileSystem.getInstance().findFileByPath(altPath)
        }

        if (importPath.startsWith("../") || importPath.startsWith("./")) {
            val sourcePath = sourcePsi.virtualFile?.parent?.path ?: return null
            val resolved = "$sourcePath/${importPath.removePrefix("./")}"
            return com.intellij.openapi.vfs.LocalFileSystem.getInstance().findFileByPath(resolved)
        }

        return null
    }

    fun extractFields(dartClass: DartClass): List<TypeFieldInfo> {
        val fields = mutableListOf<TypeFieldInfo>()

        val paramLists = PsiTreeUtil.collectElementsOfType(dartClass, DartFormalParameterList::class.java)
        val primaryParams = paramLists.firstOrNull() ?: return fields

        for (normalParam in primaryParams.normalFormalParameterList) {
            val name = normalParam.findComponentName()?.name ?: continue
            val dartType = PsiTreeUtil.getChildOfType(normalParam, DartType::class.java)
            val typeText = dartType?.text?.trim() ?: "dynamic"
            fields.add(TypeFieldInfo(name = name, type = typeText, isRequired = true, hasDefault = false))
        }
        for (defaultParam in primaryParams.optionalFormalParameters?.defaultFormalNamedParameterList.orEmpty()) {
            val normalParam = defaultParam.normalFormalParameter ?: continue
            val name = normalParam.findComponentName()?.name ?: continue
            val dartType = PsiTreeUtil.getChildOfType(normalParam, DartType::class.java)
            val typeText = dartType?.text?.trim() ?: "dynamic"
            val hasDefault = defaultParam.expression != null
            fields.add(TypeFieldInfo(name = name, type = typeText, isRequired = !hasDefault, hasDefault = hasDefault))
        }

        return fields
    }

    private fun isBuiltInType(type: String): Boolean {
        return type in BUILT_IN_TYPES || type.startsWith("Map<") || type.startsWith("List<") ||
            type.startsWith("Set<") || type.startsWith("Future<") || type.startsWith("Stream<") ||
            type.startsWith("Iterable<")
    }

    companion object {
        val BUILT_IN_TYPES = setOf(
            "String", "int", "double", "bool", "num", "dynamic", "Object", "void",
            "Null", "Never", "Symbol",
            "Color", "IconData", "Alignment", "EdgeInsets", "BorderRadius",
            "TextStyle", "BoxDecoration", "Widget", "Key",
            "VoidCallback", "GestureTapCallback",
            "Function", "ValueChanged", "ValueSetter", "ValueGetter",
        )
    }
}
