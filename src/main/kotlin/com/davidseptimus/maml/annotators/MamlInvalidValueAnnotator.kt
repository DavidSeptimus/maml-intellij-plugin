package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlIdentifierLiteral
import com.davidseptimus.maml.lang.psi.MamlInvalidKey
import com.davidseptimus.maml.lang.psi.MamlInvalidValue
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement

/**
 * Annotator that highlights invalid values in MAML files.
 * This includes:
 * - Partial/incomplete keywords (e.g., "fa" instead of "false"), which name the keyword they start
 * - Other bare words, which get a fix that wraps them in quotes
 * - Unterminated strings (e.g., "hello without closing quote), in a value or a key
 * - Unterminated raw strings (e.g., """hello with no closing triple quote)
 * - Invalid identifiers in value positions
 * - Words with a character no token takes (e.g., 😂, +1 or a😂b), as a value or as a key
 */
class MamlInvalidValueAnnotator : Annotator, DumbAware {

    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        if (element is MamlKey && element.isUnterminated) {
            holder.newAnnotation(HighlightSeverity.ERROR, MamlBundle.message("annotator.invalid.value.unterminated.string"))
                .range(element.textRange)
                .create()
            return
        }
        when {
            element is MamlInvalidKey -> {
                holder.newAnnotation(HighlightSeverity.ERROR, MamlBundle.message("annotator.invalid.key.characters", element.text))
                    .range(element.textRange)
                    .withFix(MamlQuoteInvalidKeyQuickFix(element))
                    .create()
            }

            element is MamlInvalidValue && MamlPsiUtil.isInvalidWord(element) -> {
                holder.newAnnotation(HighlightSeverity.ERROR, MamlBundle.message("annotator.invalid.value.characters", element.text))
                    .range(element.textRange)
                    .withFix(MamlWrapInQuotesQuickFix(element))
                    .create()
            }

            element is MamlIdentifierLiteral -> {
                val text = element.text
                val keyword = KEYWORDS.firstOrNull { it.startsWith(text, ignoreCase = true) }
                val message = if (keyword != null) {
                    MamlBundle.message("annotator.invalid.value.identifier", text, keyword)
                } else {
                    MamlBundle.message("annotator.invalid.value.identifier.generic", text)
                }

                holder.newAnnotation(HighlightSeverity.ERROR, message)
                    .range(element.textRange)
                    .withFix(MamlWrapInQuotesQuickFix(element))
                    .create()
            }

            // The token runs to the end of the file, so mark only the opening quotes.
            element is MamlInvalidValue && MamlPsiUtil.isUnterminatedRawString(element) -> {
                val start = element.textRange.startOffset
                holder.newAnnotation(HighlightSeverity.ERROR, MamlBundle.message("annotator.invalid.value.unterminated.raw.string"))
                    .range(TextRange(start, start + RAW_STRING_QUOTE.length))
                    .create()
            }

            element is MamlInvalidValue -> {
                holder.newAnnotation(HighlightSeverity.ERROR, MamlBundle.message("annotator.invalid.value.unterminated.string"))
                    .range(element.textRange)
                    .create()
            }
        }
    }

    private companion object {
        val KEYWORDS = listOf("true", "false", "null")
    }
}

private const val RAW_STRING_QUOTE = "\"\"\""
