package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.util.MamlSpacingUtil
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.Presentation
import com.intellij.modcommand.PsiUpdateModCommandAction
import com.intellij.openapi.project.DumbAware
import com.intellij.psi.PsiElement

/**
 * Removes the commas of the innermost array or object around the caret, putting each of its entries on its
 * own line first. Nested containers keep their commas, and so do commas next to an incomplete entry. The
 * user asks for the commas to go, so a trailing comma goes too, whatever "Keep trailing commas" says.
 */
class RemoveCommasFromContainerIntention : PsiUpdateModCommandAction<PsiElement>(PsiElement::class.java), DumbAware {

    override fun getFamilyName(): String = MamlBundle.message("intention.remove.commas.family")

    override fun isElementApplicable(element: PsiElement, context: ActionContext): Boolean =
        element.firstChild == null && MamlPsiUtil.container(element)?.let(MamlSpacingUtil::ownCommas).orEmpty().any(MamlSpacingUtil::isRemovableComma)

    override fun getPresentation(context: ActionContext, element: PsiElement): Presentation =
        Presentation.of(MamlBundle.message("intention.remove.commas.text"))

    override fun invoke(context: ActionContext, element: PsiElement, updater: ModPsiUpdater) {
        val container = MamlPsiUtil.container(element) ?: return
        MamlSpacingUtil.breakOntoLines(container)
        MamlSpacingUtil.removeOwnCommas(container)
        MamlSpacingUtil.adjustIndent(container)
    }
}
