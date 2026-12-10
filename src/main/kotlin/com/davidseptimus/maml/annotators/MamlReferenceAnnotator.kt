package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.highlighting.MamlTokenAttributes
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.lang.psi.MamlValue
import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.TextRange
import com.intellij.psi.ElementManipulators
import com.intellij.psi.PsiElement
import com.intellij.psi.impl.source.resolve.reference.impl.providers.FileReference
import com.intellij.psi.impl.source.tree.LeafPsiElement
import com.intellij.psi.util.elementType

/**
 * Annotator that highlights URLs and resolved file paths in string values and comments.
 */
class MamlReferenceAnnotator : Annotator, DumbAware {

    private val URL_PATTERN = Regex("https?://[^\\s\"']+|file://[^\\s\"']+")

    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        when {
            element is MamlValue -> annotateValue(element, holder)
            element is LeafPsiElement && element.elementType == MamlTypes.COMMENT -> annotateComment(element, holder)
        }
    }

    private fun annotateValue(element: MamlValue, holder: AnnotationHolder) {
        val type = element.firstChild.elementType
        if (type != MamlTypes.STRING && type != MamlTypes.MULTILINE_STRING) return

        val range = ElementManipulators.getValueTextRange(element)
        val content = range.substring(element.text)
        val contentRange = range.shiftRight(element.textRange.startOffset)
        when {
            content.startsWith("http://") || content.startsWith("https://") || content.startsWith("file://") ->
                highlightAsUrl(holder, contentRange)
            element.references.filterIsInstance<FileReference>().lastOrNull()?.multiResolve(false)?.isNotEmpty() == true ->
                highlightAsFilePath(holder, contentRange)
        }
    }

    private fun annotateComment(element: LeafPsiElement, holder: AnnotationHolder) {
        val text = element.text
        val matches = URL_PATTERN.findAll(text)

        for (match in matches) {
            val startOffset = element.textRange.startOffset + match.range.first
            val endOffset = element.textRange.startOffset + match.range.last + 1
            val range = TextRange.create(startOffset, endOffset)

            highlightAsUrl(holder, range)
        }
    }

    private fun highlightAsUrl(holder: AnnotationHolder, range: TextRange) {
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
            .range(range)
            .textAttributes(MamlTokenAttributes.URL)
            .create()
    }

    private fun highlightAsFilePath(holder: AnnotationHolder, range: TextRange) {
        holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
            .range(range)
            .textAttributes(MamlTokenAttributes.FILE_PATH)
            .create()
    }
}
