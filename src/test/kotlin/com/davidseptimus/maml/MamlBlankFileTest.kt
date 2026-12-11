package com.davidseptimus.maml

import com.davidseptimus.maml.inspections.MamlJsonSchemaComplianceInspection
import com.davidseptimus.maml.lang.MamlLanguage
import com.davidseptimus.maml.testing.MamlJsonSchemaTestCase
import com.intellij.codeInspection.LocalInspectionEP
import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.lang.folding.LanguageFolding
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.codeStyle.CodeStyleManager
import com.intellij.testFramework.PlatformTestUtil

class MamlBlankFileTest : MamlJsonSchemaTestCase() {

    override fun setUp() {
        super.setUp()
        val inspections = LocalInspectionEP.LOCAL_INSPECTION.extensionList
            .filter { it.language == MamlLanguage.id }
            .map { it.instantiateTool() as LocalInspectionTool }
        myFixture.enableInspections(*inspections.toTypedArray())
        bindSchema(TEST_SCHEMA)
    }

    fun testNoProblemsWithEveryInspectionAndASchema() {
        for (text in BLANK_TEXTS) {
            configure(text)
            assertEmpty(text, myFixture.doHighlighting(HighlightSeverity.WEAK_WARNING))
            assertEmpty(text, batchProblems(MamlJsonSchemaComplianceInspection()))
        }
    }

    fun testReformat() {
        for (text in BLANK_TEXTS) {
            val file = configure(text)
            WriteCommandAction.runWriteCommandAction(project) { CodeStyleManager.getInstance(project).reformat(file) }
            assertTrue(text, myFixture.editor.document.text.isBlank())
            assertEmpty(text, myFixture.doHighlighting(HighlightSeverity.ERROR))
        }
    }

    fun testNoFolding() {
        for (text in BLANK_TEXTS) {
            val file = configure(text)
            assertEmpty(text, LanguageFolding.buildFoldingDescriptors(LanguageFolding.INSTANCE.forLanguage(MamlLanguage), file, myFixture.editor.document, false).toList())
        }
    }

    fun testStructureViewHasOnlyTheFile() {
        configure(" \n")
        myFixture.testStructureView { view ->
            PlatformTestUtil.expandAll(view.tree)
            PlatformTestUtil.assertTreeEqual(view.tree, "test.maml\n")
        }
    }

    fun testCompletionOffersTheKeywords() {
        configure("\n<caret>\n")
        assertSameElements(completionVariants(), "false", "null", "true")
    }

    private companion object {
        val BLANK_TEXTS = listOf("", " \n\t\r\n  ")
    }
}
