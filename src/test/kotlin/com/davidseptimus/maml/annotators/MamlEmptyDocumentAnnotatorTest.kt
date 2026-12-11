package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.lang.MamlLanguage
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.codeInsight.daemon.impl.DaemonProgressIndicator
import com.intellij.codeInsight.daemon.impl.HighlightInfo
import com.intellij.codeInsight.daemon.impl.HighlightVisitorBasedInspection
import com.intellij.codeInspection.LocalInspectionEP
import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.application.runWriteAction
import com.intellij.openapi.progress.ProgressManager
import java.util.concurrent.TimeUnit

class MamlEmptyDocumentAnnotatorTest : MamlCodeInsightTestCase() {

    fun testEmptyFileHasNoError() = assertNoErrorAnywhere("")

    fun testBlankFileHasNoError() = assertNoErrorAnywhere("  \n\t\n \n\t \n  ")

    fun testFileOfOnlyABomHasNoError() {
        val file = myFixture.tempDirFixture.createFile("bom.maml")
        runWriteAction { file.setBinaryContent(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + " \n\t\n".toByteArray()) }
        myFixture.configureFromExistingVirtualFile(file)
        assertNotNull("the file should keep its byte order mark", file.bom)
        assertEquals(" \n\t\n", myFixture.file.text)
        assertEmpty(errors())
        assertEmpty(inspectCodeErrors())
    }

    fun testCommentsOnly() = assertValueExpectedAt("# first\n  # second\n\n", 18)

    fun testCommentsOnlyInInspectCode() {
        configure("# first\n  # second\n\n")
        assertEquals(listOf(message("annotator.empty.document")), inspectCodeErrors().map { it.description })
    }

    fun testTypingAValueIntoABlankFile() {
        configure("\n<caret>\n")
        myFixture.type("1")
        assertEquals("\n1\n", myFixture.editor.document.text)
        assertEmpty(errors())
    }

    fun testTypingACommentIntoABlankFileShowsTheError() {
        configure("\n<caret>\n")
        assertEmpty(errors())
        myFixture.type("# note")
        assertEquals(message("annotator.empty.document"), errors().single().description)
    }

    fun testNoErrorWithAValue() {
        configure("# comment\n1\n# trailing\n")
        assertEmpty(errors())
    }

    fun testNoErrorWhenTheParserReportsOne() {
        configure("}")
        assertDoesntContain(errors().map { it.description }, message("annotator.empty.document"))
    }

    private fun assertNoErrorAnywhere(text: String) {
        configure(text)
        assertEmpty(errors())
        assertEmpty(inspectCodeErrors())
        val inspections = LocalInspectionEP.LOCAL_INSPECTION.extensionList.filter { it.language == MamlLanguage.id }
        assertNotEmpty(inspections)
        for (inspection in inspections) {
            assertEmpty(inspection.shortName, batchProblems(inspection.instantiateTool() as LocalInspectionTool))
        }
    }

    private fun assertValueExpectedAt(text: String, offset: Int) {
        configure(text)
        val error = errors().single()
        assertEquals(message("annotator.empty.document"), error.description)
        assertEquals(offset, error.startOffset)
        assertEquals(offset, error.endOffset)
    }

    private fun errors() = myFixture.doHighlighting(HighlightSeverity.ERROR)

    private fun inspectCodeErrors(): List<HighlightInfo> {
        val file = myFixture.file
        return ApplicationManager.getApplication().executeOnPooledThread<List<HighlightInfo>> {
            ProgressManager.getInstance().runProcess<List<HighlightInfo>>({
                ReadAction.compute<List<HighlightInfo>, Throwable> {
                    HighlightVisitorBasedInspection.runAnnotatorsInGeneralHighlighting(file, true, true, true)
                }
            }, DaemonProgressIndicator())
        }.get(1, TimeUnit.MINUTES).filter { it.severity == HighlightSeverity.ERROR }
    }
}
