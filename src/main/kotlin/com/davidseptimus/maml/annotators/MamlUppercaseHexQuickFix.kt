package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.Presentation
import com.intellij.modcommand.PsiUpdateModCommandAction
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement

/**
 * Quick fix that uppercases the hex digits of a `\u{...}` escape, [digits] being their range in the string token.
 */
class MamlUppercaseHexQuickFix(string: PsiElement, private val digits: TextRange) :
    PsiUpdateModCommandAction<PsiElement>(string), DumbAware {

    override fun getFamilyName(): String =
        MamlBundle.message("annotator.invalid.escape.unicode.lowercase.hex.quickfix")

    override fun getPresentation(context: ActionContext, element: PsiElement): Presentation =
        Presentation.of(familyName)

    override fun invoke(context: ActionContext, element: PsiElement, updater: ModPsiUpdater) {
        val text = digits.replace(element.text, digits.substring(element.text).uppercase())
        MamlPsiUtil.replaceWithToken(element, MamlTypes.STRING, text)
    }
}
