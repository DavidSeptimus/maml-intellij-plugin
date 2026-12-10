package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.Presentation
import com.intellij.modcommand.PsiUpdateModCommandAction
import com.intellij.openapi.project.DumbAware
import com.intellij.psi.PsiElement

/** Replaces the control character at [offsetInToken] of a quoted string with its escape (`\t`, `\u{7F}`). */
class MamlEscapeControlCharacterQuickFix(string: PsiElement, private val offsetInToken: Int) :
    PsiUpdateModCommandAction<PsiElement>(string), DumbAware {

    override fun getFamilyName(): String = MamlBundle.message("annotator.control.character.quickfix")

    override fun getPresentation(context: ActionContext, element: PsiElement): Presentation = Presentation.of(familyName)

    override fun invoke(context: ActionContext, element: PsiElement, updater: ModPsiUpdater) {
        val text = element.text
        if (offsetInToken >= text.length || !MamlStringUtil.isControlCharacter(text[offsetInToken])) return
        val escaped = MamlStringUtil.escape(text[offsetInToken].toString())
        MamlPsiUtil.replaceWithToken(element, element.node.elementType, text.replaceRange(offsetInToken, offsetInToken + 1, escaped))
    }
}
