package com.davidseptimus.maml.navigation

import com.davidseptimus.maml.lang.MamlLanguage
import com.davidseptimus.maml.lang.psi.MamlItems
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.intellij.lang.Language
import com.intellij.psi.PsiElement
import com.intellij.ui.breadcrumbs.BreadcrumbsProvider

/**
 * Breadcrumbs for keys and array items, modelled on JsonBreadcrumbsProvider. The platform also
 * builds sticky lines from these.
 */
class MamlBreadcrumbsProvider : BreadcrumbsProvider {

    override fun getLanguages(): Array<Language> = arrayOf(MamlLanguage)

    override fun acceptElement(element: PsiElement): Boolean =
        element is MamlKeyValue || MamlPsiUtil.isArrayItem(element)

    override fun getElementInfo(element: PsiElement): String = when (element) {
        is MamlKeyValue -> element.key.name.orEmpty()
        else -> (element.parent as MamlItems).valueList.indexOf(element).toString()
    }
}
