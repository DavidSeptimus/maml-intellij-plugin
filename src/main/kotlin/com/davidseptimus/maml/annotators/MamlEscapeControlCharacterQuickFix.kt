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

/**
 * Replaces the control character at [offsetInToken] of a quoted string with its escape (`\t`, `\u{7F}`). With
 * [withBackslash], [offsetInToken] is a backslash right before the control character, which the escape replaces too.
 */
class MamlEscapeControlCharacterQuickFix(
    string: PsiElement,
    private val offsetInToken: Int,
    private val withBackslash: Boolean = false,
) : PsiUpdateModCommandAction<PsiElement>(string), DumbAware {

    override fun getFamilyName(): String = MamlBundle.message("annotator.control.character.quickfix")

    /** With the backslash, the text says it goes too, since the user may have meant it as a character. */
    override fun getPresentation(context: ActionContext, element: PsiElement): Presentation =
        Presentation.of(if (withBackslash) MamlBundle.message("annotator.control.character.quickfix.with.backslash") else familyName)

    override fun invoke(context: ActionContext, element: PsiElement, updater: ModPsiUpdater) {
        val text = element.text
        val control = offsetInToken + if (withBackslash) 1 else 0
        if (control >= text.length || !MamlStringUtil.isControlCharacter(text[control])) return
        if (withBackslash && text[offsetInToken] != '\\') return
        val escaped = MamlStringUtil.escape(text[control].toString())
        MamlPsiUtil.replaceWithToken(element, element.node.elementType, text.replaceRange(offsetInToken, control + 1, escaped))
    }
}
