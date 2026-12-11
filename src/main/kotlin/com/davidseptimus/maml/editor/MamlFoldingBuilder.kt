package com.davidseptimus.maml.editor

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
import com.intellij.psi.SyntaxTraverser

class MamlFoldingBuilder : FoldingBuilderEx(), DumbAware {

    override fun buildFoldRegions(
        root: PsiElement,
        document: Document,
        quick: Boolean
    ): Array<FoldingDescriptor> {
        val descriptors = mutableListOf<FoldingDescriptor>()
        val inCommentBlock = HashSet<ASTNode>()
        // One walk over the tree: objects, arrays and raw strings that span lines, and blocks of comments. A raw string
        // with no closing quotes folds too, up to the end of the file.
        for (node in SyntaxTraverser.astTraverser(root.node)) {
            when (node.elementType) {
                MamlTypes.OBJECT, MamlTypes.ARRAY, MamlTypes.MULTILINE_STRING, MamlTypes.UNTERMINATED_MULTILINE_STRING ->
                    if (isMultiLine(node.textRange, document)) descriptors.add(FoldingDescriptor(node, node.textRange))

                MamlTypes.COMMENT -> foldCommentBlock(node, document, inCommentBlock)?.let(descriptors::add)
            }
        }
        return descriptors.toTypedArray()
    }

    /**
     * Folds the run of comments that starts at [first]: comments that are siblings separated only by a single line
     * break, so a fold never hides code or a blank line between comments. A run starts only at a comment that
     * begins its line, so a comment trailing code never folds the lines below it. [inBlock] holds the comments of
     * the runs found so far, which start no run of their own.
     */
    private fun foldCommentBlock(first: ASTNode, document: Document, inBlock: MutableSet<ASTNode>): FoldingDescriptor? {
        if (!inBlock.add(first) || !startsLine(first, document)) return null
        var last = first
        while (true) {
            var lineBreaks = 0
            var next = last.treeNext
            while (next != null && next.elementType == TokenType.WHITE_SPACE) {
                lineBreaks += StringUtil.countNewLines(next.chars)
                next = next.treeNext
            }
            if (next == null || next.elementType != MamlTypes.COMMENT || lineBreaks != 1) break
            inBlock.add(next)
            last = next
        }
        if (last === first) return null
        return FoldingDescriptor(first, TextRange(first.startOffset, last.textRange.endOffset))
    }

    private fun startsLine(node: ASTNode, document: Document): Boolean {
        val start = node.startOffset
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
            MamlTypes.MULTILINE_STRING, MamlTypes.UNTERMINATED_MULTILINE_STRING -> getMultilineStringPlaceholder(node)
            MamlTypes.COMMENT -> getCommentPlaceholder(node)
            else -> "..."
        }
    }

    private fun getMultilineStringPlaceholder(node: ASTNode): String {
        val settings = MamlSettings.getInstance()
        // A raw string with no closing quotes shows none
        val closing = if (node.elementType == MamlTypes.MULTILINE_STRING) "\"\"\"" else ""

        // Remove the triple quotes; an unclosed raw string may end in one or two quotes of its own. An unclosed one runs
        // to the end of the file, so its lines are read lazily, up to the first with text.
        val content = node.chars.removePrefix("\"\"\"").let {
            if (closing.isEmpty()) it.removeSuffix("\"\"").removeSuffix("\"") else it.removeSuffix(closing)
        }

        // The first line with text, so a raw string that starts with a line break shows its first words too
        val firstLine = content.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.toString() ?: ""

        if (firstLine.isEmpty()) {
            return "\"\"\"...$closing"
        }

        // Take first N words
        val preview = firstLine.split(Regex("\\s+"))
            .take(settings.multilineStringPreviewWords.coerceIn(PREVIEW_WORDS_RANGE))
            .joinToString(" ")

        return "\"\"\"$preview...$closing"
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
