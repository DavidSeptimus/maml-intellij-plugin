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
 * Only whitespace changes, plus, when the MAML code style's "Remove commas" is on, the commas that option
 * removes in the formatter (not those next to incomplete entries, nor trailing ones "Keep trailing commas"
 * keeps), so comments and incomplete entries stay where they are.
 */
class ExpandContentsIntention : PsiUpdateModCommandAction<PsiElement>(PsiElement::class.java), DumbAware {

    override fun getFamilyName(): String = MamlBundle.message("intention.expand.contents.family")

    override fun isElementApplicable(element: PsiElement, context: ActionContext): Boolean =
        targetContainer(element) != null

    override fun getPresentation(context: ActionContext, element: PsiElement): Presentation =
        Presentation.of(MamlBundle.message("intention.expand.contents.text"))

    override fun invoke(context: ActionContext, element: PsiElement, updater: ModPsiUpdater) {
        val target = targetContainer(element) ?: return
        val style = CodeStyle.getCustomSettings(element.containingFile, MamlCodeStyleSettings::class.java)
        val containers = listOf(target) + PsiTreeUtil.findChildrenOfAnyType(target, MamlArray::class.java, MamlObject::class.java)
        for (container in containers) {
            MamlSpacingUtil.breakOntoLines(container)
            if (style.REMOVE_COMMAS) MamlSpacingUtil.removeOwnCommas(container, keepTrailing = style.KEEP_TRAILING_COMMA)
        }
        MamlSpacingUtil.adjustIndent(target)
    }
}
