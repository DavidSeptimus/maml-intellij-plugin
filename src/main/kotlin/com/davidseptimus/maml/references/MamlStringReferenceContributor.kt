package com.davidseptimus.maml.references

import com.davidseptimus.maml.lang.psi.MamlRawStringLiteral
import com.davidseptimus.maml.lang.psi.MamlStringLiteral
import com.davidseptimus.maml.lang.psi.MamlValue
import com.intellij.codeInsight.completion.CompletionUtilCore
import com.intellij.openapi.paths.GlobalPathReferenceProvider
import com.intellij.openapi.paths.WebReference
import com.intellij.openapi.util.SystemInfo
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
import com.intellij.util.ProcessingContext
import org.jetbrains.annotations.TestOnly

/**
 * References in string values, over their content ([MamlStringManipulator]): a web reference for a URL, and
 * soft file references for a path-like string ([isPathLike]) or a `file:` URL. A slash-separated word with no file
 * extension and no `./`, `../`, `/` or, on Windows, drive in front (`text/html`) is a path only when its first part
 * exists next to the MAML file ([isExplicitPath]). A relative path starts at the file's directory, an absolute one at the root of the
 * file system, or on Windows, when it has no drive, at the root of the MAML file's drive ([absoluteRootPath]). Names
 * match with the case sensitivity of the MAML file's folder, for every part of the path.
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
            if (element !is MamlStringLiteral && element !is MamlRawStringLiteral || element.textLength > MAX_LENGTH) {
                return PsiReference.EMPTY_ARRAY
            }
            val range = ElementManipulators.getValueTextRange(element)
            val content = range.substring(element.text)
            // A URL is a string whose text, blank space around it aside (a raw string on its own lines ends in a line
            // break), has no space or line break: a string of prose that starts with a URL is not one. It opens as its
            // value, escapes decoded (`\u{41}` is `A`), with what a URL cannot hold, such as a decoded space or quote,
            // percent-encoded.
            if (content.trim().none(Char::isWhitespace)) {
                val url = encodeForUrl(((element as MamlValue).stringValue ?: content).trim())
                if (GlobalPathReferenceProvider.isWebReferenceUrl(url)) return arrayOf(WebReference(element, range, url))
            }

            val schemeLength = if (content.startsWith(FILE_SCHEME)) FILE_SCHEME.length else 0
            val path = content.substring(schemeLength)
            // During completion the path holds the completion's placeholder, which ends in a space, at the caret.
            val typed = path.replace(CompletionUtilCore.DUMMY_IDENTIFIER, "").replace(CompletionUtilCore.DUMMY_IDENTIFIER_TRIMMED, "")
                .trimEnd()
            if (!isPathLike(typed)) return PsiReference.EMPTY_ARRAY
            // While its first part is being completed, it cannot name an existing file or folder yet.
            val completingFirstPart = path.substringBefore('/').contains(CompletionUtilCore.DUMMY_IDENTIFIER_TRIMMED)
            if (schemeLength == 0 && !isExplicitPath(typed) && !completingFirstPart && !firstSegmentExists(element, typed)) {
                return PsiReference.EMPTY_ARRAY
            }
            // A drive (C:/data, or /C:/data in a file: URL) is the root; the references start at the '/' after it.
            val drive = if (drivesAreRoots) DRIVE.find(path)?.groups?.get(1) else null
            val pathStart = drive?.range?.last?.plus(1) ?: 0
            return MamlFileReferenceSet(path.substring(pathStart), element, range.startOffset + schemeLength + pathStart, drive?.value.orEmpty())
                .allReferences.toList().toTypedArray()
        }
    }

    /** [drive] is empty, or the drive (`C:`) an absolute path is on. */
    private class MamlFileReferenceSet(path: String, element: PsiElement, startInElement: Int, private val drive: String) :
        FileReferenceSet(path, element, startInElement, null, true, false) {

        override fun isSoft(): Boolean = true

        /** Names match as the file system of the MAML file's folder does: ignoring case on macOS and Windows. */
        override fun isCaseSensitive(): Boolean =
            element.containingFile.originalFile.virtualFile?.parent?.isCaseSensitive ?: super.isCaseSensitive()

        override fun computeDefaultContexts(): Collection<PsiFileSystemItem> {
            if (!isAbsolutePathReference) return super.computeDefaultContexts()
            val file = element.containingFile.originalFile.virtualFile ?: return emptyList()
            val root = file.fileSystem.findFileByPath(absoluteRootPath(drive, file.path)) ?: return emptyList()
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
                    val containingPath = getElement().containingFile.originalFile.virtualFile?.path.orEmpty()
                    val inFileUrl = getElement().text.substring(0, pathRange.startOffset).endsWith(FILE_SCHEME)
                    val newPath = reboundPath(drive, file.path, containingPath, inFileUrl)
                    return ElementManipulators.handleContentChange(getElement(), pathRange, newPath)
                }
            }
    }

    internal companion object {
        /** Long strings are data, not paths; the JSON plugin stops at the same length. */
        private const val MAX_LENGTH = 1000

        private const val FILE_SCHEME = "file://"

        private val DRIVE = Regex("""^/?([A-Za-z]:)/""")

        /**
         * Whether a letter and a colon at the start of a path (`C:/data`, or `/C:/data` in a `file:` URL) is a drive. It
         * is only on Windows. Elsewhere `x:` is a folder name, so `/x:/data` is a folder at the root.
         */
        @set:TestOnly
        internal var drivesAreRoots: Boolean = SystemInfo.isWindows

        private val FILE_EXTENSION = Regex("""\.[A-Za-z][A-Za-z0-9]*$""")

        /**
         * One line with a `/` or ending in a file extension (`config.json`), and no URL scheme. A backslash
         * rules it out: in a quoted string it starts an escape, and Windows separators are not followed.
         */
        fun isPathLike(text: String): Boolean =
            text.isNotBlank() && "://" !in text && text.none { it == '\\' || it.isISOControl() } &&
                ('/' in text || FILE_EXTENSION.containsMatchIn(text))

        /**
         * Percent-encodes, as UTF-8, the characters a URL may not contain as they are: spaces of any kind, control
         * characters (C0, DEL and C1), the double quote, angle brackets, backslash, caret, backtick, braces and vertical
         * bar, and a `%` that does not start a percent escape.
         */
        fun encodeForUrl(text: String): String = buildString {
            for ((i, c) in text.withIndex()) {
                val strayPercent = c == '%' && !(isHex(text, i + 1) && isHex(text, i + 2))
                if (c <= ' ' || Character.isISOControl(c) || Character.isSpaceChar(c) || c in "\"<>\\^`{|}" || strayPercent) {
                    c.toString().toByteArray(Charsets.UTF_8).forEach { append('%').append("%02X".format(it.toInt() and 0xFF)) }
                } else {
                    append(c)
                }
            }
        }

        private fun isHex(text: String, index: Int): Boolean = index < text.length && text[index].let {
            it in '0'..'9' || it in 'A'..'F' || it in 'a'..'f'
        }

        /**
         * The root an absolute path starts at: its own [drive], else the drive of the MAML file at [containingFilePath]
         * (on Windows, `/data` next to `C:/proj/a.maml` is `C:/data`), else `/`.
         */
        fun absoluteRootPath(drive: String, containingFilePath: String): String {
            if (drive.isNotEmpty()) return "$drive/"
            val fileDrive = driveOf(containingFilePath) ?: return "/"
            return "$fileDrive/"
        }

        /**
         * The path an absolute reference is rewritten to when its file moves to [targetPath]: the full path, but without
         * the drive when the reference had none ([drive] is empty) and the file stays on the MAML file's drive, so a
         * drive-less path stays drive-less. In a `file:` URL ([inFileUrl]) the text replaced starts at the path's own
         * `/`, so a drive the path gains keeps a `/` in front of it (`file:///D:/x`).
         */
        fun reboundPath(drive: String, targetPath: String, containingFilePath: String, inFileUrl: Boolean = false): String {
            if (drive.isNotEmpty()) return targetPath
            val targetDrive = driveOf(targetPath) ?: return targetPath
            if (targetDrive.equals(driveOf(containingFilePath), ignoreCase = true)) return targetPath.substring(targetDrive.length)
            return if (inFileUrl) "/$targetPath" else targetPath
        }

        /** The drive a file system path starts with (`C:` in `C:/proj`), or null. */
        private fun driveOf(path: String): String? = PATH_DRIVE.find(path)?.groups?.get(1)?.value

        private val PATH_DRIVE = Regex("""^([A-Za-z]:)/""")

        private val EXPLICIT_START = Regex("""^(\.{1,2}/|/)""")

        /**
         * Whether path-like [text] is a path whatever exists on disk: it starts with `./`, `../`, `/` or, on Windows
         * ([drivesAreRoots]), a drive, or it ends in a file extension. Other slash-separated words (`text/html`,
         * `utf-8/strict`) are paths only when [firstSegmentExists].
         */
        fun isExplicitPath(text: String): Boolean =
            EXPLICIT_START.containsMatchIn(text) || drivesAreRoots && PATH_DRIVE.containsMatchIn(text) ||
                FILE_EXTENSION.containsMatchIn(text)

        /** Whether the part of [text] before its first `/` names a file or folder next to the MAML file of [element]. */
        private fun firstSegmentExists(element: PsiElement, text: String): Boolean {
            val directory = element.containingFile.originalFile.virtualFile?.parent ?: return false
            return directory.findChild(text.substringBefore('/')) != null
        }
    }
}
