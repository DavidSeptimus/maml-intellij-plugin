package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.psi.MamlInvalidKey
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlValue
import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiWhiteSpace
import com.jetbrains.jsonSchema.ide.JsonSchemaService
import com.jetbrains.jsonSchema.impl.JsonSchemaDocumentationProvider

/**
 * Schema documentation for MAML. The lookup is the platform's; when a schema is bound, MAML makes
 * the token of a key or a scalar value under the caret the documentation target, so values get
 * docs as well as keys. Whitespace, comments and brackets keep the platform's default target.
 */
class MamlJsonSchemaDocumentationProvider : JsonSchemaDocumentationProvider() {
    override fun getCustomDocumentationElement(
        editor: Editor,
        file: PsiFile,
        contextElement: PsiElement?,
        targetOffset: Int,
    ): PsiElement? {
        if (contextElement == null || contextElement is PsiWhiteSpace || contextElement is PsiComment) return null
        val checkable = MamlJsonPsiWalker.findElementToCheck(contextElement)
        val onKeyOrScalar = checkable is MamlKey || checkable is MamlInvalidKey ||
            checkable is MamlValue && checkable.`object` == null && checkable.array == null
        if (!onKeyOrScalar) return null
        return contextElement.takeIf { JsonSchemaService.Impl.get(file.project).getSchemaObject(file) != null }
    }
}
