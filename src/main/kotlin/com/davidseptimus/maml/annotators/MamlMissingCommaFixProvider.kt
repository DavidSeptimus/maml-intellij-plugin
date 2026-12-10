package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.lang.psi.MamlItems
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlMembers
import com.davidseptimus.maml.lang.psi.MamlValue
import com.intellij.codeInsight.daemon.impl.HighlightInfo
import com.intellij.codeInsight.daemon.impl.analysis.ErrorQuickFixProvider
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.PsiWhiteSpace

/**
 * Adds the missing-comma fixes to the parser's error between two entries on one line
 * (`<<newlineOrComma>>` in `MamlParser.bnf`). The fixes apply anywhere in the gap between the entries.
 */
class MamlMissingCommaFixProvider : ErrorQuickFixProvider {

    override fun registerErrorQuickFix(errorElement: PsiErrorElement, builder: HighlightInfo.Builder) {
        if (errorElement.textLength != 0) return
        val container = errorElement.parent
        if (container !is MamlMembers && container !is MamlItems) return

        val previous = errorElement.prevSibling.skipWhitespace { it.prevSibling } ?: return
        val next = errorElement.nextSibling.skipWhitespace { it.nextSibling } ?: return
        if (!isEntry(previous) || !isEntry(next)) return

        val gap = TextRange(previous.textRange.endOffset, next.textRange.startOffset)
        builder.registerFix(MamlInsertMissingCommaQuickFix(previous).asIntention(), null, null, gap, null)
        builder.registerFix(MamlBreakItemsOntoLinesQuickFix(container.parent).asIntention(), null, null, gap, null)
    }

    private fun isEntry(element: PsiElement) = element is MamlKeyValue || element is MamlValue

    private fun PsiElement?.skipWhitespace(step: (PsiElement) -> PsiElement?): PsiElement? =
        generateSequence(this, step).firstOrNull { it !is PsiWhiteSpace }
}
