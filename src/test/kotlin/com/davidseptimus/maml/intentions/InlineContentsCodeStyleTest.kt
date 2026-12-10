package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.lang.MamlLanguage
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.application.options.CodeStyle

/**
 * Inline Contents reads the MAML code style's spaces within braces and brackets (INT-4).
 */
class InlineContentsCodeStyleTest : MamlCodeInsightTestCase() {

    fun testUsesSpacesWithinBracesAndBracketsFromMamlCodeStyle() {
        val common = CodeStyle.getSettings(project).getCommonSettings(MamlLanguage)
        common.SPACE_WITHIN_BRACES = true
        common.SPACE_WITHIN_BRACKETS = true
        configure("{ config: {\n  <caret>a: 1\n  b: [2, 3]\n  c: { d: 4 }\n} }")
        launch("intention.inline.contents.text")
        myFixture.checkResult("{ config: { a: 1, b: [ 2, 3 ], c: { d: 4 } } }")
    }
}
