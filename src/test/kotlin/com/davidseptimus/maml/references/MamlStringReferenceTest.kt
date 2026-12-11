package com.davidseptimus.maml.references

import com.davidseptimus.maml.lang.psi.MamlValue
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.paths.WebReference
import com.intellij.openapi.util.TextRange
import com.intellij.openapi.vfs.newvfs.impl.VirtualDirectoryImpl
import com.intellij.psi.ElementManipulators
import com.intellij.psi.PsiManager
import com.intellij.psi.impl.source.resolve.reference.impl.providers.FileReference
import com.intellij.psi.util.PsiTreeUtil

/**
 * Path-like strings carry soft file references, URLs carry web references, both over the text inside
 * the quotes, and a string manipulator lets a file rename update them (REF-1).
 */
class MamlStringReferenceTest : MamlCodeInsightTestCase() {

    fun testRenamingAReferencedFileUpdatesTheString() {
        val target = myFixture.addFileToProject("sub/config.json", "{}")
        configure("{ source: \"sub/config.json\", raw: \"\"\"sub/config.json\"\"\", other: \"config.json\" }")
        myFixture.renameElement(target, "settings.json")
        myFixture.checkResult("{ source: \"sub/settings.json\", raw: \"\"\"sub/settings.json\"\"\", other: \"config.json\" }")
    }

    fun testFileNameWithoutDirectoryIsUpdated() {
        val target = myFixture.addFileToProject("config.json", "{}")
        configure("{ source: \"config.json\" }")
        myFixture.renameElement(target, "settings.json")
        myFixture.checkResult("{ source: \"settings.json\" }")
    }

    fun testPathResolvesToTheFileAtTheCaret() {
        val target = myFixture.addFileToProject("sub/config.json", "{}")
        configure("{ p: [\"sub/conf<caret>ig.json\"] }")
        assertEquals(target, myFixture.getReferenceAtCaretPositionWithAssertion().resolve())
    }

    // An absolute path starts at the root of the file system, as before REF-1; a file: URL is one too.
    fun testAbsolutePathAndFileUrl() {
        val target = myFixture.addFileToProject("sub/config.json", "{}")
        val path = target.virtualFile.path
        configure("{ a: \"$path\", u: \"file://$path\" }")
        val values = PsiTreeUtil.findChildrenOfType(myFixture.file, MamlValue::class.java).drop(1)
        for (value in values) {
            assertEquals(value.text, target, value.references.filterIsInstance<FileReference>().last().resolve())
        }
        myFixture.renameElement(target, "settings.json")
        val renamed = path.replace("config", "settings")
        assertEquals("{ a: \"$renamed\", u: \"file://$renamed\" }", myFixture.editor.document.text)
    }

    // On Windows the drive is the root: no reference covers "C:", and the path is absolute from the '/' after it.
    fun testWindowsDrivePath() = withDrives(true) {
        for (prefix in listOf("", "file:///")) {
            configure("{ p: \"${prefix}C:/data/config.json\" }")
            val references = value().references.filterIsInstance<FileReference>()
            assertEquals(listOf("data", "config.json"), references.map { it.rangeInElement.substring(value().text) })
            assertTrue(references.first().fileReferenceSet.isAbsolutePathReference)
        }
    }

    // The new path replaces the drive too, so a drive written in another case is not repeated.
    fun testRebindingAnAbsolutePathReplacesTheDrive() = withDrives(true) {
        val target = myFixture.addFileToProject("sub/config.json", "{}")
        configure("{ p: \"c:/sub/config.json\" }")
        WriteCommandAction.runWriteCommandAction(project) {
            value().references.filterIsInstance<FileReference>().last().bindToElement(target)
        }
        assertEquals("{ p: \"${target.virtualFile.path}\" }", myFixture.editor.document.text)
    }

    fun testFileCompletionOfAName() {
        myFixture.addFileToProject("config.json", "{}")
        myFixture.addFileToProject("config.jsonc", "")
        configure("{ p: \"config.j<caret>\" }")
        assertContainsElements(completionVariants(), "config.json", "config.jsonc")
    }

