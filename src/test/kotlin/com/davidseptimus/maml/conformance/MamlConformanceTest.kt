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
        val upstream = ConformanceCorpus.upstreamLocation(case)
        val upstreamText = if (upstream.caretColumn == null) "line ${upstream.lineNumber}" else "${upstream.lineNumber}:${upstream.caretColumn}"
        val first = errorProblems().firstOrNull()
            ?: return CaseResult(case, null, "no error reported; upstream reports one at $upstreamText")
        val text = myFixture.file.text
        val onLine = StringUtil.offsetToLineNumber(text, first.start) + 1 == upstream.lineNumber
        val nearColumn = upstream.caretColumn == null ||
            tokenDistance(text, first.start, StringUtil.lineColToOffset(text, upstream.lineNumber - 1, upstream.caretColumn)) <= 1
        val failure = if (onLine && nearColumn) null else
            "first error at ${upstreamPosition(first.start)} (${first.layer.label}: ${first.message}); upstream reports $upstreamText"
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
            adapter.isNumberLiteral -> withoutNegativeZero(MamlJsonPsiWalker.getNodeTextForValidation(element).toDouble())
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
        EMPTY_DOCUMENT_ACCEPTED("document without a value accepted"),
        ESCAPE_NOT_REJECTED("escape not rejected"),
        WRONG_POSITION("error reported at a different position"),
    }

    private data class Broken(val cause: Cause, val reason: String)

    companion object {

        private val KNOWN_BROKEN: Map<String, Broken> = mapOf(
            "error: whitespace only" to Broken(
                Cause.EMPTY_DOCUMENT_ACCEPTED, "The grammar allows an empty file (mamlFile ::= value?); the ABNF requires a value.",
            ),
            "error: comment without value" to Broken(
                Cause.EMPTY_DOCUMENT_ACCEPTED, "A file with only a comment parses as an empty document, which the ABNF does not allow.",
            ),
            "error: invalid escape: lowercase hex digits not accepted" to Broken(
                Cause.ESCAPE_NOT_REJECTED,
                "\\u{263a} is accepted. maml.js rejects lowercase hex, but ABNF literals are case-insensitive, so HEXDIG allows it.",
            ),
            "error: raw string without closing" to Broken(
                Cause.WRONG_POSITION, "The annotator marks the opening quotes on line 1; upstream reports the end of input on line 2.",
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
                appendLine(
                    "${kind.name.lowercase()}: ${ofKind.size - listed.size - unlisted.size} pass, " +
                        "${listed.size} known-broken, ${unlisted.size} failing and not listed",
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
                appendLine("${result.case.id}\t${result.firstErrorLayer?.label ?: "-"}\t${result.failure ?: "pass"}")
            }
        }

        private fun withoutNegativeZero(value: Double): Double = if (value == 0.0) 0.0 else value

        private fun jsonValue(json: JsonElement): Any? = when {
            json.isJsonNull -> null
            json.isJsonObject -> json.asJsonObject.entrySet().associate { (key, value) -> key to jsonValue(value) }
            json.isJsonArray -> json.asJsonArray.map(::jsonValue)
            json.asJsonPrimitive.isBoolean -> json.asBoolean
            json.asJsonPrimitive.isNumber -> withoutNegativeZero(json.asDouble)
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
