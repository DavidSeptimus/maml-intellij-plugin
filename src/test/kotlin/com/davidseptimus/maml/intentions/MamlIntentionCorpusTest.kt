package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.lang.MamlLexerAdapter
import com.davidseptimus.maml.lang.psi.MamlElementFactory
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.davidseptimus.maml.testing.MamlTestData
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModCommandAction
import com.intellij.modcommand.ModUpdateFileText
import com.intellij.openapi.application.ReadAction
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil
import java.io.File

/**
 * Runs every MAML intention at every token of the sample and parser corpora (INT-2, INT-3).
 *
 * No run may drop or change a comment, and a run on a file without parse errors must not add one.
 */
class MamlIntentionCorpusTest : MamlCodeInsightTestCase() {

    private val actions: List<ModCommandAction> = listOf(
        ConvertToMultilineStringIntention(),
        ConvertToSingleLineStringIntention(),
        ExpandContentsIntention(),
        InlineContentsIntention(),
        RemoveCommasFromContainerIntention(),
    )

    fun testIntentionsKeepCommentsAndValidity() {
        val root = File(MamlTestData.ROOT)
        val files = listOf("samples", "parser").flatMap { dir -> File(root, dir).walk().filter { it.extension == "maml" }.toList() }
        assertNotEmpty(files)
        var runs = 0
        for (source in files.sortedBy { it.path }) {
            val text = source.readText()
            val file = configure(text)
            val valid = PsiTreeUtil.findChildOfType(file, PsiErrorElement::class.java) == null
            val comments = comments(text)
            for (action in actions) {
                for (offset in 0..text.length) {
                    val context = ActionContext.from(null, file).withOffset(offset)
                    val newText = ReadAction.compute<String?, RuntimeException> {
                        if (action.getPresentation(context) == null) return@compute null
                        action.perform(context).unpack().filterIsInstance<ModUpdateFileText>().singleOrNull()?.newText
                    } ?: continue
                    runs++
                    val where = "${action.familyName} at ${source.relativeTo(root)}:$offset"
                    assertEquals("$where changed the comments", comments, comments(newText))
                    if (valid) {
                        val result = MamlElementFactory.createFile(project, newText)
                        assertNull("$where made the file invalid:\n$newText", PsiTreeUtil.findChildOfType(result, PsiErrorElement::class.java))
                    }
                }
            }
        }
        assertTrue("no intention ran on the corpus", runs > 0)
    }

    private fun comments(text: String): List<String> {
        val lexer = MamlLexerAdapter()
        lexer.start(text)
        val result = mutableListOf<String>()
        while (lexer.tokenType != null) {
            if (lexer.tokenType == MamlTypes.COMMENT) result += lexer.tokenText.trimEnd()
            lexer.advance()
        }
        return result
    }
}
