// Copyright 2000-2023 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.davidseptimus.maml.lang.psi

import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.lang.ASTFactory
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.PsiFile
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.psi.tree.IElementType
import com.intellij.psi.tree.TokenSet
import com.intellij.psi.util.PsiTreeUtil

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
     * The key of [keyValue] when it is a property: it has a key and its colon. Features that work with property
     * names skip a key without its colon, as they skipped the incomplete key value it replaces, and an invalid
     * key ({ 😂: 1 }), which has no name.
     */
    fun propertyKey(keyValue: MamlKeyValue): MamlKey? = keyValue.key?.takeIf { hasColon(keyValue) }

    /** The properties of [obj]: its key values that have a [propertyKey]. */
    fun properties(obj: MamlObject?): List<MamlKeyValue> = obj?.keyValueList.orEmpty().filter { propertyKey(it) != null }

    /** The keys of the [properties] of [obj]. */
    fun propertyKeys(obj: MamlObject?): List<MamlKey> = obj?.keyValueList.orEmpty().mapNotNull(::propertyKey)

    /**
     * Whether [element] is the opening or closing bracket of the object or array it is in. A stray bracket that
     * recovery skipped is a child of the container too, but not its first child or its closer.
     */
    fun isOwnBracket(element: PsiElement): Boolean {
        val container = element.parent as? MamlContainer ?: return false
        val closer = if (container is MamlObject) MamlTypes.RBRACE else MamlTypes.RBRACKET
        return element == container.firstChild || element == container.lastChild && element.node.elementType == closer
    }

    /**
     * Whether [value] is a word with a character no token takes (`😂`, `+1`, `a😂b`), rather than a string with no
     * closing quote.
     */
    fun isInvalidWord(value: MamlInvalidValue): Boolean =
        value.node.firstChildNode.elementType.let { it != MamlTypes.UNTERMINATED_STRING && it != MamlTypes.UNTERMINATED_MULTILINE_STRING }

    /** Whether [value] is a raw string with no closing quotes, rather than a quoted string with no closing quote. */
    fun isUnterminatedRawString(value: MamlInvalidValue): Boolean =
        value.node.firstChildNode.elementType == MamlTypes.UNTERMINATED_MULTILINE_STRING

    fun isPropertyValue(element: PsiElement): Boolean {
        val parent = element.parent
        return parent is MamlKeyValue && parent.value == element
    }

    fun isArrayItem(element: PsiElement): Boolean =
        element is MamlValue && element.parent is MamlArray

    /**
     * The decoded names of the keys from the root down to [key], [key] included, with every array index
     * as null: in `[{ a: { b: 1 } }]` the path of `b` is `[null, "a", "b"]`. Null for a key inside a value
     * that only recovery placed (a stray object in `{ x: 1, { x: 2 } }`), and when [key] or a key above it
     * is no property ([propertyKey]: an invalid key, as in `{ 😂: { x: 1 } }`, or a key without its colon) or has no
     * known name ([MamlKey.isNameKnown]).
     */
    fun structuralPath(key: MamlKey): List<String?>? {
        val steps = ArrayList<String?>()
        var current: PsiElement = key
        while (current !is PsiFile) {
            val parent = current.parent ?: break
            when {
                current is MamlKeyValue -> {
                    val step = propertyKey(current)?.takeIf { it.isNameKnown } ?: return null
                    steps.add(step.name)
                }
                current is MamlValue && parent is MamlArray -> steps.add(null)
                current is MamlValue && parent is PsiErrorElement -> return null
            }
            current = parent
        }
        return steps.asReversed()
    }

    /**
     * The name of [key] to show on one line: its name, escaped, or for a key whose name is not known
     * ([MamlKey.isNameKnown]) its text as written inside the quotes, with any control character as its escape.
     */
    fun displayName(key: MamlKey): String {
        if (key.isNameKnown) return MamlStringUtil.escape(key.name)
        val written = if (key.isUnterminated) key.text.substring(1) else key.text.substring(1, key.text.length - 1)
        return written.map { if (MamlStringUtil.isControlCharacter(it)) MamlStringUtil.escape(it.toString()) else it.toString() }
            .joinToString("")
    }

    /** Whether [a] and [b] are keys at the same [structuralPath] in the same file. */
    fun isAtSamePath(a: MamlKey, b: MamlKey): Boolean =
        a.name == b.name && a.containingFile == b.containingFile && structuralPath(a)?.equals(structuralPath(b)) == true

    /** The keys other than [key] at its [structuralPath] in its file: what rename and Find Usages change and find. */
    fun keysAtSamePath(key: MamlKey): List<MamlKey> {
        val path = structuralPath(key) ?: return emptyList()
        return PsiTreeUtil.findChildrenOfType(key.containingFile, MamlKey::class.java)
            .filter { it != key && it.name == key.name && structuralPath(it) == path }
    }

    fun container(element: PsiElement?): MamlContainer? = PsiTreeUtil.getParentOfType(element, MamlContainer::class.java)

    /**
     * Replaces [element] with a token of [type] spelled [text], leaving the whitespace around it alone. When
     * [element] is a literal or its token, the literal's type follows the new token (a string becomes a raw
     * string). Returns the replacement: the literal, or the token where [element] is no literal.
     */
    fun replaceWithToken(element: PsiElement, type: IElementType, text: String): PsiElement {
        val leaf = ASTFactory.leaf(type, text)
        val literal = (element as? MamlValue ?: element.parent as? MamlValue)?.takeUnless { it is MamlContainer }
        val literalType = VALUE_TYPES[type]
        if (literal == null || literalType == null) {
            replaceVerbatim(element, leaf)
            return leaf.psi
        }
        if (literal.node.elementType == literalType) {
            replaceVerbatim(literal.firstChild, leaf)
            return literal
        }
        val replacement = ASTFactory.composite(literalType).apply { rawAddChildren(leaf) }
        replaceVerbatim(literal, replacement)
        return replacement.psi
    }

    /** The value type that holds each token a value can be. */
    private val VALUE_TYPES = mapOf(
        MamlTypes.STRING to MamlTypes.STRING_LITERAL,
        MamlTypes.MULTILINE_STRING to MamlTypes.RAW_STRING_LITERAL,
        MamlTypes.NUMBER to MamlTypes.NUMBER_LITERAL,
        MamlTypes.TRUE to MamlTypes.BOOLEAN_LITERAL,
        MamlTypes.FALSE to MamlTypes.BOOLEAN_LITERAL,
        MamlTypes.NULL to MamlTypes.NULL_LITERAL,
        MamlTypes.IDENTIFIER to MamlTypes.IDENTIFIER_LITERAL,
        MamlTypes.UNTERMINATED_STRING to MamlTypes.INVALID_VALUE,
        MamlTypes.UNTERMINATED_MULTILINE_STRING to MamlTypes.INVALID_VALUE,
    )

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
}
