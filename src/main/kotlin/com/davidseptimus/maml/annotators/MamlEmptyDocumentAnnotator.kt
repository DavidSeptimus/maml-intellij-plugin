package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlFile
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.TokenType

/**
 * Reports a file without a value: empty, blank, or comments only. The spec requires exactly one value
 * (`maml = ws-comment-newline value ws-comment-newline`).
 *
 * The parser accepts such a file, so its tree has no error element. The error is a zero-width mark after the
 * last comment, or at the start of a file with no comment, which is where the upstream parsers report it.
 * spec: https://maml.dev/spec/v0.1
 */
class MamlEmptyDocumentAnnotator : Annotator, DumbAware {

    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        if (element !is MamlFile) return
        val children = element.node.getChildren(null)
        if (!children.all { it.elementType == TokenType.WHITE_SPACE || it.elementType == MamlTypes.COMMENT }) return
        val end = children.lastOrNull { it.elementType == MamlTypes.COMMENT }?.textRange?.endOffset ?: 0
        holder.newAnnotation(HighlightSeverity.ERROR, MamlBundle.message("annotator.empty.document"))
            .range(TextRange.from(end, 0))
            .afterEndOfLine()
            .create()
    }
}
