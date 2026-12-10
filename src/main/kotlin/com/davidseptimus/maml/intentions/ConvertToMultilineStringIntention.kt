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
 * Converts a quoted string value to a raw string with the same value. Not offered on keys, or when no raw
 * string can hold the value (three quotes in a row, a trailing quote, a carriage return or a control character).
 */
class ConvertToMultilineStringIntention : PsiUpdateModCommandAction<PsiElement>(PsiElement::class.java), DumbAware {

    override fun getFamilyName(): String =
        MamlBundle.message("intention.convert.to.multiline.string.family")

    override fun isElementApplicable(element: PsiElement, context: ActionContext): Boolean =
        rawString(element) != null

    override fun getPresentation(context: ActionContext, element: PsiElement): Presentation =
        Presentation.of(MamlBundle.message("intention.convert.to.multiline.string.text"))

    override fun invoke(context: ActionContext, element: PsiElement, updater: ModPsiUpdater) {
        val rawString = rawString(element) ?: return
        MamlPsiUtil.replaceWithToken(element, MamlTypes.MULTILINE_STRING, rawString)
    }

    private fun rawString(element: PsiElement): String? {
        if (element.elementType != MamlTypes.STRING || element.parent !is MamlValue) return null
        return MamlStringUtil.quotedStringValue(element.text)?.let(MamlStringUtil::toRawString)
    }
}
