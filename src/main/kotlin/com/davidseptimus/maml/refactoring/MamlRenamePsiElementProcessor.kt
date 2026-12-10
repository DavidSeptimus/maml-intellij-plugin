package com.davidseptimus.maml.refactoring

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlObject
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.psi.PsiElement
import com.intellij.refactoring.rename.RenamePsiElementProcessor
import com.intellij.util.containers.MultiMap

/**
 * Reports a key rename that would collide with a key already in one of the renamed keys' objects. The keys
 * renamed are the key and its usages: the keys at its structural path ([MamlKeyReferencesSearcher]).
 */
class MamlRenamePsiElementProcessor : RenamePsiElementProcessor() {

    override fun canProcessElement(element: PsiElement): Boolean = element is MamlKey

    override fun findExistingNameConflicts(
        element: PsiElement,
        newName: String,
        conflicts: MultiMap<PsiElement, String>,
    ) {
        if (element !is MamlKey || element.name == newName) return
        val renamedObjects = (MamlPsiUtil.keysAtSamePath(element) + element).mapNotNullTo(LinkedHashSet()) { it.parent?.parent as? MamlObject }
        for (obj in renamedObjects) {
            val existing = MamlPsiUtil.propertyKeys(obj).firstOrNull { it.isNameKnown && it.name == newName } ?: continue
            conflicts.putValue(
                existing,
                MamlBundle.message("refactoring.rename.conflict.key.exists", MamlStringUtil.escape(newName)),
            )
        }
    }
}