    fun testOnlyPathLikeStringsHaveFileReferences() {
        myFixture.addFileToProject("sub/x.txt", "")
        for (text in listOf("config.json", "sub/dir", "./a", "../a/b.txt")) {
            assertTrue(text, fileReferences(text).isNotEmpty())
        }
        for (text in listOf("red", "two words", "1.5", "line\\nbreak", "C:\\\\temp\\\\a.txt", "")) {
            assertEmpty(text, fileReferences(text))
        }
    }

    // A slash-separated word with no extension and no ./, ../, / or drive in front is not a path unless its first part
    // exists next to the MAML file.
    fun testMimeTypesAndSimilarWordsHaveNoFileReferences() {
        for (text in listOf("text/html", "application/json", "utf-8/strict", "a/b")) {
            assertEmpty(text, fileReferences(text))
        }
        for (text in listOf("./text/html", "/text/html", "text/page.html")) {
            assertTrue(text, fileReferences(text).isNotEmpty())
        }
        withDrives(true) { assertTrue(fileReferences("C:/text/html").isNotEmpty()) }
        withDrives(false) { assertEmpty(fileReferences("C:/text/html")) }
    }

    // Off Windows a letter and a colon is a folder name, not a drive: /x:/ is a folder at the root, and x:/ a folder
    // next to the MAML file.
    fun testDriveLikeFolderOffWindows() = withDrives(false) {
        for ((text, absolute) in listOf("/x:/data/a.txt" to true, "file:///x:/data/a.txt" to true, "x:/data/a.txt" to false)) {
            configure("{ p: \"$text\" }")
            val references = value().references.filterIsInstance<FileReference>()
            assertEquals(text, listOf("x:", "data", "a.txt"), references.map { it.rangeInElement.substring(value().text) })
            assertEquals(text, absolute, references.first().fileReferenceSet.isAbsolutePathReference)
        }
        val target = myFixture.addFileToProject("x:/data/a.txt", "")
        configure("{ p: \"x:/data/a.t<caret>xt\" }")
        assertEquals(target, myFixture.getReferenceAtCaretPositionWithAssertion().resolve())
    }

    fun testSlashWordNamingAnExistingFileIsAPath() {
        val target = myFixture.addFileToProject("text/html", "")
        configure("{ p: \"text/ht<caret>ml\" }")
        assertEquals(target, myFixture.getReferenceAtCaretPositionWithAssertion().resolve())
    }

    fun testFileReferencesAreSoftAndInsideTheQuotes() {
        configure("{ p: \"missing/file.txt\" }")
        val references = value().references.filterIsInstance<FileReference>()
        assertTrue(references.all { it.isSoft })
        assertEquals("file.txt", references.last().rangeInElement.substring(value().text))
        assertEquals("missing/file.txt", references.last().fileReferenceSet.pathString)
    }

    fun testUrlHasAWebReferenceInsideTheQuotes() {
        configure("{ site: \"https://example.org/x\" }")
        val reference = value().references.single()
        assertInstanceOf(reference, WebReference::class.java)
        assertEquals("https://example.org/x", reference.rangeInElement.substring(value().text))
    }

    // The reference covers the text as written, but opens the decoded value.
    fun testUrlWithAnEscapeOpensItsValue() {
        configure("{ site: \"https://example.org/a\\u{41}b\" }")
        val reference = value().references.single() as WebReference
        assertEquals("https://example.org/a\\u{41}b", reference.rangeInElement.substring(value().text))
        assertEquals("https://example.org/aAb", reference.url)
    }

    // A raw string on its own lines ends in a line break, which is not part of the URL.
    fun testUrlInARawStringOnItsOwnLines() {
        configure("{ site: \"\"\"\nhttps://example.org/docs\n\"\"\" }")
        val reference = value().references.single() as WebReference
        assertEquals("https://example.org/docs", reference.url)
    }

