package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.formatter.MamlCodeStyleSettings
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.util.MamlKeyQuoting
import com.intellij.application.options.CodeStyle
import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.PsiUpdateModCommandQuickFix
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiElementVisitor

/**
 * Reports quoted keys that can be written without quotes where they are (`"name": 1`), the keys that the
 * formatter's "Remove quotes when safe" option unquotes. Nothing is reported when the code style asks for
 * quotes on every key.
 */
class MamlUnnecessarilyQuotedKeyInspection : LocalInspectionTool(), DumbAware {

    override fun buildVisitor(holder: ProblemsHolder, isOnTheFly: Boolean): PsiElementVisitor {
        val style = CodeStyle.getCustomSettings(holder.file, MamlCodeStyleSettings::class.java).KEY_QUOTING_STYLE
        if (style == MamlCodeStyleSettings.KeyQuotingStyle.ADD_QUOTES.id) return PsiElementVisitor.EMPTY_VISITOR
        return object : PsiElementVisitor() {
            override fun visitElement(element: PsiElement) {
                if (element !is MamlKey) return
                val name = MamlKeyQuoting.unquotedText(element) ?: return
                holder.registerProblem(
                    element,
                    MamlBundle.message("inspection.unnecessarily.quoted.key.message", name),
                    UnquoteKeyFix(),
                )
            }
        }
    }

    private class UnquoteKeyFix : PsiUpdateModCommandQuickFix() {
        override fun getFamilyName(): String = MamlBundle.message("inspection.unnecessarily.quoted.key.quickfix")

        override fun applyFix(project: Project, element: PsiElement, updater: ModPsiUpdater) {
            MamlKeyQuoting.unquote(element as? MamlKey ?: return)
        }
    }
}
