package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.codeHighlighting.HighlightDisplayLevel
import com.intellij.codeInsight.daemon.HighlightDisplayKey
import com.intellij.analysis.AnalysisScope
import com.intellij.codeInspection.LocalInspectionEP
import com.intellij.codeInspection.ProblemDescriptor
import com.intellij.codeInspection.ex.LocalInspectionToolWrapper
import com.intellij.testFramework.InspectionTestUtil
import com.intellij.testFramework.createGlobalContextForTool
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.profile.codeInspection.InspectionProfileManager

/**
 * "Unnecessarily quoted key" and "Unnecessary commas" run at "No highlighting, only fix" (owner's ruling, wave 4):
 * the editor shows nothing, Alt+Enter still offers the fix, and Inspect Code and Fix All still find them.
 */
class MamlFixOnlyInspectionsTest : MamlCodeInsightTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(MamlUnnecessarilyQuotedKeyInspection(), MamlUnnecessaryCommaInspection())
    }

    fun testRegisteredEnabledAtNoHighlightingLevel() {
        configure("{}")
        for (shortName in SHORT_NAMES) {
            val ep = LocalInspectionEP.LOCAL_INSPECTION.extensionList.single { it.shortName == shortName }
            assertTrue(shortName, ep.enabledByDefault)
            val level = InspectionProfileManager.getInstance(project).currentProfile
                .getErrorLevel(HighlightDisplayKey.find(shortName)!!, myFixture.file)
            assertEquals(shortName, HighlightDisplayLevel.DO_NOT_SHOW, level)
        }
    }

    fun testProblemsAreFoundButNotHighlighted() {
        configure("{\n  \"name\": 1,\n  b: 2\n}")
        assertEquals(listOf("\"name\""), batchProblems(MamlUnnecessarilyQuotedKeyInspection()).map { it.psiElement.text })
        assertEquals(listOf(","), batchProblems(MamlUnnecessaryCommaInspection()).map { it.psiElement.text })
        val shown = myFixture.doHighlighting().filter { it.inspectionToolId in SHORT_NAMES && it.severity > HighlightSeverity.INFORMATION }
        assertEmpty(shown)
    }

    // Code | Inspect Code still lists them at their registered level.
    fun testInspectCodeListsThem() {
        configure("{\n  \"name\": 1,\n  b: 2\n}")
        for (shortName in SHORT_NAMES) {
            val ep = LocalInspectionEP.LOCAL_INSPECTION.extensionList.single { it.shortName == shortName }
            val wrapper = LocalInspectionToolWrapper(ep)
            val scope = AnalysisScope(myFixture.file)
            val context = createGlobalContextForTool(scope, project, listOf(wrapper))
            InspectionTestUtil.runTool(wrapper, scope, context)
            val found = context.getPresentation(wrapper).problemDescriptors
                .filterIsInstance<ProblemDescriptor>().map { it.psiElement.text }
            assertEquals(shortName, listOf(if (shortName == "MamlUnnecessaryComma") "," else "\"name\""), found)
        }
    }

    fun testUnquoteFixIsOfferedAtTheCaret() {
        configure("{ <caret>\"name\": 1 }")
        assertTrue(isOffered("inspection.unnecessarily.quoted.key.quickfix"))
    }

    fun testRemoveCommaFixIsOfferedAtTheCaret() {
        configure("{\n  a: 1<caret>,\n  b: 2\n}")
        assertTrue(isOffered("inspection.unnecessary.comma.quickfix"))
    }

    private companion object {
        val SHORT_NAMES = listOf("MamlUnnecessarilyQuotedKey", "MamlUnnecessaryComma")
    }
}
