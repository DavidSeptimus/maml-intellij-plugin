package com.davidseptimus.maml.lang.psi

import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiReference
import com.intellij.psi.impl.source.tree.LeafPsiElement

/**
 * Mixin implementation for MAML keys that provides rename support and references.
 */
abstract class MamlKeyMixin(node: ASTNode) : ASTWrapperPsiElement(node), MamlNamedElement {

    /** The key's name: the text of an unquoted key, or the unescaped content of a quoted one. */
    override fun getName(): String {
        val string = node.findChildByType(MamlTypes.STRING) ?: return text
        return MamlStringUtil.unescape(string.text.removeSurrounding("\""))
    }

    override fun setName(name: String): MamlNamedElement {
        // Find the identifier or string token that contains the actual key name
        val keyNode = node.findChildByType(MamlTypes.IDENTIFIER)
            ?: node.findChildByType(MamlTypes.STRING)

        if (keyNode != null && keyNode is LeafPsiElement) {
            // Determine if the current key is quoted
            val currentText = keyNode.text
            val isQuoted = currentText.startsWith("\"") && currentText.endsWith("\"")

            // Keep the key's quoting style, but quote any name that cannot be written unquoted.
            val newText = if (isQuoted || !MamlIdentifiers.isValidUnquotedKey(name)) {
                "\"${MamlStringUtil.escape(name)}\""
            } else {
                name
            }
            // A parsed token, so an unquoted key that gains quotes becomes a STRING, not an IDENTIFIER.
            node.replaceChild(keyNode, MamlElementFactory.createKey(project, newText).firstChild.node)
        }

        return this
    }

    override fun getReference(): PsiReference? {
        return MamlKeyReference(this)
    }

    override fun getReferences(): Array<PsiReference> {
        val ref = reference
        return if (ref != null) arrayOf(ref) else PsiReference.EMPTY_ARRAY
    }
}

/**
 * Reference implementation for MAML keys that enables find usages and rename refactoring.
 */
class MamlKeyReference(private val key: MamlKeyMixin) : PsiReference {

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

    override fun isReferenceTo(element: PsiElement): Boolean {
        // A key references another key if they have the same name and are in the same file
        if (element !is MamlNamedElement) return false
        return element.name == key.name && element.containingFile == key.containingFile
    }

    override fun isSoft(): Boolean {
        // Soft references don't cause errors if unresolved
        return true
    }
}