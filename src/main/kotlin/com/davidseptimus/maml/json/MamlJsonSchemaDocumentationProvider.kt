package com.davidseptimus.maml.json

import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.jetbrains.jsonSchema.ide.JsonSchemaService
import com.jetbrains.jsonSchema.impl.JsonSchemaDocumentationProvider

/**
 * Schema documentation for MAML. The lookup is the platform's; MAML only makes every caret
 * position a documentation target when a schema is bound, so values and keys both get docs.
 */
class MamlJsonSchemaDocumentationProvider : JsonSchemaDocumentationProvider() {
    override fun getCustomDocumentationElement(
        editor: Editor,
        file: PsiFile,
        contextElement: PsiElement?,
        targetOffset: Int,
    ): PsiElement? = contextElement?.takeIf { JsonSchemaService.Impl.get(file.project).getSchemaObject(file) != null }
}
