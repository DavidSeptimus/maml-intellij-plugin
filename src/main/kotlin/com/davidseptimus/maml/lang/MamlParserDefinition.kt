package com.davidseptimus.maml.lang

import com.davidseptimus.maml.lang.parser.MamlParser
import com.davidseptimus.maml.lang.psi.MamlFile
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.lang.ASTNode
import com.intellij.lang.ParserDefinition
import com.intellij.lang.PsiParser
import com.intellij.lexer.Lexer
import com.intellij.openapi.project.Project
import com.intellij.psi.FileViewProvider
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.TokenType
import com.intellij.psi.tree.IFileElementType
import com.intellij.psi.tree.TokenSet

val WHITE_SPACES = TokenSet.create(TokenType.WHITE_SPACE)
val COMMENTS = TokenSet.create(MamlTypes.COMMENT)
val STRING_LITERALS = TokenSet.create(
    MamlTypes.STRING,
    MamlTypes.MULTILINE_STRING,
    MamlTypes.UNTERMINATED_STRING,
    MamlTypes.UNTERMINATED_MULTILINE_STRING,
)
val FILE = IFileElementType(MamlLanguage)


class MamlParserDefinition: ParserDefinition {
    override fun createLexer(project: Project?): Lexer {
        return MamlLexerAdapter()
    }

    override fun createParser(project: Project?): PsiParser {
        return MamlParser()
    }

    override fun getFileNodeType(): IFileElementType {
        return FILE
    }

    override fun getCommentTokens(): TokenSet {
        return COMMENTS
    }

    override fun getStringLiteralElements(): TokenSet {
        return STRING_LITERALS
    }

    override fun getWhitespaceTokens(): TokenSet {
        return WHITE_SPACES
    }

    override fun createElement(node: ASTNode?): PsiElement {
        return MamlTypes.Factory.createElement(node)
    }

    override fun createFile(viewProvider: FileViewProvider): PsiFile {
        return MamlFile(viewProvider)
    }

}