package com.davidseptimus.maml

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.util.text.StringUtil
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil
import java.io.File

class MamlDescriptionExamplesTest : MamlCodeInsightTestCase() {

    fun testDescriptionExamplesAreValidMaml() {
        val descriptions = File("src/main/resources").walk()
            .filter { it.extension == "html" && it.parentFile.path.contains("Descriptions") }
            .sortedBy { it.path }
            .toList()
        assertNotEmpty(descriptions)
        val failures = descriptions.flatMap { file ->
            PRE.findAll(file.readText()).map { asMamlDocument(it.groupValues[1]) }.mapNotNull { text ->
                errorsIn(text).takeIf { it.isNotEmpty() }?.let { "${file.path}:\n$text\n-> $it" }
            }.toList()
        }
        assertEmpty(failures)
    }

    private fun asMamlDocument(html: String): String {
        val text = StringUtil.unescapeXmlEntities(html.replace(CODE_TAG, "")).trim()
        return if (text.startsWith("{") || text.startsWith("[")) text else "{\n$text\n}"
    }

    private fun errorsIn(text: String): List<String> {
        val file = configure(text)
        val parseErrors = PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java).map { it.errorDescription }
        val highlightErrors = myFixture.doHighlighting(HighlightSeverity.ERROR).mapNotNull { it.description }
        return (parseErrors + highlightErrors).distinct()
    }

    private companion object {
        val PRE = Regex("<pre>(.*?)</pre>", RegexOption.DOT_MATCHES_ALL)
        val CODE_TAG = Regex("</?code>")
    }
}
