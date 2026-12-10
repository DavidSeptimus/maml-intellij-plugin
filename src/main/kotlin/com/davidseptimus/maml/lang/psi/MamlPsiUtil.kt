// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.davidseptimus.maml.lang.psi

import com.intellij.lang.ASTFactory
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiElement
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.TokenSet
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.elementType

object MamlPsiUtil {
    fun hasElementType(node: ASTNode, type: IElementType): Boolean =
        node.elementType == type

    fun hasElementType(node: ASTNode, vararg types: IElementType): Boolean =
        types.contains(node.elementType)

    fun hasElementType(node: ASTNode, types: TokenSet): Boolean =
        types.contains(node.elementType)

    /** Whether [keyValue] has its colon. A key typed without one yet is a key value too (PAR-5). */
    fun hasColon(keyValue: MamlKeyValue): Boolean = keyValue.node.findChildByType(MamlTypes.COLON) != null

    /**
     * The properties of [members]: its key values that have a colon. Features that work with property names
     * skip a key without its colon, as they skipped the incomplete key value it replaces.
     */
    fun properties(members: MamlMembers?): List<MamlKeyValue> = members?.keyValueList.orEmpty().filter(::hasColon)

    fun isPropertyValue(element: PsiElement): Boolean {
        val parent = element.parent
        return parent is MamlKeyValue && parent.value == element
    }

    fun isArrayItem(element: PsiElement): Boolean =
        element is MamlValue && element.parent is MamlItems

    fun container(element: PsiElement?): PsiElement? =
        PsiTreeUtil.getParentOfType(element, MamlArray::class.java, MamlObject::class.java)

    fun isPrimitiveValue(element: PsiElement): Boolean {
        return PRIMITIVE_VALUES.contains(element.node.elementType) || element.elementType == MamlTypes.STRING && element.parent is MamlValue
    }

    fun isEmptyContainer(element: PsiElement): Boolean {
        return when (element) {
            is MamlArray -> element.items?.valueList.isNullOrEmpty()
            is MamlObject -> element.members?.keyValueList.isNullOrEmpty()
            else -> {
                when (element.elementType) {
                    MamlTypes.RBRACKET -> element.prevSibling?.elementType == MamlTypes.LBRACKET
                    MamlTypes.RBRACE -> element.prevSibling?.elementType == MamlTypes.LBRACE
                    else -> false
                }
            }
        }
    }

    /** Replaces [element] with a token of [type] spelled [text], leaving the whitespace around it alone. */
    fun replaceWithToken(element: PsiElement, type: IElementType, text: String) {
        replaceVerbatim(element, ASTFactory.leaf(type, text))
    }

    /** Inserts a token of [type] spelled [text] right after [anchor], leaving the whitespace around it alone. */
    fun insertTokenAfter(anchor: PsiElement, type: IElementType, text: String) {
        withoutReformatting(anchor) { anchor.node.treeParent.addChild(ASTFactory.leaf(type, text), anchor.node.treeNext) }
    }

    /** Replaces [element] with [replacement], leaving the whitespace around it and inside it alone. */
    fun replaceVerbatim(element: PsiElement, replacement: ASTNode) {
        withoutReformatting(element) { element.node.treeParent.replaceChild(element.node, replacement) }
    }

    /**
     * Runs tree edits that the platform must not reformat afterwards. Inside a write command, or a ModCommand
     * update, the platform otherwise reformats the whitespace next to every node an edit adds.
     */
    fun withoutReformatting(context: PsiElement, edit: () -> Unit) {
        CodeStyleManager.getInstance(context.project).performActionWithFormatterDisabled(edit)
    }

    private val PRIMITIVE_VALUES = TokenSet.create(
        MamlTypes.MULTILINE_STRING,
        MamlTypes.NUMBER,
        MamlTypes.TRUE,
        MamlTypes.FALSE,
        MamlTypes.NULL
    )
}