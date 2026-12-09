package com.davidseptimus.maml.editor

import com.davidseptimus.maml.lang.MamlLanguage
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.lang.BracePair
import com.intellij.lang.PairedBraceMatcher
import com.intellij.psi.PsiFile
import com.intellij.psi.tree.IElementType

class MamlBraceMatcher : PairedBraceMatcher {
    override fun getPairs() = PAIRS

    override fun isPairedBracesAllowedBeforeType(lbraceType: IElementType, contextType: IElementType?): Boolean = true

    override fun getCodeConstructStart(file: PsiFile, openingBraceOffset: Int): Int
            = openingBraceOffset

}

private val PAIRS: Array<BracePair> = arrayOf(
    // Needed. Grammar-Kit's error recovery counts nesting using only pairs[0] of this matcher
    // (GeneratedParserUtilBase.exit_section_impl_ and parseAsTree). A pair of token types the lexer never produces keeps it from
    // treating real braces as nesting, so recovery is governed by the grammar's recoverWhile rules alone.
    // The TOML plugin's TomlBraceMatcher uses the same trick.
    BracePair(IElementType("FAKE_L_BRACE", MamlLanguage), IElementType("FAKE_L_BRACE", MamlLanguage), true),
    BracePair(MamlTypes.LBRACKET, MamlTypes.RBRACKET, false),
    BracePair(MamlTypes.LBRACE, MamlTypes.RBRACE, true)
)