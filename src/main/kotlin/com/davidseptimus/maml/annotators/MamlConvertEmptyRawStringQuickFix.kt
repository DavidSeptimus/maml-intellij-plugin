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
 * Quick fix that converts an empty raw string (`""""""`) to an empty quoted string (`""`).
 */
class MamlConvertEmptyRawStringQuickFix(rawString: PsiElement) : PsiUpdateModCommandAction<PsiElement>(rawString), DumbAware {

    override fun getFamilyName(): String =
        MamlBundle.message("annotator.empty.raw.string.quickfix.family")

    override fun getPresentation(context: ActionContext, element: PsiElement): Presentation =
        Presentation.of(MamlBundle.message("annotator.empty.raw.string.quickfix"))

    override fun invoke(context: ActionContext, element: PsiElement, updater: ModPsiUpdater) {
        val start = element.textRange.startOffset
        MamlPsiUtil.replaceWithToken(element, MamlTypes.STRING, "\"\"")
        updater.moveCaretTo(start + 2)
    }
}
