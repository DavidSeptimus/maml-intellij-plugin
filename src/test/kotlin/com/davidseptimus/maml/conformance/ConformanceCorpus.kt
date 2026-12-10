package com.davidseptimus.maml.conformance

import com.davidseptimus.maml.testing.MamlTestData
import java.io.File

enum class CaseKind(val file: String) {
    PARSE("parse.test.txt"),
    ERROR("error.test.txt"),
}

data class ConformanceCase(val kind: CaseKind, val name: String, val input: String, val expected: String) {

    val id: String get() = "${kind.name.lowercase()}: $name"

    override fun toString(): String = id
}

data class UpstreamLocation(val lineNumber: Int, val caretColumn: Int?)

object ConformanceCorpus {

    fun load(kind: CaseKind): List<ConformanceCase> =
        split(kind, File(MamlTestData.path("conformance/${kind.file}")).readText())

    /**
     * Splits a corpus file the way maml.js `test/utils.js` does: on `===`, then each case on its first
     * line break (the name) and on `---` (input before, expected after).
     */
    fun split(kind: CaseKind, content: String): List<ConformanceCase> {
        val seen = HashMap<String, Int>()
        return content.split("===").map { it.trim() }.filter { it.isNotEmpty() }.map { block ->
            val name = block.substringBefore('\n').trim()
            val body = if ('\n' in block) block.substringAfter('\n') else ""
            val parts = body.split("---")
            require(parts.size <= 2) { "Case '$name' has more than one '---'; maml.js would drop the text after the second." }
            val count = seen.merge(name, 1, Int::plus)!!
            ConformanceCase(kind, if (count == 1) name else "$name #$count", parts[0], parts.getOrElse(1) { "" })
        }
    }

    private val LINE = Regex("""on line (\d+)\.""")
    private val CARET = Regex("""^ {4}(\.*)\^$""")

    fun upstreamLocation(case: ConformanceCase): UpstreamLocation {
        val line = LINE.find(case.expected)?.groupValues?.get(1)?.toInt()
            ?: error("${case.id}: no 'on line N.' in upstream's message")
        val column = case.expected.lines().map { it.trimEnd() }.firstNotNullOfOrNull { CARET.find(it) }?.groupValues?.get(1)?.length
        return UpstreamLocation(line, column)
    }
}
