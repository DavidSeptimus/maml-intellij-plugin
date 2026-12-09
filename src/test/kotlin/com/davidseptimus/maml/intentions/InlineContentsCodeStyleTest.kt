package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.lang.MamlLanguage
import com.intellij.application.options.CodeStyle
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Inline Contents reads the MAML code style's spaces within braces and brackets (INT-4).
 */
class InlineContentsCodeStyleTest : BasePlatformTestCase() {

    fun testUsesSpacesWithinBracesAndBracketsFromMamlCodeStyle() {
        val common = CodeStyle.getSettings(project).getCommonSettings(MamlLanguage)
        common.SPACE_WITHIN_BRACES = true
        common.SPACE_WITHIN_BRACKETS = true
        myFixture.configureByText("test.maml", "{ config: {\n  <caret>a: 1\n  b: [2, 3]\n  c: { d: 4 }\n} }")
        myFixture.launchAction(myFixture.findSingleIntention("Inline contents"))
        assertEquals("{ config: { a: 1, b: [ 2, 3 ], c: { d: 4 } } }", myFixture.editor.document.text)
    }
}
