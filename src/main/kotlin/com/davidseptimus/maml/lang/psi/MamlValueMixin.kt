package com.davidseptimus.maml.lang.psi

import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiReference
import com.intellij.psi.impl.source.resolve.reference.ReferenceProvidersRegistry
import com.intellij.psi.impl.source.tree.LeafPsiElement

abstract class MamlValueMixin(node: ASTNode) : ASTWrapperPsiElement(node), MamlValueElement {

    /** File and web references from [com.davidseptimus.maml.references.MamlStringReferenceContributor]. */
    override fun getReferences(): Array<PsiReference> = ReferenceProvidersRegistry.getReferencesFromProviders(this)

    /** Only string values have a name; containers and other literals return null. */
    override fun getName(): String? = if (isStringLiteral()) ref else null

    private fun isStringLiteral(): Boolean {
        val child = firstChild
        return child is LeafPsiElement &&
            (child.elementType == MamlTypes.STRING || child.elementType == MamlTypes.MULTILINE_STRING)
    }

    override val ref: String
        get() = text.trim().removeSurrounding("\"")
}
