package com.davidseptimus.maml.editor

import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlObject
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.settings.MamlSettings
import com.intellij.lang.ASTNode
import com.intellij.lang.folding.FoldingBuilderEx
import com.intellij.lang.folding.FoldingDescriptor
import com.intellij.openapi.editor.Document
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.TextRange
import com.intellij.openapi.util.text.StringUtil
import com.intellij.psi.PsiElement
import com.intellij.psi.TokenType
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.elementType

class MamlFoldingBuilder : FoldingBuilderEx(), DumbAware {

    override fun buildFoldRegions(
        root: PsiElement,
        document: Document,
        quick: Boolean
    ): Array<FoldingDescriptor> {
        val descriptors = mutableListOf<FoldingDescriptor>()

        // Fold objects
        PsiTreeUtil.findChildrenOfType(root, MamlObject::class.java).forEach { obj ->
            val range = obj.textRange
            if (isMultiLine(range, document)) {
                descriptors.add(FoldingDescriptor(obj.node, range))
            }
        }

        // Fold arrays
        PsiTreeUtil.findChildrenOfType(root, MamlArray::class.java).forEach { array ->
            val range = array.textRange
            if (isMultiLine(range, document)) {
                descriptors.add(FoldingDescriptor(array.node, range))
            }
        }

        // Fold multiline strings
        PsiTreeUtil.findChildrenOfType(root, PsiElement::class.java).forEach { element ->
            if (element.node.elementType == MamlTypes.MULTILINE_STRING) {
                val range = element.textRange
                if (isMultiLine(range, document)) {
                    descriptors.add(FoldingDescriptor(element.node, range))
                }
            }
        }

        // Fold consecutive comment blocks
        foldCommentBlocks(root, document, descriptors)

        return descriptors.toTypedArray()
    }

    /**
     * Folds runs of comments that are siblings separated only by a single line break, so a fold
     * never hides code or a blank line between comments. A run starts only at a comment that
     * begins its line, so a comment trailing code never folds the lines below it.
     */
    private fun foldCommentBlocks(
        root: PsiElement,
        document: Document,
        descriptors: MutableList<FoldingDescriptor>
    ) {
        val inBlock = HashSet<PsiElement>()
        PsiTreeUtil.findChildrenOfType(root, PsiElement::class.java).forEach { first ->
            if (first.elementType != MamlTypes.COMMENT || !inBlock.add(first) || !startsLine(first, document)) return@forEach
            var last: PsiElement = first
            while (true) {
                var lineBreaks = 0
                var next = last.nextSibling
                while (next != null && next.elementType == TokenType.WHITE_SPACE) {
                    lineBreaks += StringUtil.countNewLines(next.text)
                    next = next.nextSibling
                }
                if (next == null || next.elementType != MamlTypes.COMMENT || lineBreaks != 1) break
                inBlock.add(next)
                last = next
            }
            if (last !== first) {
                descriptors.add(FoldingDescriptor(first.node, TextRange(first.textRange.startOffset, last.textRange.endOffset)))
            }
        }
    }

    private fun startsLine(element: PsiElement, document: Document): Boolean {
        val start = element.textRange.startOffset
        val lineStart = document.getLineStartOffset(document.getLineNumber(start))
        return document.charsSequence.subSequence(lineStart, start).isBlank()
    }

    private fun isMultiLine(range: TextRange, document: Document): Boolean {
        val startLine = document.getLineNumber(range.startOffset)
        val endLine = document.getLineNumber(range.endOffset)
        return endLine > startLine
    }

    override fun getPlaceholderText(node: ASTNode): String {
        return when (node.elementType) {
            MamlTypes.OBJECT -> "{...}"
            MamlTypes.ARRAY -> "[...]"
            MamlTypes.MULTILINE_STRING -> getMultilineStringPlaceholder(node)
            MamlTypes.COMMENT -> getCommentPlaceholder(node)
            else -> "..."
        }
    }

    private fun getMultilineStringPlaceholder(node: ASTNode): String {
        val settings = MamlSettings.getInstance()
        val text = node.text

        // Remove the triple quotes
        val content = text.removePrefix("\"\"\"").removeSuffix("\"\"\"")

        // Get the first line
        val firstLine = content.lines().firstOrNull()?.trim() ?: ""

        if (firstLine.isEmpty()) {
            return "\"\"\"...\"\"\""
        }

        // Take first N words
        val preview = firstLine.split(Regex("\\s+"))
            .take(settings.multilineStringPreviewWords.coerceIn(PREVIEW_WORDS_RANGE))
            .joinToString(" ")

        return "\"\"\"$preview...\"\"\""
    }

    private fun getCommentPlaceholder(node: ASTNode): String {
        val settings = MamlSettings.getInstance()
        val text = node.text

        // Get the first line of the comment block
        val firstLine = text.lines().firstOrNull() ?: return "# ..."

        // Remove the # and any leading whitespace
        val content = firstLine.removePrefix("#").trim()

        if (content.isEmpty()) {
            return "# ..."
        }

        // Take first N words
        val preview = content.split(Regex("\\s+"))
            .take(settings.commentPreviewWords.coerceIn(PREVIEW_WORDS_RANGE))
            .joinToString(" ")

        return "# $preview..."
    }

    override fun isCollapsedByDefault(node: ASTNode): Boolean {
        // Don't collapse anything by default
        return false
    }

    companion object {
        val PREVIEW_WORDS_RANGE = 1..50
    }
}
