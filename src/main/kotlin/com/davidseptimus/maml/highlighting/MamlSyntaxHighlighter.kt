package com.davidseptimus.maml.highlighting

import com.intellij.openapi.fileTypes.SyntaxHighlighterBase
import com.intellij.psi.tree.IElementType

class MamlSyntaxHighlighter: SyntaxHighlighterBase() {
    override fun getHighlightingLexer() = MamlHighlightingLexer()

    override fun getTokenHighlights(tokenType: IElementType?) =
        MamlSyntaxHighlighterColors.getTokenHighlights(tokenType)
}