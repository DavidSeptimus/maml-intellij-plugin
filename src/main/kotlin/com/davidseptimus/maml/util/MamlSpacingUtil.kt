package com.davidseptimus.maml.util

import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlContainer
import com.davidseptimus.maml.lang.psi.MamlIdentifierLiteral
import com.davidseptimus.maml.lang.psi.MamlInvalidValue
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlObject
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.lang.psi.MamlValue
import com.intellij.lang.ASTFactory
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.psi.tree.TokenSet
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.elementType

/**
 * Line breaks and commas between the entries of MAML arrays and objects, shared by the formatter, the
 * inspections and the intentions.
 *
 * The editing functions change whitespace and commas in place, so comments and error nodes stay where they
 * are. Those that take a `range` change nothing outside it.
 */
object MamlSpacingUtil {

    /**
     * Whether a line break separates [first] from [second], which follows it in the file: whether any
     * whitespace between the end of one and the start of the other holds a line break. A comment runs to the
     * end of its line, so the line break after it counts.
     */
    fun lineBreakBetween(first: PsiElement, second: PsiElement): Boolean {
        val end = second.textRange.startOffset
        var leaf = PsiTreeUtil.nextLeaf(first)
        while (leaf != null && leaf.textRange.startOffset < end) {
            if (leaf.isLineBreak()) return true
            leaf = PsiTreeUtil.nextLeaf(leaf)
        }
        return false
    }

    /** The commas of [container] itself, not those of the containers nested in it. */
    fun ownCommas(container: PsiElement): List<PsiElement> =
        (container as? MamlContainer)?.node?.getChildren(COMMA)?.map { it.psi }.orEmpty()

    /**
     * The entries of [container]: values, key-values and non-empty error nodes,
     * without the comments and commas between them.
     */
    fun entries(container: PsiElement): List<PsiElement> =
        (container as? MamlContainer)?.children?.filter { it.textLength > 0 }.orEmpty()

    /**
     * Whether [comma] can go without changing what the file means: it is a separator of an array or object
     * whose entries a line break also separates, or a trailing comma ([isTrailingComma]). Commas next to an
     * incomplete entry (an error of its own, not one inside a closed container) or next to another comma are
     * left to the parser's error.
     */
    fun isUnnecessaryComma(comma: PsiElement): Boolean {
        if (!isRemovableComma(comma)) return false
        val next = significantSibling(comma, forward = true) ?: return true
        return lineBreakBetween(significantSibling(comma, forward = false)!!, next)
    }

    /**
     * Whether [comma] could go once its entries are on separate lines ([breakOntoLines]): it follows a complete
     * entry and comes before another complete entry, or after the last entry of a closed array or object.
     */
    fun isRemovableComma(comma: PsiElement): Boolean {
        if (comma.elementType != MamlTypes.COMMA || comma.parent !is MamlContainer) return false
        if (!isCompleteEntry(significantSibling(comma, forward = false))) return false
        val next = significantSibling(comma, forward = true) ?: return isClosed(comma.parent)
        return isCompleteEntry(next)
    }

    /**
     * Whether [comma] comes after the last entry of an array or object that has its closing bracket. In one
     * still being typed, the next entry may follow.
     */
    fun isTrailingComma(comma: PsiElement): Boolean =
        comma.elementType == MamlTypes.COMMA && significantSibling(comma, forward = true) == null &&
            isClosed(comma.parent)

    /**
     * The trailing commas of [container]: those after its last entry, including the ones the parser wrapped in
     * an error (`[1,,]`). None while the container has no closing bracket.
     */
    fun trailingCommas(container: PsiElement): List<PsiElement> {
        if (!isClosed(container)) return emptyList()
        val commas = mutableListOf<PsiElement>()
        var child = container.lastChild.prevSibling
        while (child != null) {
            when {
                child is PsiWhiteSpace || child is PsiComment || child.textLength == 0 -> {}
                child.elementType == MamlTypes.COMMA -> commas += child
                child is PsiErrorElement && child.text == "," -> commas += child
                else -> break
            }
            child = child.prevSibling
        }
        return commas.asReversed()
    }

    /**
     * Puts each entry of [container] on its own line, and the closing bracket too: a line break goes after
     * the opening bracket, after the comma (or the entry) that ends each entry sharing a line with the next one,
     * and before the closing bracket. Nested containers are left as they are. With [brackets] false the
     * brackets stay where they are. A line break that would touch text outside [range] is not added. Fix the
     * indentation afterwards with [adjustIndent].
     */
    fun breakOntoLines(container: PsiElement, range: TextRange = container.textRange, brackets: Boolean = true) {
        val entries = entries(container)
        val open = container.firstChild
        if (entries.isEmpty() || open.elementType !in OPENING) return

        val anchors = mutableListOf<PsiElement>()
        if (brackets && !lineBreakBetween(open, entries.first())) anchors += open
        for ((entry, next) in entries.zipWithNext()) {
            if (!lineBreakBetween(entry, next)) anchors += commaBetween(entry, next) ?: entry
        }
        val close = container.lastChild
        val last = ownCommas(container).lastOrNull()?.takeIf { it.textRange.startOffset > entries.last().textRange.startOffset }
            ?: entries.last()
        if (brackets && close.elementType in CLOSING && !lineBreakBetween(last, close)) anchors += last

        MamlPsiUtil.withoutReformatting(container) {
            anchors.asReversed().filter { lineBreakFits(it, range) }.forEach(::lineBreakAfter)
        }
    }

