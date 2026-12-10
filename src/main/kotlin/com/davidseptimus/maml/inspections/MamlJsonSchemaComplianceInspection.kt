package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.MamlBundle
import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.codeInspection.LocalInspectionToolSession
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.codeInspection.options.OptPane
import com.intellij.codeInspection.options.OptPane.checkbox
import com.intellij.codeInspection.options.OptPane.pane
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiElementVisitor
import com.jetbrains.jsonSchema.extension.JsonLikePsiWalker
import com.jetbrains.jsonSchema.ide.JsonSchemaService
import com.jetbrains.jsonSchema.impl.JsonComplianceCheckerOptions
import com.jetbrains.jsonSchema.impl.JsonSchemaComplianceChecker

/**
 * Validates a MAML file against the JSON schema bound to it. Quick fixes come from the platform
 * through [com.davidseptimus.maml.json.MamlJsonSyntaxAdapter].
 */
class MamlJsonSchemaComplianceInspection : LocalInspectionTool() {

    @JvmField
    var caseInsensitiveEnum = false

    override fun buildVisitor(holder: ProblemsHolder, isOnTheFly: Boolean, session: LocalInspectionToolSession): PsiElementVisitor {
        val file = holder.file
        val service = JsonSchemaService.Impl.get(file.project)
        if (!service.isApplicableToFile(file.viewProvider.virtualFile)) return PsiElementVisitor.EMPTY_VISITOR
        val schema = service.getSchemaObject(file) ?: return PsiElementVisitor.EMPTY_VISITOR
        val walker = JsonLikePsiWalker.getWalker(file, schema) ?: return PsiElementVisitor.EMPTY_VISITOR
        val roots = walker.getRoots(file).orEmpty()
        val options = JsonComplianceCheckerOptions(caseInsensitiveEnum)
        return object : PsiElementVisitor() {
            override fun visitElement(element: PsiElement) {
                if (element in roots) JsonSchemaComplianceChecker(schema, holder, walker, session, options).annotate(element)
            }
        }
    }

    override fun getOptionsPane(): OptPane =
        pane(checkbox("caseInsensitiveEnum", MamlBundle.message("inspection.schema.compliance.case.insensitive.enum")))
}
