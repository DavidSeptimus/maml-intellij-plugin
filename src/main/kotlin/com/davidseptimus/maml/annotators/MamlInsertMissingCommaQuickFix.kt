package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.Presentation
import com.intellij.modcommand.PsiUpdateModCommandAction
import com.intellij.openapi.project.DumbAware
import com.intellij.psi.PsiElement

/**
 * Quick fix that inserts a comma after an entry.
 */
class MamlInsertMissingCommaQuickFix(entry: PsiElement) : PsiUpdateModCommandAction<PsiElement>(entry), DumbAware {

    override fun getFamilyName(): String =
        MamlBundle.message("annotator.missing.comma.quickfix.family")

    override fun getPresentation(context: ActionContext, element: PsiElement): Presentation =
        Presentation.of(MamlBundle.message("annotator.missing.comma.quickfix.insert"))

    override fun invoke(context: ActionContext, element: PsiElement, updater: ModPsiUpdater) {
        MamlPsiUtil.insertTokenAfter(element, MamlTypes.COMMA, ",")
    }
}
