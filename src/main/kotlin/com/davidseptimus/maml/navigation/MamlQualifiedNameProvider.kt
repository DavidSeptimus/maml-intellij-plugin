package com.davidseptimus.maml.navigation

import com.davidseptimus.maml.lang.psi.MamlFile
import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlValue
import com.intellij.ide.actions.QualifiedNameProvider
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.PsiFile

/**
 * Copy Reference gives the structural path of the key or array item at the caret, in the JSON plugin's
 * format: decoded key names joined by dots, array indices in brackets, and a leading `$` before an index
 * (`a.list[1].c`, `$[0].id`). A key in a stray object or under an invalid key has no path, as in
 * [MamlPsiUtil.structuralPath].
 */
class MamlQualifiedNameProvider : QualifiedNameProvider {

    override fun adjustElementToCopy(element: PsiElement): PsiElement? = null

    override fun getQualifiedName(element: PsiElement): String? {
        if (element.containingFile !is MamlFile) return null
        val steps = ArrayList<String>()
        var current: PsiElement = element
        while (current !is PsiFile) {
            val parent = current.parent ?: break
            when {
                current is MamlKeyValue -> steps.add("." + (current.key?.name ?: return null))
                current is MamlValue && parent is MamlArray -> steps.add("[" + parent.valueList.indexOf(current) + "]")
                current is MamlValue && parent is PsiErrorElement -> return null
            }
            current = parent
        }
        if (steps.isEmpty()) return null
        val path = steps.asReversed().joinToString("")
        return if (path.startsWith("[")) "$$path" else path.removePrefix(".")
    }

    override fun qualifiedNameToElement(fqn: String, project: Project): PsiElement? = null
}
