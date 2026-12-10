package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlInvalidValue
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlObject
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlValue
import com.davidseptimus.maml.util.MamlSpacingUtil
import com.intellij.psi.PsiElement

/**
 * The non-empty array or object that Expand Contents and Inline Contents act on from the token [leaf]:
 * the value of the key under the caret when that value is a container, otherwise the innermost container
 * around the caret. Null on a scalar value inside an object, on an empty container, and on anything that is
 * not a token.
 */
internal fun targetContainer(leaf: PsiElement): PsiElement? {
    if (leaf.firstChild != null) return null
    val key = leaf.parent as? MamlKey
    val ownValue = (key?.parent as? MamlKeyValue)?.value?.firstChild
    val target = if (ownValue is MamlArray || ownValue is MamlObject) {
        ownValue
    } else {
        val container = MamlPsiUtil.container(leaf) ?: return null
        if (container is MamlObject && (leaf.parent is MamlValue || leaf.parent is MamlInvalidValue)) return null
        container
    }
    return target.takeIf { MamlSpacingUtil.entries(it).isNotEmpty() }
}
