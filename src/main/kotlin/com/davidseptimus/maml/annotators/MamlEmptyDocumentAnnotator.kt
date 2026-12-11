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

class MamlEmptyDocumentAnnotator : Annotator, DumbAware {

    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        if (element !is MamlFile) return
        val children = element.node.getChildren(null)
        if (!children.all { it.elementType == TokenType.WHITE_SPACE || it.elementType == MamlTypes.COMMENT }) return
        val lastComment = children.lastOrNull { it.elementType == MamlTypes.COMMENT } ?: return
        holder.newAnnotation(HighlightSeverity.ERROR, MamlBundle.message("annotator.empty.document"))
            .range(TextRange.from(lastComment.textRange.endOffset, 0))
            .afterEndOfLine()
            .create()
    }
}
