package com.davidseptimus.maml.navigation

import com.intellij.ide.actions.QualifiedNameProvider
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement

/**
 * Copy Reference gives the structural path of the key or array item at the caret in the format of the JSON plugin's
 * `JsonQualifiedNameProvider`: decoded key names joined by dots, array indices in brackets, and a leading `$` before a
 * bracket (`a.list[1].c`, `$[0].id`). It adds quoting for keys that are not identifiers: a name that MAML would need to
 * quote is written in brackets as a MAML quoted string, so the path stays unambiguous. `{ "a.b": { c: 1 } }` gives
 * `$["a.b"].c`, while `{ a: { b: { c: 1 } } }` gives `a.b.c`; the JSON plugin writes such names as they are.
 *
 * The path comes from [MamlValuePath.steps], which Copy mx Query shares; a key in a stray object, in or under a key
 * without its colon, or under an invalid key or a key whose name is not known has none.
 */
class MamlQualifiedNameProvider : QualifiedNameProvider {

    override fun adjustElementToCopy(element: PsiElement): PsiElement? = null

    override fun getQualifiedName(element: PsiElement): String? = MamlValuePath.steps(element)?.let(MamlValuePath::qualifiedName)

    override fun qualifiedNameToElement(fqn: String, project: Project): PsiElement? = null
}
