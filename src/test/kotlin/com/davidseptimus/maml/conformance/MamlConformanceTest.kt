package com.davidseptimus.maml.conformance

import com.davidseptimus.maml.inspections.MamlJsonSchemaComplianceInspection
import com.davidseptimus.maml.json.MamlJsonPsiWalker
import com.davidseptimus.maml.lang.MamlLanguage
import com.davidseptimus.maml.lang.MamlLexerAdapter
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.intellij.codeInsight.daemon.impl.HighlightInfo
import com.intellij.codeInspection.LocalInspectionEP
import com.intellij.lang.annotation.HighlightSeverity
import com.intellij.openapi.util.text.StringUtil
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.TokenType
import com.intellij.psi.util.PsiTreeUtil
import com.jetbrains.jsonSchema.extension.adapters.JsonValueAdapter
import org.junit.AfterClass
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

@RunWith(Parameterized::class)
class MamlConformanceTest(private val case: ConformanceCase) : MamlCodeInsightTestCase() {

    override fun setUp() {
        super.setUp()
        val ownInspections = LocalInspectionEP.LOCAL_INSPECTION.extensionList
            .filter { it.language == MamlLanguage.id && it.implementationClass != MamlJsonSchemaComplianceInspection::class.java.name }
            .map { it.instantiateTool() }
        myFixture.enableInspections(*ownInspections.toTypedArray())
    }

    @Test
    fun conformance() {
        myFixture.openFileInEditor(myFixture.addFileToProject("test.maml", case.input).virtualFile)
        val result = try {
            when (case.kind) {
                CaseKind.PARSE -> checkParseCase()
                CaseKind.ERROR -> checkErrorCase()
            }
        } catch (e: Exception) {
            results.add(CaseResult(case, null, "the check threw $e"))
            throw e
        }
        results.add(result)
        val known = KNOWN_BROKEN[case.id]
        when {
            result.failure == null && known != null ->
                fail("${case.id} now passes. Remove it from KNOWN_BROKEN (it was listed as ${known.cause}: ${known.reason}).")
            result.failure != null && known == null ->
                fail("${case.id}: ${result.failure}")
        }
    }

    private fun checkParseCase(): CaseResult {
        val parserError = PsiTreeUtil.findChildOfType(myFixture.file, PsiErrorElement::class.java)
        if (parserError != null) {
            return CaseResult(case, Layer.PARSER, "parser error at ${upstreamPosition(parserError.textOffset)}: ${parserError.errorDescription}")
        }
        val error = errorProblems().firstOrNull()
        if (error != null) {
            return CaseResult(case, error.layer, "${error.layer.label} error at ${upstreamPosition(error.start)}: ${error.message}")
        }
        val expected = jsonValue(JsonParser.parseString(case.expected))
        val actual = try {
            adapterValue()
        } catch (e: Unreadable) {
            return CaseResult(case, null, "the value adapters cannot read ${e.message}")
        }
        return CaseResult(case, null, if (actual == expected) null else "value $actual, expected $expected")
    }

    private fun checkErrorCase(): CaseResult {
        val approved = APPROVED_DIFFERENCES[case.id]
        if (approved != null && approved.location == null) {
            val first = errorProblems().firstOrNull()
            return CaseResult(case, first?.layer, first?.let { "${it.layer.label} error at ${upstreamPosition(it.start)}: ${it.message}; approved to report none" })
        }
        val expected = approved?.location ?: ConformanceCorpus.upstreamLocation(case)
        val expectedText = (if (expected.caretColumn == null) "line ${expected.lineNumber}" else "${expected.lineNumber}:${expected.caretColumn}") +
            if (approved == null) " (upstream)" else " (approved difference)"
        val first = errorProblems().firstOrNull()
            ?: return CaseResult(case, null, "no error reported; expected one at $expectedText")
        val text = myFixture.file.text
        val onLine = StringUtil.offsetToLineNumber(text, first.start) + 1 == expected.lineNumber
        val nearColumn = expected.caretColumn == null ||
            tokenDistance(text, first.start, StringUtil.lineColToOffset(text, expected.lineNumber - 1, expected.caretColumn)) <= 1
        val failure = if (onLine && nearColumn) null else
            "first error at ${upstreamPosition(first.start)} (${first.layer.label}: ${first.message}); expected $expectedText"
        return CaseResult(case, first.layer, failure)
    }

