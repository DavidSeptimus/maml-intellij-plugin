package com.davidseptimus.maml.lang.psi

import com.intellij.extapi.psi.ASTWrapperPsiElement
import com.intellij.lang.ASTNode
import com.intellij.psi.PsiReference
import com.intellij.psi.impl.source.resolve.reference.ReferenceProvidersRegistry

abstract class MamlValueMixin(node: ASTNode) : ASTWrapperPsiElement(node), MamlValueElement {

    /** File and web references from [com.davidseptimus.maml.references.MamlStringReferenceContributor]. */
    override fun getReferences(): Array<PsiReference> = ReferenceProvidersRegistry.getReferencesFromProviders(this)

    /** Only string values have a name; containers and other literals return null. */
    override fun getName(): String? = if (this is MamlStringLiteral || this is MamlRawStringLiteral) ref else null

    override val ref: String
        get() = text.trim().removeSurrounding("\"")
}
