package com.davidseptimus.maml.references

import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.lang.psi.MamlValue
import com.intellij.openapi.paths.GlobalPathReferenceProvider
import com.intellij.openapi.paths.WebReference
import com.intellij.patterns.PlatformPatterns.psiElement
import com.intellij.psi.ElementManipulators
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiReference
import com.intellij.psi.PsiReferenceContributor
import com.intellij.psi.PsiReferenceProvider
import com.intellij.psi.PsiReferenceRegistrar
import com.intellij.psi.impl.source.resolve.reference.impl.providers.FileReferenceSet
import com.intellij.psi.util.elementType
import com.intellij.util.ProcessingContext

/**
 * References in string values, over their content ([MamlStringManipulator]): a web reference for a URL, and
 * soft file references for a path-like string ([isPathLike]), relative to the file's directory.
 */
class MamlStringReferenceContributor : PsiReferenceContributor() {

    override fun registerReferenceProviders(registrar: PsiReferenceRegistrar) {
        registrar.registerReferenceProvider(
            psiElement(MamlValue::class.java),
            StringReferenceProvider,
            PsiReferenceRegistrar.LOWER_PRIORITY,
        )
    }

    private object StringReferenceProvider : PsiReferenceProvider() {
        override fun getReferencesByElement(element: PsiElement, context: ProcessingContext): Array<PsiReference> {
            val type = element.firstChild.elementType
            if (type != MamlTypes.STRING && type != MamlTypes.MULTILINE_STRING || element.textLength > MAX_LENGTH) {
                return PsiReference.EMPTY_ARRAY
            }
            val range = ElementManipulators.getValueTextRange(element)
            val content = range.substring(element.text)
            return when {
                GlobalPathReferenceProvider.isWebReferenceUrl(content) -> arrayOf(WebReference(element, range, content))
                isPathLike(content) -> FileReferenceSet.createSet(element, true, false, false).allReferences.toList().toTypedArray()
                else -> PsiReference.EMPTY_ARRAY
            }
        }
    }

    internal companion object {
        /** Long strings are data, not paths; the JSON plugin stops at the same length. */
        private const val MAX_LENGTH = 1000

        private val FILE_EXTENSION = Regex("""\.[A-Za-z][A-Za-z0-9]*$""")

        /**
         * One line with a `/` or ending in a file extension (`config.json`), and no URL scheme. A backslash
         * rules it out: in a quoted string it starts an escape, and Windows separators are not followed.
         */
        fun isPathLike(text: String): Boolean =
            text.isNotBlank() && "://" !in text && text.none { it == '\\' || it.isISOControl() } &&
                ('/' in text || FILE_EXTENSION.containsMatchIn(text))
    }
}
