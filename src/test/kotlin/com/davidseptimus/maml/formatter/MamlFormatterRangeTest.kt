package com.davidseptimus.maml.formatter

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.application.options.CodeStyle
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.psi.codeStyle.CodeStyleManager

/**
 * Reformats only the `<selection>` range, as Reformat Code on a selection does. The MAML pre-format
 * processors change nothing outside it (FMT-1).
 */
class MamlFormatterRangeTest : MamlCodeInsightTestCase() {

    private val settings: MamlCodeStyleSettings
        get() = CodeStyle.getSettings(project).getCustomSettings(MamlCodeStyleSettings::class.java)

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

    // The default options: comment spacing and trailing commas outside the selection stay as written.
    fun testDefaultOptionsLeaveTheRestAlone() {
        doTest(
            "{\n      first: 1\n#outside comment\n  <selection>a:      1\n  b:      2</selection>\n        last: [1, 2,]\n}",
            "{\n      first: 1\n#outside comment\n      a: 1\n      b: 2\n        last: [1, 2,]\n}",
        )
    }

    fun testKeyQuotingStaysInsideTheRange() {
        settings.KEY_QUOTING_STYLE = MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id
        doTest(
            "{\n  \"outside\": 1\n  <selection>\"inside\": 2\n  \"also\": 3</selection>\n  \"after\": 4\n}",
            "{\n  \"outside\": 1\n  inside: 2\n  also: 3\n  \"after\": 4\n}",
        )
    }

    fun testAddingQuotesStaysInsideTheRange() {
        settings.KEY_QUOTING_STYLE = MamlCodeStyleSettings.KeyQuotingStyle.ADD_QUOTES.id
        doTest(
            "{\n  outside: 1\n  <selection>inside: 2\n  also: 3</selection>\n  after: 4\n}",
            "{\n  outside: 1\n  \"inside\": 2\n  \"also\": 3\n  after: 4\n}",
        )
    }

    // The range handed back shrinks with the removed quotes, so formatting stops at the selection's end.
    fun testRangeFollowsTheRemovedQuotes() {
        settings.KEY_QUOTING_STYLE = MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id
        doTest(
            "{ <selection>\"a\":    1</selection>,    b:    2 }",
            "{a: 1,    b:    2 }",
        )
    }

    fun testCommaRemovalStaysInsideTheRange() {
        settings.REMOVE_COMMAS = true
        doTest(
            "{\n  a: 1, b: 2\n  <selection>c: 3, d: 4</selection>\n  e: 5, f: 6,\n}",
            "{\n  a: 1, b: 2\n  c: 3\n  d: 4\n  e: 5, f: 6,\n}",
        )
    }

    fun testTrailingCommaRemovalStaysInsideTheRange() {
        doTest(
            "{\n  a: [1, 2,]\n  <selection>b: [3, 4,]\n  c: 5</selection>\n  d: [6,]\n}",
            "{\n  a: [1, 2,]\n  b: [3, 4]\n  c: 5\n  d: [6,]\n}",
        )
    }

    fun testCommentSpacingStaysInsideTheRange() {
        doTest(
            "{\n  a: 1 #outside\n  <selection>b: 2 #inside\n  c: 3</selection> #after\n}",
            "{\n  a: 1 #outside\n  b: 2 # inside\n  c: 3 #after\n}",
        )
    }

    // Every pre-format option on at once, selection in the middle of a container.
    fun testAllOptionsLeaveTheRestAlone() {
        settings.KEY_QUOTING_STYLE = MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id
        settings.REMOVE_COMMAS = true
        settings.SPACE_AFTER_COMMENT_HASH = CommentHashSpaceOptions.EXACTLY_ONE.id
        doTest(
            """
            {
              "before": [1, 2,], #before
              <selection>"x": [3, 4,], #inside
              "y": 5,</selection>
              "after": [6, 7,], #after
            }
            """.trimIndent(),
            """
            {
              "before": [1, 2,], #before
              x: [
                3
                4
              ] # inside
              y: 5
              "after": [6, 7,], #after
            }
            """.trimIndent(),
        )
    }

    // Reformat with a selection of the whole file behaves like Reformat File.
    fun testWholeFileSelection() {
        settings.KEY_QUOTING_STYLE = MamlCodeStyleSettings.KeyQuotingStyle.REMOVE_QUOTES.id
        settings.REMOVE_COMMAS = true
        doTest(
            "<selection>{ \"a\": [1, 2,], #c\n\"b\": 3 }</selection>",
            "{\n  a: [\n    1\n    2\n  ] # c\n  b: 3\n}",
        )
    }

    // A comma on a line of its own goes with one of the line breaks around it, the one inside the selection.
    fun testCommaOnItsOwnLineLeavesNoBlankLine() {
        settings.REMOVE_COMMAS = true
        doTest("{\n  a: 1<selection>\n  ,</selection>\n  b: 2\n}", "{\n  a: 1\n  b: 2\n}")
    }

    // A comma alone on its line stays when neither line break around it is inside the range: removing it
    // would leave a blank line. (The platform then formats the space before the selected comma.)
    fun testCommaOnItsOwnLineStaysWhenItsLineBreaksAreOutside() {
        doTest("[\n  1\n  <selection>,</selection>\n]", "[\n  1,\n]")
    }

    // The gaps around a removed trailing comma become one, which the formatter then spaces.
    fun testGapsAroundARemovedTrailingCommaJoin() {
        doTest("[1 <selection>,</selection> ]", "[1]")
    }
}
