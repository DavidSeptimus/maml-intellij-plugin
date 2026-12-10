package com.davidseptimus.maml.testing

import com.davidseptimus.maml.MamlBundle
import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.codeInspection.InspectionManager
import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.codeInspection.ProblemDescriptor
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiRecursiveElementWalkingVisitor
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import org.jetbrains.annotations.PropertyKey

/**
 * Light fixture base for MAML editor tests.
 *
 * Intention and quick-fix texts are resolved from [MamlBundle] by key, so a renamed message turns
 * the test red instead of making a filter match nothing.
 */
abstract class MamlCodeInsightTestCase : BasePlatformTestCase() {

    override fun getTestDataPath(): String = MamlTestData.ROOT

    protected fun configure(text: String) = myFixture.configureByText("test.maml", text)

    protected fun message(@PropertyKey(resourceBundle = BUNDLE) key: String, vararg params: Any): String =
        MamlBundle.message(key, *params)

    /** The single available action whose text is the bundle message [key]; fails if there is none. */
    protected fun findAction(@PropertyKey(resourceBundle = BUNDLE) key: String, vararg params: Any): IntentionAction =
        myFixture.findSingleIntention(message(key, *params))

    protected fun isOffered(@PropertyKey(resourceBundle = BUNDLE) key: String, vararg params: Any): Boolean {
        val text = message(key, *params)
        return myFixture.availableIntentions.any { it.text == text }
    }

    protected fun assertOffered(@PropertyKey(resourceBundle = BUNDLE) key: String, vararg params: Any) {
        assertTrue("'${message(key, *params)}' should be offered; offered: ${offeredTexts()}", isOffered(key, *params))
    }

    protected fun assertNotOffered(@PropertyKey(resourceBundle = BUNDLE) key: String, vararg params: Any) {
        assertFalse("'${message(key, *params)}' should not be offered; offered: ${offeredTexts()}", isOffered(key, *params))
    }

    private fun offeredTexts(): List<String> = myFixture.availableIntentions.map { it.text }

    /** Finds the action by bundle key, checks its preview matches the result, and runs it. */
    protected fun launch(@PropertyKey(resourceBundle = BUNDLE) key: String, vararg params: Any) {
        myFixture.checkPreviewAndLaunchAction(findAction(key, *params))
    }

    /**
     * The problems [tool] finds in the whole file, as Code | Inspect Code finds them. An inspection at "No
     * highlighting, only fix" has no highlighting to read them from.
     */
    protected fun batchProblems(tool: LocalInspectionTool): List<ProblemDescriptor> {
        val holder = ProblemsHolder(InspectionManager.getInstance(project), myFixture.file, false)
        val visitor = tool.buildVisitor(holder, false)
        myFixture.file.accept(object : PsiRecursiveElementWalkingVisitor() {
            override fun visitElement(element: PsiElement) {
                element.accept(visitor)
                super.visitElement(element)
            }
        })
        return holder.results
    }

    /**
     * Runs basic completion and returns the lookup strings.
     *
     * Fails if completion inserted a single item on its own, which would otherwise hide that item
     * from a negative check.
     */
    protected fun completionVariants(): List<String> {
        val before = myFixture.editor.document.text
        myFixture.completeBasic()
        assertEquals("Completion inserted a single item on its own", before, myFixture.editor.document.text)
        return myFixture.lookupElementStrings.orEmpty()
    }

    companion object {
        const val BUNDLE = "messages.MamlBundle"
    }
}
