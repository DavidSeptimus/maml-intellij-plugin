package com.davidseptimus.maml.formatter

import com.davidseptimus.maml.testing.KnownBroken
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.application.options.CodeStyle
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.codeStyle.CodeStyleManager

/**
 * Reformats only the `<selection>` range, as Reformat Code on a selection does.
 */
class MamlFormatterRangeTest : MamlCodeInsightTestCase() {

    private fun doTest(input: String, expected: String) {
        val file = configure(input)
        val selection = myFixture.editor.selectionModel
        WriteCommandAction.runWriteCommandAction(project) {
            CodeStyleManager.getInstance(project).reformatText(file, selection.selectionStart, selection.selectionEnd)
        }
        assertEquals(expected, myFixture.editor.document.text)
    }

    fun testOnlySelectedMembersAreRealigned() {
        doTest(
            "{\n  first:    1\n  <selection>second:    2</selection>\n  third:    3\n}",
            "{\n  first:    1\n  second: 2\n  third:    3\n}",
        )
    }

    @KnownBroken("FMT-1", note = "pre-format processors change the comment and the trailing comma outside the selection")
    fun testPreFormatProcessorsIgnoreTheRange() {
        doTest(
            "{\n      first: 1\n#outside comment\n  <selection>a:      1\n  b:      2</selection>\n        last: [1, 2,]\n}",
            "{\n      first: 1\n# outside comment\n      a: 1\n      b: 2\n      last: [1, 2]\n}",
        )
    }

    fun testKeyQuotingStaysInsideTheRange() {
        CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java).KEY_QUOTING_STYLE =
            MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id
        doTest(
            "{\n  \"outside\": 1\n  <selection>\"inside\": 2</selection>\n}",
            "{\n  \"outside\": 1\n  inside: 2\n}",
        )
    }
}