    private fun errorProblems(): List<Problem> =
        myFixture.doHighlighting(HighlightSeverity.ERROR)
            .map { Problem(layerOf(it), it.startOffset, it.description.orEmpty()) }
            .sortedWith(compareBy(Problem::start, Problem::layer))

    private fun layerOf(info: HighlightInfo): Layer = when {
        info.isFromInspection -> Layer.INSPECTION
        info.isFromAnnotator -> Layer.ANNOTATOR
        info.isFromHighlightVisitor -> Layer.PARSER
        else -> error("Highlight from an unknown source: $info")
    }

    private fun upstreamPosition(offset: Int): String {
        val text = myFixture.file.text
        val line = StringUtil.offsetToLineNumber(text, offset)
        return "${line + 1}:${offset - StringUtil.lineColToOffset(text, line, 0)}"
    }

    private fun adapterValue(): Any? {
        val root = MamlJsonPsiWalker.getRoots(myFixture.file).singleOrNull() ?: throw Unreadable("a file without one root value")
        return read(MamlJsonPsiWalker.createValueAdapter(root) ?: throw Unreadable(root.text))
    }

    private fun read(adapter: JsonValueAdapter): Any? {
        val element = adapter.delegate
        return when {
            adapter.isObject -> adapter.asObject!!.propertyList.associate { property ->
                val name = property.name ?: throw Unreadable("the name of ${property.delegate.text}")
                name to read(property.values.singleOrNull() ?: throw Unreadable("the value of ${property.delegate.text}"))
            }
            adapter.isArray -> adapter.asArray!!.elements.map(::read)
            adapter.isNull -> null
            adapter.isBooleanLiteral -> MamlJsonPsiWalker.getNodeTextForValidation(element) == "true"
            adapter.isNumberLiteral -> MamlJsonPsiWalker.getNodeTextForValidation(element).toDouble()
            adapter.isStringLiteral -> MamlJsonPsiWalker.getNodeTextForValidation(element).let { it.substring(1, it.length - 1) }
            else -> throw Unreadable(element.text)
        }
    }

    private class Unreadable(what: String) : Exception(what)

    private enum class Layer(val label: String) {
        PARSER("parser"),
        ANNOTATOR("annotator"),
        INSPECTION("inspection"),
    }

    private data class Problem(val layer: Layer, val start: Int, val message: String)

    private data class CaseResult(val case: ConformanceCase, val firstErrorLayer: Layer?, val failure: String?)

    private enum class Cause(val label: String) {
        WRONG_POSITION("error reported at a different position"),
    }

    private data class Broken(val cause: Cause, val reason: String)

    private data class ApprovedDifference(val location: ErrorLocation?, val reason: String)

