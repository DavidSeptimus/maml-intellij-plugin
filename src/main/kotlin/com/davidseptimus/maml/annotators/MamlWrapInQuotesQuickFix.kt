package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.PsiUpdateModCommandAction
import com.intellij.openapi.project.DumbAware
import com.intellij.psi.PsiElement

/**
 * Quick fix that turns a bare word in value position into a quoted string with the same text.
 */
class MamlWrapInQuotesQuickFix(invalidValue: PsiElement) : PsiUpdateModCommandAction<PsiElement>(invalidValue), DumbAware {

    override fun getFamilyName(): String = MamlBundle.message("annotator.invalid.value.quickfix.wrap.in.quotes")

    override fun invoke(context: ActionContext, element: PsiElement, updater: ModPsiUpdater) {
        MamlPsiUtil.replaceWithToken(element, MamlTypes.STRING, MamlStringUtil.toQuotedString(element.text))
    }
}
