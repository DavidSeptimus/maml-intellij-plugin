package com.davidseptimus.maml

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.util.text.StringUtil
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil
import java.io.File

class MamlDescriptionExamplesTest : MamlCodeInsightTestCase() {

    fun testDescriptionExamplesAreValidMaml() {
        val examples = resources().flatMap { file ->
            when {
                file.name.endsWith(".html") -> PRE.findAll(file.readText()).map { htmlExample(it.groupValues[1]) }.toList()
                file.name.endsWith(".maml.template") -> listOf(file.readText().replace(SPOT_TAG, ""))
                file.name == "preview.maml" -> listOf(file.readText().replace(INLAY_MARKER, ""))
                else -> emptyList()
            }.map { file.path to it }
        }
        assertTrue("found ${examples.size} examples", examples.size >= 30)
        val failures = examples.mapNotNull { (path, text) ->
            errorsInDocumentOrEntries(text).takeIf { it.isNotEmpty() }?.let { "$path:\n$text\n-> $it" }
        }
        assertEmpty(failures)
    }

    private fun resources(): List<File> = listOf("inspectionDescriptions", "intentionDescriptions", "inlayProviders")
        .flatMap { File("src/main/resources/$it").walk().filter(File::isFile).toList() }
        .sortedBy { it.path }

    private fun htmlExample(html: String): String = StringUtil.unescapeXmlEntities(html.replace(CODE_TAG, "")).trim()

    // An example may show the entries of an object without its braces.
    private fun errorsInDocumentOrEntries(text: String): List<String> {
        val asWritten = errorsIn(text).ifEmpty { return emptyList() }
        val inBraces = errorsIn("{\n$text\n}").ifEmpty { return emptyList() }
        return listOf("as written: $asWritten", "in braces: $inBraces")
    }

    private fun errorsIn(text: String): List<String> {
        val file = configure(text)
        val parseErrors = PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java).map { it.errorDescription }
        val highlightErrors = myFixture.doHighlighting(HighlightSeverity.ERROR).mapNotNull { it.description }
        return (parseErrors + highlightErrors).distinct()
    }

    private companion object {
        val PRE = Regex("<pre[^>]*>(.*?)</pre>", RegexOption.DOT_MATCHES_ALL)
        val CODE_TAG = Regex("</?code[^>]*>")
        val SPOT_TAG = Regex("</?spot>")
        val INLAY_MARKER = Regex("""/\*<#.*?#>\*/""")
    }
}
