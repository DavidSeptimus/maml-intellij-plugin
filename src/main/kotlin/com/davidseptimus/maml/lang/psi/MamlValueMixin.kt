package com.davidseptimus.maml.lang.psi

import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiReference
import com.intellij.psi.impl.source.resolve.reference.ReferenceProvidersRegistry

abstract class MamlValueMixin(node: ASTNode) : ASTWrapperPsiElement(node), MamlValueElement {

    /** File and web references from [com.davidseptimus.maml.references.MamlStringReferenceContributor]. */
    override fun getReferences(): Array<PsiReference> = ReferenceProvidersRegistry.getReferencesFromProviders(this)

    /**
     * A string value is named by its value, escaped onto one line as a quoted string would spell it; containers and
     * other literals have no name.
     */
    override fun getName(): String? = stringValue?.let(MamlStringUtil::escape)

    /**
     * The value as written, without checking it against the spec (an empty raw string is ""; see
     * [MamlStringUtil.rawStringValue] for the strict reading). Both string tokens are closed: an unclosed one is a
     * [MamlInvalidValue]. A raw string drops the line break right after its opening quotes; a quoted string keeps
     * a malformed escape as written.
     */
    override val stringValue: String?
        get() = when (this) {
            is MamlStringLiteral -> MamlStringUtil.unescape(text.substring(1, text.length - 1))
            is MamlRawStringLiteral -> text.substring(3, text.length - 3).removePrefix("\n")
            else -> null
        }
}