    // Prose that starts with a URL is not a URL.
    fun testProseStartingWithAUrlIsNotALink() {
        configure("{ d: \"\"\"\nhttps://example.org is our site.\nSee the docs.\n\"\"\" }")
        assertEmpty(value().references.filterIsInstance<WebReference>())
        configure("{ d: \"https://example.org is our site\" }")
        assertEmpty(value().references.filterIsInstance<WebReference>())
    }

    // Other spaces, C1 controls and a '%' that starts no escape are encoded too; a real escape is kept.
    fun testUrlEncodingOfOtherCharacters() {
        assertEquals(
            "https://example.org/a%C2%A0b%C2%85/100%25?x=%41",
            MamlStringReferenceContributor.encodeForUrl("https://example.org/a b\u0085/100%?x=%41"),
        )
    }

    // A decoded space or quote cannot appear in a URL as it is, so it is percent-encoded.
    fun testDecodedUrlIsPercentEncoded() {
        configure("{ site: \"https://example.org/a\\u{20}b?q=\\\"x\\\"&r=é\" }")
        val reference = value().references.single() as WebReference
        assertEquals("https://example.org/a%20b?q=%22x%22&r=é", reference.url)
    }

    // With the caret inside the first part of a slash path, completion's placeholder and its space are not part of the
    // name looked up, so the path keeps its references.
    fun testFileCompletionInTheFirstPartOfASlashPath() {
        myFixture.addFileToProject("sub/x", "")
        myFixture.addFileToProject("subway.txt", "")
        configure("{ p: \"su<caret>/x\" }")
        assertContainsElements(completionVariants(), "sub", "subway.txt")
        // Outside completion the same text, naming no existing folder, is no path.
        assertEmpty(fileReferences("su/x"))
    }

    // A drive-less file: URL that gains a drive keeps a '/' before it.
    fun testReboundFileUrlKeepsItsSlash() {
        assertEquals("/D:/x/a.txt", MamlStringReferenceContributor.reboundPath("", "D:/x/a.txt", "C:/proj/a.maml", inFileUrl = true))
        assertEquals("/x/a.txt", MamlStringReferenceContributor.reboundPath("", "C:/x/a.txt", "C:/proj/a.maml", inFileUrl = true))
    }

    fun testFileCompletionInsideAPath() {
        myFixture.addFileToProject("sub/config.json", "{}")
        myFixture.addFileToProject("sub/other.txt", "")
        configure("{ p: \"sub/<caret>\" }")
        assertContainsElements(completionVariants(), "config.json", "other.txt")
    }

    fun testManipulatorEscapesTheNewTextAndKeepsTheRest() {
        configure("{ p: \"a\\u{62}/old.txt\" }")
        val value = value()
        val range = ElementManipulators.getValueTextRange(value)
        assertEquals("a\\u{62}/old.txt", range.substring(value.text))
        WriteCommandAction.runWriteCommandAction(project) {
            val old = value.text.indexOf("old")
            ElementManipulators.handleContentChange(value, TextRange(old, old + 3), "n\"w")
        }
        myFixture.checkResult("{ p: \"a\\u{62}/n\\\"w.txt\" }")
    }

    // A raw string with no line break after its opening quotes gets one when the new value starts with one, so the
    // value keeps it; one that had a line break keeps it.
    fun testManipulatorKeepsLeadingLineBreaksOfARawString() {
        configure("{ p: \"\"\"x\"\"\" }")
        WriteCommandAction.runWriteCommandAction(project) {
            ElementManipulators.handleContentChange(value(), ElementManipulators.getValueTextRange(value()), "\nabc")
        }
        assertEquals("\nabc", value().stringValue)
        configure("{ p: \"\"\"\nsub/old.txt\"\"\" }")
        WriteCommandAction.runWriteCommandAction(project) {
            val old = value().text.indexOf("old")
            ElementManipulators.handleContentChange(value(), TextRange(old, old + 3), "new")
        }
        myFixture.checkResult("{ p: \"\"\"\nsub/new.txt\"\"\" }")
        // A raw string without that line break does not get one for a line break elsewhere in its value.
        configure("{ p: \"\"\"sub/old.txt\n\"\"\" }")
        WriteCommandAction.runWriteCommandAction(project) {
            val old = value().text.indexOf("old")
            ElementManipulators.handleContentChange(value(), TextRange(old, old + 3), "new")
        }
        myFixture.checkResult("{ p: \"\"\"sub/new.txt\n\"\"\" }")
    }

