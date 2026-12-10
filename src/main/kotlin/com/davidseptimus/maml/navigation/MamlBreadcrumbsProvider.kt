package com.davidseptimus.maml.navigation

import com.davidseptimus.maml.lang.MamlLanguage
import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.lang.Language
import com.intellij.psi.PsiElement
import com.intellij.ui.breadcrumbs.BreadcrumbsProvider

/** The platform builds sticky lines from these breadcrumbs too. */
class MamlBreadcrumbsProvider : BreadcrumbsProvider {

    override fun getLanguages(): Array<Language> = arrayOf(MamlLanguage)

    override fun acceptElement(element: PsiElement): Boolean =
        element is MamlKeyValue || MamlPsiUtil.isArrayItem(element)

    override fun getElementInfo(element: PsiElement): String = when (element) {
        // Escaped, as in the structure view, so that a name with a line break stays on one line.
        is MamlKeyValue -> element.key?.name?.let(MamlStringUtil::escape) ?: element.invalidKey?.text.orEmpty()
        else -> (element.parent as MamlArray).valueList.indexOf(element).toString()
    }
}