    companion object {

        private val KNOWN_BROKEN: Map<String, Broken> = emptyMap()

        private val APPROVED_DIFFERENCES: Map<String, ApprovedDifference> = mapOf(
            "error: raw string without closing" to ApprovedDifference(
                ErrorLocation(lineNumber = 1, caretColumn = 0),
                "Upstream reports the end of input on line 2; the plugin marks the opening quotes. The raw string runs to " +
                    "the end of the file, and the opening quotes show where the unclosed string starts.",
            ),
            "error: whitespace only" to ApprovedDifference(
                null,
                "The plugin's owner ruled that an empty or whitespace-only file shows no error in the IDE, so a new or " +
                    "emptied file is not marked. A file of only comments still reports \"Value expected\".",
            ),
        )

        private val results = ArrayList<CaseResult>()

        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun cases(): List<ConformanceCase> {
            val cases = CaseKind.entries.flatMap(ConformanceCorpus::load)
            val repeated = cases.groupBy { it.id }.filterValues { it.size > 1 }.keys
            require(repeated.isEmpty()) { "Case names repeat after numbering: $repeated" }
            val stale = KNOWN_BROKEN.keys - cases.map { it.id }.toSet()
            require(stale.isEmpty()) { "KNOWN_BROKEN names cases the corpus does not have: $stale" }
            val notErrorCases = APPROVED_DIFFERENCES.keys - cases.filter { it.kind == CaseKind.ERROR }.map { it.id }.toSet()
            require(notErrorCases.isEmpty()) { "APPROVED_DIFFERENCES names cases that are not error cases in the corpus: $notErrorCases" }
            val inBoth = KNOWN_BROKEN.keys intersect APPROVED_DIFFERENCES.keys
            require(inBoth.isEmpty()) { "Cases in both KNOWN_BROKEN and APPROVED_DIFFERENCES: $inBoth" }
            val sameAsUpstream = cases.filter { it.id in APPROVED_DIFFERENCES && APPROVED_DIFFERENCES.getValue(it.id).location == ConformanceCorpus.upstreamLocation(it) }
            require(sameAsUpstream.isEmpty()) { "APPROVED_DIFFERENCES gives upstream's own position for: $sameAsUpstream" }
            return cases
        }

        @JvmStatic
        @AfterClass
        fun printSummary() {
            println(summary(results))
        }

        private fun summary(results: List<CaseResult>): String = buildString {
            for (kind in CaseKind.entries) {
                val ofKind = results.filter { it.case.kind == kind }
                val (listed, unlisted) = ofKind.filter { it.failure != null }.partition { it.case.id in KNOWN_BROKEN }
                val approved = ofKind.count { it.failure == null && it.case.id in APPROVED_DIFFERENCES }
                appendLine(
                    "${kind.name.lowercase()}: ${ofKind.size - listed.size - unlisted.size - approved} pass, " +
                        "$approved pass as approved differences, ${listed.size} known-broken, ${unlisted.size} failing and not listed",
                )
                listed.groupBy { KNOWN_BROKEN.getValue(it.case.id).cause }.forEach { (cause, group) ->
                    appendLine("  ${cause.label}: ${group.size}")
                }
            }
            appendLine("error cases by the layer of the first error:")
            results.filter { it.case.kind == CaseKind.ERROR }.groupBy { it.firstErrorLayer?.label ?: "none" }.forEach { (layer, group) ->
                appendLine("  $layer: ${group.size}")
            }
            appendLine()
            appendLine("case\tlayer\tresult")
            for (result in results) {
                val passText = if (result.case.id in APPROVED_DIFFERENCES) "pass (approved difference)" else "pass"
                appendLine("${result.case.id}\t${result.firstErrorLayer?.label ?: "-"}\t${result.failure ?: passText}")
            }
        }

        private fun jsonValue(json: JsonElement): Any? = when {
            json.isJsonNull -> null
            json.isJsonObject -> json.asJsonObject.entrySet().associate { (key, value) -> key to jsonValue(value) }
            json.isJsonArray -> json.asJsonArray.map(::jsonValue)
            json.asJsonPrimitive.isBoolean -> json.asBoolean
            json.asJsonPrimitive.isNumber -> json.asDouble
            else -> json.asString
        }

        private fun tokenDistance(text: String, a: Int, b: Int): Int {
            val starts = ArrayList<Int>()
            val lexer = MamlLexerAdapter()
            lexer.start(text)
            while (lexer.tokenType != null) {
                if (lexer.tokenType != TokenType.WHITE_SPACE) starts.add(lexer.tokenStart)
                lexer.advance()
            }
            fun index(offset: Int) = starts.count { it <= offset }
            return Math.abs(index(a) - index(b))
        }
    }
}
