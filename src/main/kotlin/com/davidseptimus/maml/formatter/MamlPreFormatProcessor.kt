package com.davidseptimus.maml.formatter

import com.davidseptimus.maml.lang.MamlLanguage
import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlObject
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.util.MamlKeyQuoting
import com.davidseptimus.maml.util.MamlSpacingUtil
import com.intellij.application.options.CodeStyle
import com.intellij.lang.ASTNode
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.SyntaxTraverser
import com.intellij.psi.impl.source.codeStyle.PreFormatProcessor
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.elementType

/**
 * The formatter options that change more than whitespace, applied before the formatter runs, in this order:
 * key quoting, comma removal, trailing comma removal, and the space after `#` in comments.
 *
 * The platform hands over the smallest node around the range to format and expects back the range grown or
 * shrunk by what changed ([PreFormatProcessor.process]). Every step changes text inside the range only, so
 * Reformat Selection leaves the rest of the file alone. The steps share one processor because, with formatter
 * markers enabled, the platform gives each processor the original range rather than the previous one's result,
 * so separate processors could not see each other's changes.
 */
class MamlPreFormatProcessor : PreFormatProcessor {

    override fun process(element: ASTNode, range: TextRange): TextRange {
        val file = element.psi.containingFile ?: return range
        if (!file.language.isKindOf(MamlLanguage)) return range
        val settings = CodeStyle.getCustomSettings(file, MamlCodeStyleSettings::class.java)

        val before = file.textLength
        val current = { range.grown(file.textLength - before) }
        // A step can delete the node itself when the range covers only a comma or a comment.
        val steps = listOf(::quoteKeys, ::removeCommas, ::removeTrailingCommas, ::spaceComments)
        for (step in steps) {
            if (!element.psi.isValid) break
            step(element, current, settings)
        }
        return current()
    }

    /**
     * REMOVE_QUOTES unquotes the keys that [MamlKeyQuoting.unquotedText] allows (`"simple-key"`, `"200"`; not
     * `"1.5"` or `"my key"`), as the "Unnecessarily quoted key" fix does. ADD_QUOTES quotes every unquoted key.
     */
    private fun quoteKeys(element: ASTNode, range: () -> TextRange, settings: MamlCodeStyleSettings) {
        val change: (MamlKey) -> Unit = when (settings.KEY_QUOTING_STYLE) {
            MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id -> MamlKeyQuoting::unquote
            MamlCodeStyleSettings.KeyQuotingStyle.ADD_QUOTES.id -> MamlKeyQuoting::quote
            else -> return
        }
        inRange(element, range(), MamlKey::class.java).forEach(change)
    }

    /**
     * With "remove commas" on, puts entries that share a line on lines of their own, then removes every comma
     * that has become unnecessary ([MamlSpacingUtil.isUnnecessaryComma]), as the "Unnecessary commas" fix does.
     * "Keep trailing commas" keeps those. The brackets stay where they are, for the wrapping options to place.
     */
    private fun removeCommas(element: ASTNode, range: () -> TextRange, settings: MamlCodeStyleSettings) {
        if (!settings.REMOVE_COMMAS) return
        for (container in containers(element, range())) MamlSpacingUtil.breakOntoLines(container, range(), brackets = false)
        val commas = inRange(element, range(), PsiElement::class.java)
            .filter { it.elementType == MamlTypes.COMMA && MamlSpacingUtil.isUnnecessaryComma(it) }
            .filterNot { settings.KEEP_TRAILING_COMMA && MamlSpacingUtil.isTrailingComma(it) }
        for (comma in commas.asReversed()) MamlSpacingUtil.removeComma(comma, range())
    }

    /** Unless "keep trailing commas" is on, removes the commas after the last entry, including those of `[1,,]`. */
    private fun removeTrailingCommas(element: ASTNode, range: () -> TextRange, settings: MamlCodeStyleSettings) {
        if (settings.KEEP_TRAILING_COMMA) return
        val commas = containers(element, range())
            .flatMap(MamlSpacingUtil::trailingCommas)
            .filter { range().contains(it.textRange) }
            .sortedByDescending { it.textRange.startOffset }
        for (comma in commas) MamlSpacingUtil.removeComma(comma, range())
    }

    /**
     * The "space after #" option: ANY leaves comments alone, AT_LEAST_ONE adds a space where there is none,
     * EXACTLY_ONE makes it a single space. A bare `#` and banners that start with `##` stay as written.
     */
    private fun spaceComments(element: ASTNode, range: () -> TextRange, settings: MamlCodeStyleSettings) {
        val option = settings.SPACE_AFTER_COMMENT_HASH
        if (option == CommentHashSpaceOptions.ANY.id) return
        for (comment in inRange(element, range(), PsiComment::class.java)) {
            val text = comment.text
            if (!text.startsWith('#') || text.length == 1 || text[1] == '#') continue
            val content = text.substring(1)
            val newText = when (option) {
                CommentHashSpaceOptions.AT_LEAST_ONE.id -> if (content[0] == ' ' || content[0] == '\t') text else "# $content"
                CommentHashSpaceOptions.EXACTLY_ONE.id -> content.trimStart(' ', '\t').let { if (it.isEmpty()) text else "# $it" }
                else -> text
            }
            if (newText != text) MamlPsiUtil.replaceWithToken(comment, MamlTypes.COMMENT, newText)
        }
    }

    /** The elements of type [type] in [element], itself included, that lie inside [range]. */
    private fun <T : PsiElement> inRange(element: ASTNode, range: TextRange, type: Class<T>): List<T> =
        SyntaxTraverser.psiTraverser(element.psi).filter(type).filter { range.contains(it.textRange) }.toList()

    /** The arrays and objects whose entries may lie in [range], last in the file first. */
    private fun containers(element: ASTNode, range: TextRange): List<PsiElement> {
        val inside = SyntaxTraverser.psiTraverser(element.psi)
            .filter { (it is MamlArray || it is MamlObject) && it.textRange.intersects(range) }.toList()
        val around = PsiTreeUtil.getParentOfType(element.psi, MamlArray::class.java, MamlObject::class.java)
        return (listOfNotNull(around) + inside).distinct().asReversed()
    }
}
