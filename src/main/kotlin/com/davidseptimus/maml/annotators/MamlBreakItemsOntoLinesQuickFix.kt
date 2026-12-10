package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.util.MamlSpacingUtil
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.Presentation
import com.intellij.modcommand.PsiUpdateModCommandAction
import com.intellij.openapi.project.DumbAware
import com.intellij.psi.PsiElement

/**
 * Quick fix that puts each entry of an array or object on its own line. Nested containers are left as they are.
 */
class MamlBreakItemsOntoLinesQuickFix(container: PsiElement) : PsiUpdateModCommandAction<PsiElement>(container), DumbAware {

    override fun getFamilyName(): String =
        MamlBundle.message("annotator.missing.comma.quickfix.family")

    override fun getPresentation(context: ActionContext, element: PsiElement): Presentation =
        Presentation.of(MamlBundle.message("annotator.missing.comma.quickfix.break.lines"))

    override fun invoke(context: ActionContext, element: PsiElement, updater: ModPsiUpdater) {
        MamlSpacingUtil.breakOntoLines(element)
        MamlSpacingUtil.adjustIndent(element)
    }
}
