package com.davidseptimus.maml.lang.psi

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiReference
import com.intellij.psi.impl.source.tree.LeafPsiElement
import com.intellij.psi.search.LocalSearchScope
import com.intellij.psi.search.SearchScope
import com.intellij.util.IncorrectOperationException

/**
 * Mixin implementation for MAML keys that provides rename support and references.
 *
 * A key is its own declaration. Its usages are the other keys at its structural path in its file
 * ([MamlPsiUtil.keysAtSamePath]), which rename and Find Usages work on.
 */
abstract class MamlKeyMixin(node: ASTNode) : ASTWrapperPsiElement(node), MamlNamedElement {

    /**
     * The key's name: the text of an unquoted key, or the unescaped content of a quoted one. This is the one place
     * that decodes a key's name.
     */
    override fun getName(): String = when {
        isUnterminated -> MamlStringUtil.unescape(text.substring(1))
        isQuoted -> MamlStringUtil.unescape(text.substring(1, text.length - 1))
        else -> text
    }

    override val isQuoted: Boolean
        get() = node.firstChildNode?.elementType.let { it == MamlTypes.STRING || it == MamlTypes.UNTERMINATED_STRING }

    override val isUnterminated: Boolean
        get() = node.firstChildNode?.elementType == MamlTypes.UNTERMINATED_STRING

    override fun setName(name: String): MamlNamedElement {
        // A key is a single token: STRING, UNTERMINATED_STRING, or one of MamlIdentifiers.UNQUOTED_KEY_TOKENS
        val keyNode = node.firstChildNode

        // An unterminated key runs to the end of the line; replacing it would delete the rest of the line.
        if (isUnterminated) {
            throw IncorrectOperationException(MamlBundle.message("refactoring.rename.unterminated.key"))
        }
        // The decoded name keeps an invalid escape as written; writing it back would escape its backslash.
        if (isQuoted && MamlStringUtil.quotedStringValue(keyNode.text) == null) {
            throw IncorrectOperationException(MamlBundle.message("refactoring.rename.invalid.escape"))
        }

        if (keyNode is LeafPsiElement) {
            // Keep the key's quoting style, but quote any name that cannot be written unquoted.
            val canUnquote = MamlIdentifiers.unquotedKeyTokenType(name, this) != null
            val newText = if (isQuoted || !canUnquote) {
                "\"${MamlStringUtil.escape(name)}\""
            } else {
                name
            }
            // A parsed token, so the new key gets the type the lexer gives it (STRING, IDENTIFIER, NUMBER...).
            MamlPsiUtil.replaceVerbatim(keyNode, MamlElementFactory.createKey(project, newText).firstChild.node)
        }

        return this
    }

    override fun getNameIdentifier(): PsiElement? = firstChild

    override fun getUseScope(): SearchScope = LocalSearchScope(containingFile)

    // A key with no closing quote runs to the end of the line, so it refers to nothing and is never a rename
    // usage of a key with the same name (its setName refuses).
    override fun getReference(): PsiReference? {
        if (isUnterminated) return null
        return MamlKeyReference(this as MamlKey)
    }

    override fun getReferences(): Array<PsiReference> {
        val ref = reference
        return if (ref != null) arrayOf(ref) else PsiReference.EMPTY_ARRAY
    }
}

/**
 * A key's reference to itself, which makes it a usage of the other keys at its structural path. It ranges
 * over the text inside the quotes, while its canonical text is the decoded name, as JSON's
 * `JsonPropertyNameReference` does.
 */
class MamlKeyReference(private val key: MamlKey) : PsiReference {

    override fun getElement(): PsiElement = key

    override fun getRangeInElement(): TextRange {
        // For quoted strings, reference the text inside the quotes
        val text = key.text
        return if (text.startsWith("\"") && text.endsWith("\"")) {
            TextRange(1, text.length - 1)
        } else {
            TextRange(0, text.length)
        }
    }

    override fun resolve(): PsiElement {
        return key
    }

    override fun getCanonicalText(): String {
        return key.name
    }

    override fun handleElementRename(newElementName: String): PsiElement {
        return key.setName(newElementName)
    }

    override fun bindToElement(element: PsiElement): PsiElement {
        return key
    }

    override fun isReferenceTo(element: PsiElement): Boolean =
        element is MamlKey && element != key && MamlPsiUtil.isAtSamePath(key, element)

    override fun isSoft(): Boolean {
        // Soft references don't cause errors if unresolved
        return true
    }
}