    /**
     * Deletes the unnecessary commas of [container] itself ([isUnnecessaryComma]), and the line break after a
     * comma that sits on a line of its own; with [keepTrailing], trailing commas stay. Commas next to an
     * incomplete entry stay, since without them a value could join the entry before it. Entries that share a
     * line need [breakOntoLines] first.
     */
    fun removeOwnCommas(container: PsiElement, keepTrailing: Boolean = false) {
        val commas = ownCommas(container).filter { isUnnecessaryComma(it) && !(keepTrailing && isTrailingComma(it)) }
        MamlPsiUtil.withoutReformatting(container) { commas.forEach { deleteComma(it) } }
    }

    /**
     * Deletes [comma] as [removeOwnCommas] does, changing no whitespace outside [range]. A comma alone on its line
     * stays when neither line break around it lies inside [range], since deleting it would leave a blank line.
     */
    fun removeComma(comma: PsiElement, range: TextRange? = null) {
        MamlPsiUtil.withoutReformatting(comma) { deleteComma(comma, range) }
    }

    private fun deleteComma(comma: PsiElement, range: TextRange? = null) {
        val before = PsiTreeUtil.prevLeaf(comma)
        val after = PsiTreeUtil.nextLeaf(comma)
        if (before !is PsiWhiteSpace || after !is PsiWhiteSpace) {
            comma.node.treeParent.removeChild(comma.node)
            return
        }
        // Keep one of the two gaps: the line break if only one side has it, the one before otherwise. When
        // both are line breaks, either can go, so one inside the range is chosen.
        val candidates = when {
            after.isLineBreak() && !before.isLineBreak() -> listOf(before)
            after.isLineBreak() -> listOf(after, before)
            else -> listOf(after)
        }
        val drop = candidates.firstOrNull { range == null || range.contains(it.textRange) }
        if (drop == null && before.isLineBreak() && after.isLineBreak()) return
        comma.node.treeParent.removeChild(comma.node)
        if (drop != null) {
            drop.node.treeParent.removeChild(drop.node)
        } else {
            // Neither gap may change: join them into one whitespace node with the same text.
            before.node.treeParent.replaceChild(before.node, ASTFactory.whitespace(before.text + after.text))
            after.node.treeParent.removeChild(after.node)
        }
    }

    /** Re-indents the lines of [element] without running the formatter's pre-processors. */
    fun adjustIndent(element: PsiElement) {
        CodeStyleManager.getInstance(element.project).adjustLineIndent(element.containingFile, element.textRange)
    }

    private fun PsiElement?.isLineBreak(): Boolean = this is PsiWhiteSpace && (textContains('\n') || textContains('\r'))

    /** The entry or comma next to [element] in its container, or null at its container's bracket. */
    private fun significantSibling(element: PsiElement, forward: Boolean): PsiElement? =
        generateSequence(if (forward) element.nextSibling else element.prevSibling) { if (forward) it.nextSibling else it.prevSibling }
            .firstOrNull { it !is PsiWhiteSpace && it !is PsiComment && it.textLength > 0 }
            ?.takeUnless { it.elementType in OPENING || it.elementType in CLOSING }

    private fun isClosed(container: PsiElement?): Boolean = when (container) {
        is MamlArray -> container.lastChild.elementType == MamlTypes.RBRACKET
        is MamlObject -> container.lastChild.elementType == MamlTypes.RBRACE
        else -> false
    }

    /**
     * Whether [element] is an entry that ends where it should, so that without the comma after it the next
     * entry cannot join it: a value that is not a broken word or an unclosed container, or a key value with
     * its colon and such a value. An error deeper inside, in a closed container, does not matter.
     */
    private fun isCompleteEntry(element: PsiElement?): Boolean = when (element) {
        is MamlInvalidValue, is MamlIdentifierLiteral -> false
        is MamlContainer -> isClosed(element)
        is MamlValue -> true
        is MamlKeyValue -> MamlPsiUtil.hasColon(element) && element.children.none { it is PsiErrorElement } &&
            isCompleteEntry(element.value)
        else -> false
    }

    private fun commaBetween(entry: PsiElement, next: PsiElement): PsiElement? =
        generateSequence(entry.nextSibling) { it.nextSibling }
            .takeWhile { it != next }
            .firstOrNull { it.elementType == MamlTypes.COMMA }

    /** Whether the line break after [anchor], with the whitespace it replaces, lies inside [range]. */
    private fun lineBreakFits(anchor: PsiElement, range: TextRange): Boolean {
        val following = PsiTreeUtil.nextLeaf(anchor)
        val end = if (following is PsiWhiteSpace) following.textRange.endOffset else anchor.textRange.endOffset
        return range.startOffset <= anchor.textRange.endOffset && end <= range.endOffset
    }

    private fun lineBreakAfter(anchor: PsiElement) {
        val following = PsiTreeUtil.nextLeaf(anchor)
        if (following is PsiWhiteSpace) {
            following.node.treeParent.replaceChild(following.node, ASTFactory.whitespace("\n"))
        } else {
            anchor.node.treeParent.addChild(ASTFactory.whitespace("\n"), anchor.node.treeNext)
        }
    }

    private val COMMA = TokenSet.create(MamlTypes.COMMA)
    private val OPENING = TokenSet.create(MamlTypes.LBRACKET, MamlTypes.LBRACE)
    private val CLOSING = TokenSet.create(MamlTypes.RBRACKET, MamlTypes.RBRACE)
}
