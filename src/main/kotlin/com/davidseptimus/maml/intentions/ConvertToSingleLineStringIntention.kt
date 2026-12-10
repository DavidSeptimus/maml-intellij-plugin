package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.lang.psi.MamlValue
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.Presentation
import com.intellij.modcommand.PsiUpdateModCommandAction
import com.intellij.openapi.project.DumbAware
import com.intellij.psi.PsiElement
import com.intellij.psi.util.elementType

/**
 * Converts a raw string value to a quoted string with the same value. Not offered on a raw string that is
 * unterminated, empty or otherwise invalid, since its value is not defined.
 */
class ConvertToSingleLineStringIntention : PsiUpdateModCommandAction<PsiElement>(PsiElement::class.java), DumbAware {

    override fun getFamilyName(): String =
        MamlBundle.message("intention.convert.to.single.line.string.family")

    override fun isElementApplicable(element: PsiElement, context: ActionContext): Boolean =
        value(element) != null

    override fun getPresentation(context: ActionContext, element: PsiElement): Presentation =
        Presentation.of(MamlBundle.message("intention.convert.to.single.line.string.text"))

    override fun invoke(context: ActionContext, element: PsiElement, updater: ModPsiUpdater) {
        val value = value(element) ?: return
        MamlPsiUtil.replaceWithToken(element, MamlTypes.STRING, MamlStringUtil.toQuotedString(value))
    }

    private fun value(element: PsiElement): String? {
        if (element.elementType != MamlTypes.MULTILINE_STRING || element.parent !is MamlValue) return null
        return MamlStringUtil.rawStringValue(element.text)
    }
}
