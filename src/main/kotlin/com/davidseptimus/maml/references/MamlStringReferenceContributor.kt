package com.davidseptimus.maml.references

import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.lang.psi.MamlValue
import com.intellij.codeInsight.completion.CompletionUtilCore
import com.intellij.openapi.paths.GlobalPathReferenceProvider
import com.intellij.openapi.paths.WebReference
import com.intellij.openapi.util.TextRange
import com.intellij.patterns.PlatformPatterns.psiElement
import com.intellij.psi.ElementManipulators
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFileSystemItem
import com.intellij.psi.PsiReference
import com.intellij.psi.PsiReferenceContributor
import com.intellij.psi.PsiReferenceProvider
import com.intellij.psi.PsiReferenceRegistrar
import com.intellij.psi.impl.source.resolve.reference.impl.providers.FileReference
import com.intellij.psi.impl.source.resolve.reference.impl.providers.FileReferenceSet
import com.intellij.psi.util.elementType
import com.intellij.util.ProcessingContext

/**
 * References in string values, over their content ([MamlStringManipulator]): a web reference for a URL, and
 * soft file references for a path-like string ([isPathLike]) or a `file:` URL. A relative path starts at the
 * file's directory, an absolute one at the root of the file system.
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
            if (GlobalPathReferenceProvider.isWebReferenceUrl(content)) return arrayOf(WebReference(element, range, content))

            val schemeLength = if (content.startsWith(FILE_SCHEME)) FILE_SCHEME.length else 0
            val path = content.substring(schemeLength)
            // During completion the path holds the completion's placeholder, which ends in a space.
            if (!isPathLike(path.replace(CompletionUtilCore.DUMMY_IDENTIFIER_TRIMMED, "").trimEnd())) return PsiReference.EMPTY_ARRAY
            // A drive (C:/data, or /C:/data in a file: URL) is the root; the references start at the '/' after it.
            val drive = DRIVE.find(path)?.groups?.get(1)
            val pathStart = drive?.range?.last?.plus(1) ?: 0
            return MamlFileReferenceSet(path.substring(pathStart), element, range.startOffset + schemeLength + pathStart, drive?.value.orEmpty())
                .allReferences.toList().toTypedArray()
        }
    }

    /** [drive] is empty, or the drive (`C:`) an absolute path is on. */
    private class MamlFileReferenceSet(path: String, element: PsiElement, startInElement: Int, private val drive: String) :
        FileReferenceSet(path, element, startInElement, null, true, false) {

        override fun isSoft(): Boolean = true

        override fun computeDefaultContexts(): Collection<PsiFileSystemItem> {
            if (!isAbsolutePathReference) return super.computeDefaultContexts()
            val root = element.containingFile.originalFile.virtualFile?.fileSystem?.findFileByPath("$drive/") ?: return emptyList()
            return listOfNotNull(element.manager.findDirectory(root))
        }

        // The platform rebinds an absolute path relative to a content root. This writes the file's real path
        // over the path and its drive, so a drive in another case or on another disk is not kept in front of it.
        override fun createFileReference(range: TextRange, index: Int, text: String): FileReference =
            object : FileReference(this, range, index, text) {
                override fun bindToElement(element: PsiElement, absolute: Boolean): PsiElement {
                    val file = (element as? PsiFileSystemItem)?.virtualFile
                    if (!absolute || file == null) return super.bindToElement(element, absolute)
                    val pathRange = TextRange(fileReferenceSet.startInElement - drive.length, rangeInElement.endOffset)
                    return ElementManipulators.handleContentChange(getElement(), pathRange, file.path)
                }
            }
    }

    internal companion object {
        /** Long strings are data, not paths; the JSON plugin stops at the same length. */
        private const val MAX_LENGTH = 1000

        private const val FILE_SCHEME = "file://"

        private val DRIVE = Regex("""^/?([A-Za-z]:)/""")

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
