package com.davidseptimus.maml.formatter

import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.lang.MamlLanguage
import com.davidseptimus.maml.lang.psi.MamlIncompleteKeyValue
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.application.options.CodeStyle
import com.intellij.lang.ASTNode
import com.intellij.openapi.util.TextRange
import com.intellij.psi.impl.source.codeStyle.CodeEditUtil
import com.intellij.psi.impl.source.codeStyle.PreFormatProcessor
import com.intellij.psi.impl.source.tree.LeafPsiElement

/**
 * Pre-format processor that modifies key quoting based on the configured style.
 *
 * Supports three modes:
 * 1. DO_NOT_MODIFY: Leaves keys as-is
 * 2. REMOVE_QUOTES: Unquotes string keys that can be safely represented as identifiers
 * 3. ADD_QUOTES: Quotes all identifier keys as strings
 *
 * A quoted string key is unquoted only when its content is a valid unquoted key
 * (see [MamlIdentifiers.isValidUnquotedKey]): all-digit names and keywords are, `1.5` is not.
 *
 * Examples:
 * ```
 * REMOVE_QUOTES:
 *   "simple-key": value  -> simple-key: value
 *   "hello_world": 123   -> hello_world: 123
 *   "200": value         -> 200: value
 *   "1.5": value         -> "1.5": value   (kept quoted - not an identifier)
 *
 * ADD_QUOTES:
 *   simple-key: value    -> "simple-key": value
 *   hello_world: 123     -> "hello_world": 123
 * ```
 */
class MamlKeyFormatter : PreFormatProcessor {

    override fun process(element: ASTNode, range: TextRange): TextRange {
        val psi = element.psi
        val file = psi.containingFile ?: return range

        if (!file.language.isKindOf(MamlLanguage)) {
            return range
        }

        val customSettings = CodeStyle.getCustomSettings(file, MamlCodeStyleSettings::class.java)
        val quotingStyle =
            MamlCodeStyleSettings.KeyQuotingStyle.entries.find { it.id == customSettings.KEY_QUOTING_STYLE }
                ?: MamlCodeStyleSettings.KeyQuotingStyle.DO_NOT_MODIFY

        when (quotingStyle) {
            MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES -> {
                unquoteKeys(element)
            }

            MamlCodeStyleSettings.KeyQuotingStyle.ADD_QUOTES -> {
                quoteKeys(element)
            }

            else -> {}
        }

        return TextRange.create(element.startOffset, element.startOffset + element.textLength)
    }

    private fun unquoteKeys(node: ASTNode) {
        var child = node.firstChildNode
        while (child != null) {
            val next = child.treeNext

            if (child.elementType == MamlTypes.STRING && child.psi.parent is MamlKey) {
                tryUnquoteKey(node, child)
            } else {
                // Recursively process children
                unquoteKeys(child)
            }

            child = next
        }
    }

    /**
     * Attempts to unquote a string key if it can be safely represented as an identifier.
     */
    private fun tryUnquoteKey(parent: ASTNode, stringNode: ASTNode) {
        if (stringNode !is LeafPsiElement) {
            return
        }

        val text = stringNode.text
        if (!text.startsWith("\"") || !text.endsWith("\"")) {
            return
        }

        // Extract the content between quotes
        val content = text.substring(1, text.length - 1)

        val incomplete = stringNode.psi.parent?.parent is MamlIncompleteKeyValue
        val tokenType = MamlIdentifiers.unquotedKeyTokenType(content, incomplete)
        if (tokenType != null) {
            // Replace the quoted string with the token the lexer reads for the content
            val identifierNode = LeafPsiElement(tokenType, content)
            CodeEditUtil.setNodeGenerated(identifierNode, true)
            parent.replaceChild(stringNode, identifierNode)
        }
    }

    /**
     * Converts all unquoted keys to quoted string keys.
     */
    private fun quoteKeys(node: ASTNode) {
        var child = node.firstChildNode
        while (child != null) {
            val next = child.treeNext

            if (child.elementType in MamlIdentifiers.UNQUOTED_KEY_TOKENS && child.psi.parent is MamlKey) {
                tryQuoteKey(node, child)
            } else {
                // Recursively process children
                quoteKeys(child)
            }

            child = next
        }
    }

    /**
     * Attempts to quote an identifier key as a string.
     */
    private fun tryQuoteKey(parent: ASTNode, identifierNode: ASTNode) {
        if (identifierNode !is LeafPsiElement) {
            return
        }

        val content = identifierNode.text
        val quotedString = "\"$content\""

        // Replace the identifier with a quoted string
        val stringNode = LeafPsiElement(MamlTypes.STRING, quotedString)
        CodeEditUtil.setNodeGenerated(stringNode, true)
        parent.replaceChild(identifierNode, stringNode)
    }
}