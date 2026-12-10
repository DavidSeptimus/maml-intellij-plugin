package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.formatter.MamlCodeStyleSettings
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.util.MamlSpacingUtil
import com.intellij.application.options.CodeStyle
import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.codeInspection.ProblemHighlightType
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.PsiUpdateModCommandQuickFix
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiElementVisitor
import com.intellij.psi.util.elementType

/**
 * Reports commas that a line break makes unnecessary, and trailing commas ([MamlSpacingUtil.isUnnecessaryComma]):
 * the commas the formatter's "Remove commas" option removes. Trailing commas are not reported when the code
 * style keeps them.
 */
class MamlUnnecessaryCommaInspection : LocalInspectionTool(), DumbAware {

    override fun buildVisitor(holder: ProblemsHolder, isOnTheFly: Boolean): PsiElementVisitor {
        val keepTrailing = CodeStyle.getCustomSettings(holder.file, MamlCodeStyleSettings::class.java).KEEP_TRAILING_COMMA
        return object : PsiElementVisitor() {
            override fun visitElement(element: PsiElement) {
                if (element.elementType != MamlTypes.COMMA || !MamlSpacingUtil.isUnnecessaryComma(element)) return
                if (keepTrailing && MamlSpacingUtil.isTrailingComma(element)) return
                holder.registerProblem(
                    element,
                    MamlBundle.message("inspection.unnecessary.comma.message"),
                    ProblemHighlightType.LIKE_UNUSED_SYMBOL,
                    RemoveCommaFix(),
                )
            }
        }
    }

    private class RemoveCommaFix : PsiUpdateModCommandQuickFix() {
        override fun getFamilyName(): String = MamlBundle.message("inspection.unnecessary.comma.quickfix")

        override fun applyFix(project: Project, element: PsiElement, updater: ModPsiUpdater) {
            if (element.elementType == MamlTypes.COMMA) MamlSpacingUtil.removeComma(element)
        }
    }
}
