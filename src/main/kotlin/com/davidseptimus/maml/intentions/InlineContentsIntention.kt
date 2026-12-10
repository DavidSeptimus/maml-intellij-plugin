package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.MamlLanguage
import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlElementFactory
import com.davidseptimus.maml.lang.psi.MamlIncompleteKeyValue
import com.davidseptimus.maml.lang.psi.MamlInvalidValue
import com.davidseptimus.maml.lang.psi.MamlObject
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlValue
import com.intellij.application.options.CodeStyle
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.Presentation
import com.intellij.modcommand.PsiUpdateModCommandAction
import com.intellij.openapi.project.DumbAware
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil

/**
 * Puts a container and the containers nested in it on one line, with a comma between entries.
 * Not offered when the container holds a comment, which could not stay on the line, or an error node,
 * which would be lost.
 */
class InlineContentsIntention : PsiUpdateModCommandAction<PsiElement>(PsiElement::class.java), DumbAware {

    override fun getFamilyName(): String = MamlBundle.message("intention.inline.contents.family")

    override fun isElementApplicable(element: PsiElement, context: ActionContext): Boolean {
        val target = targetContainer(element) ?: return false
        return PsiTreeUtil.findChildOfAnyType(target, *NOT_INLINABLE) == null
    }

    override fun getPresentation(context: ActionContext, element: PsiElement): Presentation =
        Presentation.of(MamlBundle.message("intention.inline.contents.text"))

    override fun invoke(context: ActionContext, element: PsiElement, updater: ModPsiUpdater) {
        val target = targetContainer(element) ?: return
        val settings = CodeStyle.getLanguageSettings(element.containingFile, MamlLanguage)
        val text = inlined(target, settings.SPACE_WITHIN_BRACKETS, settings.SPACE_WITHIN_BRACES)
        val file = MamlElementFactory.createFile(element.project, text)
        val replacement = PsiTreeUtil.findChildOfAnyType(file, MamlArray::class.java, MamlObject::class.java) ?: return
        MamlPsiUtil.replaceVerbatim(target, replacement.node)
    }

    private fun inlined(container: PsiElement, spaceInArray: Boolean, spaceInObject: Boolean): String {
        fun value(value: MamlValue): String = when (val child = value.firstChild) {
            is MamlArray, is MamlObject -> inlined(child, spaceInArray, spaceInObject)
            else -> value.text.trim()
        }

        val (open, close, space, entries) = when (container) {
            is MamlArray -> Bracketed("[", "]", spaceInArray, container.items?.valueList.orEmpty().map(::value))
            is MamlObject -> Bracketed(
                "{", "}", spaceInObject,
                container.members?.keyValueList.orEmpty().map { kv -> "${kv.key.text}: ${kv.value?.let(::value).orEmpty()}" },
            )
            else -> return container.text
        }
        val padding = if (space && entries.isNotEmpty()) " " else ""
        return entries.joinToString(", ", prefix = "$open$padding", postfix = "$padding$close")
    }

    private data class Bracketed(val open: String, val close: String, val space: Boolean, val entries: List<String>)

    private companion object {
        val NOT_INLINABLE = arrayOf(
            PsiComment::class.java,
            PsiErrorElement::class.java,
            MamlInvalidValue::class.java,
            MamlIncompleteKeyValue::class.java,
        )
    }
}
