package com.davidseptimus.maml.navigation

import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.lang.psi.MamlFile
import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlValue
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.ide.actions.QualifiedNameProvider
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.PsiFile

/**
 * Copy Reference gives the structural path of the key or array item at the caret, in the JSON plugin's
 * format: decoded key names joined by dots, array indices in brackets, and a leading `$` before a bracket
 * (`a.list[1].c`, `$[0].id`).
 *
 * A name that MAML would need to quote ([MamlIdentifiers.isValidUnquotedKey] is false: it has a `.`, a `[`, a space,
 * a quote or anything but letters, digits, `_` and `-`) is written in brackets as a MAML quoted string, so the path
 * stays unambiguous: `{ "a.b": { c: 1 } }` gives `$["a.b"].c`, while `{ a: { b: { c: 1 } } }` gives `a.b.c`. The JSON
 * plugin writes such names as they are, so this is the one place the formats differ.
 *
 * A key in a stray object, under an invalid key or under a key whose name is not known
 * ([com.davidseptimus.maml.lang.psi.MamlNamedElement.isNameKnown]) has no path, as in [MamlPsiUtil.structuralPath].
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
                current is MamlKeyValue -> steps.add(nameStep(current.key?.takeIf { it.isNameKnown }?.name ?: return null))
                current is MamlValue && parent is MamlArray -> steps.add("[" + parent.valueList.indexOf(current) + "]")
                current is MamlValue && parent is PsiErrorElement -> return null
            }
            current = parent
        }
        if (steps.isEmpty()) return null
        val path = steps.asReversed().joinToString("")
        return if (path.startsWith("[")) "$$path" else path.removePrefix(".")
    }

    private fun nameStep(name: String): String =
        if (MamlIdentifiers.isValidUnquotedKey(name)) ".$name" else "[" + MamlStringUtil.toQuotedString(name) + "]"

    override fun qualifiedNameToElement(fqn: String, project: Project): PsiElement? = null
}
