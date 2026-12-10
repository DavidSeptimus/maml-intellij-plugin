package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.highlighting.MamlHighlightingLexer
import com.davidseptimus.maml.highlighting.MamlTokenAttributes
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.lang.annotation.AnnotationHolder
import com.intellij.lang.annotation.Annotator
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.project.DumbAware
import com.intellij.psi.PsiElement
import com.intellij.psi.tree.TokenSet

/**
 * Colours every key: quoted keys with [MamlTokenAttributes.QUOTED_KEY], all others with [MamlTokenAttributes.KEY].
 */
class MamlKeyAnnotator : Annotator, DumbAware {

    override fun annotate(element: PsiElement, holder: AnnotationHolder) {
        if (element !is MamlKey) return

        val attributes =
            if (element.node.findChildByType(QUOTED_KEY_TOKENS) != null) MamlTokenAttributes.QUOTED_KEY
            else MamlTokenAttributes.KEY
        // The highlighter colours the escapes of a quoted key; the key colour goes around them.
        for (piece in MamlHighlightingLexer.outsideEscapes(element)) {
            holder.newSilentAnnotation(HighlightSeverity.INFORMATION)
                .range(piece)
                .textAttributes(attributes)
                .create()
        }
    }
}

/** A key with no closing quote yet is still a quoted key. */
private val QUOTED_KEY_TOKENS = TokenSet.create(MamlTypes.STRING, MamlTypes.UNTERMINATED_STRING)
