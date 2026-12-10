package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.formatter.MamlCodeStyleSettings
import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlObject
import com.davidseptimus.maml.util.MamlSpacingUtil
import com.intellij.application.options.CodeStyle
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.Presentation
import com.intellij.modcommand.PsiUpdateModCommandAction
import com.intellij.openapi.project.DumbAware
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil

/**
 * Puts every entry of a container, and of the containers nested in it, on its own line, then re-indents.
 * Only whitespace changes, plus the commas when the MAML code style removes them, so comments and
 * incomplete entries stay where they are.
 */
class ExpandContentsIntention : PsiUpdateModCommandAction<PsiElement>(PsiElement::class.java), DumbAware {

    override fun getFamilyName(): String = MamlBundle.message("intention.expand.contents.family")

    override fun isElementApplicable(element: PsiElement, context: ActionContext): Boolean =
        targetContainer(element) != null

    override fun getPresentation(context: ActionContext, element: PsiElement): Presentation =
        Presentation.of(MamlBundle.message("intention.expand.contents.text"))

    override fun invoke(context: ActionContext, element: PsiElement, updater: ModPsiUpdater) {
        val target = targetContainer(element) ?: return
        val removeCommas = CodeStyle.getCustomSettings(element.containingFile, MamlCodeStyleSettings::class.java).REMOVE_COMMAS
        val containers = listOf(target) + PsiTreeUtil.findChildrenOfAnyType(target, MamlArray::class.java, MamlObject::class.java)
        for (container in containers) {
            MamlSpacingUtil.breakOntoLines(container)
            if (removeCommas) MamlSpacingUtil.removeOwnCommas(container)
        }
        MamlSpacingUtil.adjustIndent(target)
    }
}
