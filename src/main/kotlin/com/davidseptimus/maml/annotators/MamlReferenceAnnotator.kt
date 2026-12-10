package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.highlighting.MamlHighlightingLexer
import com.davidseptimus.maml.highlighting.MamlTokenAttributes
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.lang.psi.MamlRawStringLiteral
import com.davidseptimus.maml.lang.psi.MamlStringLiteral
import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.paths.WebReference
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.TextRange
import com.intellij.psi.ElementManipulators
import com.intellij.psi.PsiElement
import com.intellij.psi.impl.source.resolve.reference.impl.providers.FileReference
import com.intellij.psi.impl.source.tree.LeafPsiElement
import com.intellij.psi.util.elementType

/**
 * Annotator that highlights URLs and resolved file paths in string values, following their references, and URLs
 * in comments.
 */
class MamlReferenceAnnotator : Annotator, DumbAware {

    private val URL_PATTERN = Regex("https?://[^\\s\"']+|file://[^\\s\"']+")

    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        when {
            element is MamlStringLiteral || element is MamlRawStringLiteral -> annotateValue(element, holder)
            element is LeafPsiElement && element.elementType == MamlTypes.COMMENT -> annotateComment(element, holder)
        }
    }

    private fun annotateValue(element: PsiElement, holder: AnnotationHolder) {
        val references = element.references
        val pieces by lazy { MamlHighlightingLexer.outsideEscapes(element, ElementManipulators.getValueTextRange(element)) }
        when {
            references.any { it is WebReference } -> pieces.forEach { highlightAsUrl(holder, it) }
            references.filterIsInstance<FileReference>().lastOrNull()?.multiResolve(false)?.isNotEmpty() == true ->
                pieces.forEach { highlightAsFilePath(holder, it) }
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