    // Names match as the MAML file's folder does: ignoring case where the file system ignores it.
    fun testFileReferencesFollowTheFolderCaseSensitivity() {
        val target = myFixture.addFileToProject("config.json", "{}")
        configure("{ p: \"./Con<caret>fig.json\" }")
        val folder = myFixture.file.virtualFile.parent as VirtualDirectoryImpl
        val wasCaseSensitive = folder.isCaseSensitive
        try {
            folder.setCaseSensitivityFlag(true)
            assertNull(myFixture.getReferenceAtCaretPositionWithAssertion().resolve())
            folder.setCaseSensitivityFlag(false)
            // A folder's case sensitivity does not change in a running IDE, so resolve results are cached past it.
            PsiManager.getInstance(project).dropResolveCaches()
            assertEquals(target, myFixture.getReferenceAtCaretPositionWithAssertion().resolve())
        } finally {
            folder.setCaseSensitivityFlag(wasCaseSensitive)
        }
    }

    // An absolute path with no drive starts at the drive of the MAML file, on Windows; elsewhere at '/'.
    fun testRootOfADrivelessAbsolutePath() {
        assertEquals("C:/", MamlStringReferenceContributor.absoluteRootPath("", "C:/proj/a.maml"))
        assertEquals("/", MamlStringReferenceContributor.absoluteRootPath("", "/home/me/a.maml"))
        assertEquals("D:/", MamlStringReferenceContributor.absoluteRootPath("D:", "C:/proj/a.maml"))
        // Only a drive at the very start counts: on Linux /x:/proj is a folder named x:.
        assertEquals("/", MamlStringReferenceContributor.absoluteRootPath("", "/x:/proj/a.maml"))
    }

    // A drive-less path stays drive-less when its file moves on the MAML file's drive.
    fun testReboundPathKeepsADrivelessPathDriveless() {
        assertEquals("/data/sub/x.txt", MamlStringReferenceContributor.reboundPath("", "C:/data/sub/x.txt", "C:/proj/a.maml"))
        assertEquals("D:/data/x.txt", MamlStringReferenceContributor.reboundPath("", "D:/data/x.txt", "C:/proj/a.maml"))
        assertEquals("C:/data/x.txt", MamlStringReferenceContributor.reboundPath("C:", "C:/data/x.txt", "C:/proj/a.maml"))
        assertEquals("/home/me/x.txt", MamlStringReferenceContributor.reboundPath("", "/home/me/x.txt", "/home/me/a.maml"))
    }

    fun testManipulatorRangeOfARawString() {
        configure("{ p: \"\"\"\nsub/a.txt\"\"\" }")
        val value = value()
        assertEquals("sub/a.txt", ElementManipulators.getValueTextRange(value).substring(value.text))
    }

    /**
     * Runs [test] with a drive letter read as a drive, as on Windows ([drives]), or as a folder name, as elsewhere. The
     * setting is fixed in a running IDE, so references cached under the other setting are dropped.
     */
    private fun withDrives(drives: Boolean, test: () -> Unit) {
        val old = MamlStringReferenceContributor.drivesAreRoots
        MamlStringReferenceContributor.drivesAreRoots = drives
        PsiManager.getInstance(project).dropPsiCaches()
        try {
            test()
        } finally {
            MamlStringReferenceContributor.drivesAreRoots = old
            PsiManager.getInstance(project).dropPsiCaches()
        }
    }

    private fun fileReferences(content: String): List<FileReference> {
        configure("{ p: \"$content\" }")
        return value().references.filterIsInstance<FileReference>()
    }

    private fun value(): MamlValue =
        PsiTreeUtil.findChildrenOfType(myFixture.file, MamlValue::class.java).last()
}
