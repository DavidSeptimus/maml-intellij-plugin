package com.davidseptimus.maml.refactoring

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlKey
import com.intellij.lang.HelpID
import com.intellij.lang.findUsages.FindUsagesProvider
import com.intellij.psi.PsiElement

/** Find Usages of a key: the other keys at its structural path in its file ([MamlKeyReferencesSearcher]). */
class MamlFindUsagesProvider : FindUsagesProvider {

    override fun canFindUsagesFor(element: PsiElement): Boolean = element is MamlKey

    override fun getHelpId(element: PsiElement): String = HelpID.FIND_OTHER_USAGES

    override fun getType(element: PsiElement): String = if (element is MamlKey) MamlBundle.message("find.usages.type.key") else ""

    override fun getDescriptiveName(element: PsiElement): String = (element as? MamlKey)?.name.orEmpty()

    override fun getNodeText(element: PsiElement, useFullName: Boolean): String = getDescriptiveName(element)
}
