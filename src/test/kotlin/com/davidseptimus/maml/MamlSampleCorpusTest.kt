package com.davidseptimus.maml

import com.davidseptimus.maml.formatter.CommentHashSpaceOptions
import com.davidseptimus.maml.formatter.MamlCodeStyleSettings
import com.davidseptimus.maml.inspections.MamlDuplicateKeysInspection
import com.davidseptimus.maml.inspections.MamlInvalidKeyInspection
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.davidseptimus.maml.testing.MamlTestData
import com.intellij.application.options.CodeStyle
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.PsiTestUtil
import java.io.File

/**
 * Every file under `testData/samples` is valid MAML: it must parse without error elements and
 * highlight without errors or warnings from the MAML annotators and inspections.
 * Add a sample by dropping a `.maml` file into that folder.
 */
class MamlSampleCorpusTest : MamlCodeInsightTestCase() {

    override fun getTestDataPath(): String = MamlTestData.path("samples")

    fun testSamplesParseAndHighlightCleanly() {
        myFixture.enableInspections(MamlDuplicateKeysInspection(), MamlInvalidKeyInspection())
        val samples = File(testDataPath).listFiles { f -> f.extension == "maml" }!!.map { it.name }.sorted()
        assertNotEmpty(samples)
        for (name in samples) {
            val file = myFixture.configureByFile(name)
            val errors = PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java)
                .map { "${it.textOffset}: ${it.errorDescription}" }
            assertEmpty("$name has parse errors", errors)
            myFixture.checkHighlighting(true, false, true)
        }
    }

    fun testEditsKeepPsiConsistentWithText() {
        myFixture.configureByFile("appConfig.maml")
        val edits = listOf("    port: 8080\n" to "    debug: false\n", "    \"feature-d\"\n" to "    \"feature-c\"\n")
        for ((insert, before) in edits) {
            val anchor = myFixture.editor.document.text.indexOf(before)
            assertTrue("anchor '$before' not found in appConfig.maml", anchor >= 0)
            myFixture.editor.caretModel.moveToOffset(anchor + before.length)
            myFixture.type(insert)
            PsiDocumentManager.getInstance(project).commitAllDocuments()
            assertTrue("typed text is not where intended", myFixture.editor.document.text.contains(before + insert))
            PsiTestUtil.checkFileStructure(myFixture.file)
            assertEmpty(PsiTreeUtil.findChildrenOfType(myFixture.file, PsiErrorElement::class.java))
        }
    }

    // The formatter's options that rewrite text keep every sample valid, and a second reformat changes nothing.
    fun testReformatWithEveryOptionKeepsSamplesValid() {
        val maml = CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java)
        maml.REMOVE_COMMAS = true
        maml.SPACE_AFTER_COMMENT_HASH = CommentHashSpaceOptions.EXACTLY_ONE.id
        val samples = File(testDataPath).listFiles { f -> f.extension == "maml" }!!.map { it.name }.sorted()
        for (style in listOf(MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES, MamlCodeStyleSettings.KeyQuotingStyle.ADD_QUOTES)) {
            maml.KEY_QUOTING_STYLE = style.id
            for (name in samples) {
                val file = myFixture.configureByText("${style.name}-$name", File(testDataPath, name).readText())
                repeat(2) {
                    val before = myFixture.editor.document.text
                    WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
                    PsiDocumentManager.getInstance(project).commitAllDocuments()
                    PsiTestUtil.checkFileStructure(file)
                    assertEmpty("$name, $style", PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java))
                    if (it == 1) assertEquals("$name, $style: a second reformat changed the file", before, myFixture.editor.document.text)
                }
            }
        }
    }
}
