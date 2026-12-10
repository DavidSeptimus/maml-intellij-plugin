package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.codeInsight.completion.CompletionContributor
import com.intellij.codeInsight.completion.CompletionParameters
import com.intellij.codeInsight.completion.CompletionResultSet
import com.intellij.codeInsight.completion.InsertionContext
import com.intellij.codeInsight.lookup.LookupElement
import com.intellij.codeInsight.lookup.LookupElementDecorator
import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiElement
import com.intellij.psi.tree.TokenSet
import com.intellij.psi.util.elementType
import com.intellij.util.ThreeState
import com.jetbrains.jsonSchema.ide.JsonSchemaService
import com.jetbrains.jsonSchema.impl.JsonSchemaCompletionContributor
import com.jetbrains.jsonSchema.impl.JsonSchemaObject
import com.jetbrains.jsonSchema.impl.JsonSchemaResolver
import com.jetbrains.jsonSchema.impl.tree.JsonSchemaNodeExpansionRequest

/**
 * Schema completion through the platform, as `JsonSchemaCompletionContributor.doCompletion(...,
 * stop = false)` does it, with MAML's string rules on top:
 *
 * - The platform builds string values from decoded text and inserts names and values verbatim
 *   inside a quoted string. MAML escapes them (not in a raw string, which has no escapes).
 * - Inside a quoted or raw string, a value replaces all the text typed before the caret.
 * - Keyword and known-key suggestions still mix in, except one the schema already offers (such as
 *   `true` for a boolean). At a key, a known key that no schema resolved for the object allows is
 *   dropped too.
 */
class MamlJsonSchemaCompletionContributor : CompletionContributor() {
    override fun fillCompletionVariants(parameters: CompletionParameters, result: CompletionResultSet) {
        val position = parameters.position
        val schema = JsonSchemaService.Impl.get(position.project).getSchemaObject(parameters.originalFile) ?: return
        val variants = JsonSchemaCompletionContributor.getCompletionVariants(
            schema, position, parameters.originalPosition ?: position, parameters.completionType,
        )
        val checkable = MamlJsonPsiWalker.findElementToCheck(position)
        val atKey = checkable != null && MamlJsonPsiWalker.isName(checkable) == ThreeState.YES
        val inQuotedString = position.elementType == MamlTypes.STRING || position.elementType == MamlTypes.UNTERMINATED_STRING
        val inRawString = position.elementType in RAW_STRINGS
        val escape: (String) -> String = when {
            inQuotedString -> MamlStringUtil::escape
            atKey || inRawString -> { name -> name }
            else -> ::escapeQuotedValue
        }
        // A raw string has no escapes, so a value it cannot hold (one with three quotes in a row, or ending in a quote)
        // is not offered there. Nor is an empty value, or one starting with a quote or a line break, on the line of the
        // opening quotes: only the line break after them would let a raw string hold it as it is.
        val onOpeningLine = inRawString && !position.text.startsWith(RAW_QUOTE + "\n")
        val offered = variants.map { MamlLookupElement(it, escape) }.filter {
            val value = it.lookupString
            val needsLineBreak = value.isEmpty() || value.startsWith('"') || value.startsWith('\n')
            !inRawString || MamlStringUtil.toRawString(value) != null && !(onOpeningLine && needsLineBreak)
        }
        // Inside a string a value replaces all the text before the caret, which may hold '/' or spaces.
        val schemaResult = when {
            inQuotedString -> result.withPrefixMatcher(quotedTextBeforeCaret(parameters))
            inRawString -> result.withPrefixMatcher(rawTextBeforeCaret(parameters))
            else -> result
        }
        schemaResult.addAllElements(offered)
        if (!atKey && offered.isEmpty()) return

        val offeredNames = offered.mapTo(HashSet()) { it.lookupString.removeSurrounding("\"") }
        val objectSchemas = if (atKey) objectSchemas(schema, checkable!!, position) else emptyList()
        result.runRemainingContributors(parameters) { other ->
            val name = other.lookupElement.lookupString.removeSurrounding("\"")
            val allowed = !atKey || objectSchemas.isEmpty() || objectSchemas.any { it.allowsProperty(MamlStringUtil.unescape(name)) }
            if (name !in offeredNames && allowed) result.passResult(other)
        }
    }

    private fun quotedTextBeforeCaret(parameters: CompletionParameters): String {
        val position = parameters.position
        return position.text.substring(1, parameters.offset - position.textRange.startOffset)
    }

    /** A raw string's text before the caret, without its opening quotes and the line break that may follow them. */
    private fun rawTextBeforeCaret(parameters: CompletionParameters): String {
        val position = parameters.position
        val caret = parameters.offset - position.textRange.startOffset
        return position.text.substring(minOf(RAW_QUOTE.length, caret), caret).removePrefix("\n")
    }

    private fun objectSchemas(root: JsonSchemaObject, key: PsiElement, position: PsiElement): Collection<JsonSchemaObject> {
        val pointer = MamlJsonPsiWalker.findPosition(key, false) ?: return emptyList()
        val request = JsonSchemaNodeExpansionRequest(MamlJsonPsiWalker.getParentPropertyAdapter(position)?.parentObject, false)
        return JsonSchemaResolver(key.project, root, pointer, request).resolve()
    }

    private fun JsonSchemaObject.allowsProperty(name: String): Boolean =
        additionalPropertiesAllowed || getPropertyByName(name) != null || getMatchingPatternPropertySchema(name) != null

    /** `"..."` holding decoded text becomes a MAML string literal. */
    private fun escapeQuotedValue(text: String): String =
        if (text.length >= 2 && text.startsWith('"') && text.endsWith('"')) {
            "\"" + MamlStringUtil.escape(text.substring(1, text.length - 1)) + "\""
        } else {
            text
        }
}

private const val RAW_QUOTE = "\"\"\""
private val RAW_STRINGS = TokenSet.create(MamlTypes.MULTILINE_STRING, MamlTypes.UNTERMINATED_MULTILINE_STRING)

/**
 * A platform lookup with MAML lookup strings. When picking a property, the platform inserts its
 * string default unescaped and selects it between the quotes; that selection is escaped here.
 */
private class MamlLookupElement(delegate: LookupElement, private val escape: (String) -> String) :
    LookupElementDecorator<LookupElement>(delegate) {

    private val text = escape(delegate.lookupString)

    override fun getLookupString(): String = text

    override fun getAllLookupStrings(): Set<String> = delegate.allLookupStrings.mapTo(HashSet(), escape)

    override fun handleInsert(context: InsertionContext) {
        super.handleInsert(context)
        escapeSelectedString(context.editor)
    }

    private fun escapeSelectedString(editor: Editor) {
        val selection = editor.selectionModel
        if (!selection.hasSelection()) return
        val start = selection.selectionStart
        val end = selection.selectionEnd
        val chars = editor.document.charsSequence
        if (start == 0 || end >= chars.length || chars[start - 1] != '"' || chars[end] != '"') return
        val raw = chars.subSequence(start, end).toString()
        val escaped = MamlStringUtil.escape(raw)
        if (escaped == raw) return
        editor.document.replaceString(start, end, escaped)
        selection.setSelection(start, start + escaped.length)
        editor.caretModel.moveToOffset(start + escaped.length)
    }
}
