package com.davidseptimus.maml.util

import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlObject
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.lang.ASTFactory
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.psi.tree.TokenSet
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.elementType

/**
 * Line breaks and commas between the entries of MAML arrays and objects.
 *
 * The editing functions change whitespace and commas in place, so comments and error nodes stay where they are.
 */
object MamlSpacingUtil {

    /**
     * Check if two elements are on the same line.
     */
    fun areSameLine(first: PsiElement, second: PsiElement): Boolean {
        var current: PsiElement? = first.nextSibling
        while (current != null && current != second) {
            if (current is PsiWhiteSpace && current.text.contains('\n')) {
                return false
            }
            current = current.nextSibling
        }
        return true
    }

    /**
     * Check if there's a comma between two elements.
     */
    fun hasCommaBetween(first: PsiElement, second: PsiElement): Boolean {
        var current: PsiElement? = first.nextSibling
        while (current != null && current != second) {
            if (current.elementType == MamlTypes.COMMA) {
                return true
            }
            current = current.nextSibling
        }
        return false
    }

    /**
     * Get all consecutive element pairs in an array.
     * Returns a list of pairs (current, next) for all adjacent values.
     */
    fun getArrayValuePairs(array: MamlArray): List<Pair<PsiElement, PsiElement>> {
        val items = array.items ?: return emptyList()
        val values = items.valueList
        if (values.size < 2) return emptyList()

        return values.zipWithNext()
    }

    /**
     * Get all consecutive element pairs in an object.
     * Returns a list of pairs (current, next) for all adjacent key-values.
     */
    fun getObjectKeyValuePairs(obj: MamlObject): List<Pair<PsiElement, PsiElement>> {
        val members = obj.members ?: return emptyList()
        val keyValues = members.keyValueList
        if (keyValues.size < 2) return emptyList()

        return keyValues.zipWithNext()
    }

    /** The commas of [container] itself, not those of the containers nested in it. */
    fun ownCommas(container: PsiElement): List<PsiElement> =
        body(container)?.node?.getChildren(COMMA)?.map { it.psi }.orEmpty()

    /**
     * The entries of [container]: values, key-values, incomplete key-values and non-empty error nodes,
     * without the comments and commas between them.
     */
    fun entries(container: PsiElement): List<PsiElement> =
        body(container)?.children?.filter { it.textLength > 0 }.orEmpty()

    /**
     * Puts each entry of [container] on its own line, and the closing bracket too: a line break goes after
     * the opening bracket, after the comma (or the entry) that ends each entry sharing a line with the next one,
     * and before the closing bracket. Nested containers are left as they are. Fix the indentation afterwards
     * with [adjustIndent].
     */
    fun breakOntoLines(container: PsiElement) {
        val entries = entries(container)
        val open = container.firstChild
        if (entries.isEmpty() || open.elementType !in OPENING) return
        val text = container.text
        val base = container.textRange.startOffset
        fun sameLine(before: PsiElement, after: PsiElement): Boolean =
            '\n' !in text.substring(before.textRange.endOffset - base, after.textRange.startOffset - base)

        val anchors = mutableListOf<PsiElement>()
        if (sameLine(open, entries.first())) anchors += open
        for ((entry, next) in entries.zipWithNext()) {
            if (sameLine(entry, next)) anchors += commaBetween(entry, next) ?: entry
        }
        val close = container.lastChild
        val last = ownCommas(container).lastOrNull()?.takeIf { it.textRange.startOffset > entries.last().textRange.startOffset }
            ?: entries.last()
        if (close.elementType in CLOSING && sameLine(last, close)) anchors += last

        MamlPsiUtil.withoutReformatting(container) { anchors.asReversed().forEach(::lineBreakAfter) }
    }

    /**
     * Deletes the commas of [container] itself, and the line break after a comma that sits on a line of its own.
     * Entries that share a line need [breakOntoLines] first.
     */
    fun removeOwnCommas(container: PsiElement) {
        val commas = ownCommas(container)
        MamlPsiUtil.withoutReformatting(container) {
            for (comma in commas) {
                val after = PsiTreeUtil.nextLeaf(comma)
                if (after is PsiWhiteSpace && after.isLineBreak() && PsiTreeUtil.prevLeaf(comma).isLineBreak()) {
                    after.node.treeParent.removeChild(after.node)
                }
                comma.node.treeParent.removeChild(comma.node)
            }
        }
    }

    private fun PsiElement?.isLineBreak(): Boolean = this is PsiWhiteSpace && '\n' in text

    /** Re-indents the lines of [element] without running the formatter's pre-processors. */
    fun adjustIndent(element: PsiElement) {
        CodeStyleManager.getInstance(element.project).adjustLineIndent(element.containingFile, element.textRange)
    }

    private fun body(container: PsiElement): PsiElement? = when (container) {
        is MamlArray -> container.items
        is MamlObject -> container.members
        else -> null
    }

    private fun commaBetween(entry: PsiElement, next: PsiElement): PsiElement? =
        generateSequence(entry.nextSibling) { it.nextSibling }
            .takeWhile { it != next }
            .firstOrNull { it.elementType == MamlTypes.COMMA }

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
