package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.codeInsight.completion.CompletionContributor
import com.intellij.codeInsight.completion.CompletionParameters
import com.intellij.codeInsight.completion.CompletionResultSet
import com.intellij.codeInsight.lookup.LookupElement
import com.intellij.codeInsight.lookup.LookupElementDecorator
import com.intellij.psi.util.elementType
import com.jetbrains.jsonSchema.ide.JsonSchemaService
import com.jetbrains.jsonSchema.impl.JsonSchemaCompletionContributor

/**
 * Schema completion through the platform. Other MAML contributors (keywords, known keys) still add
 * theirs, as with `JsonSchemaCompletionContributor.doCompletion(..., stop = false)`.
 *
 * The platform inserts names and values verbatim inside a quoted string; MAML escapes them there
 * (not in a raw string, which has no escapes).
 */
class MamlJsonSchemaCompletionContributor : CompletionContributor() {
    override fun fillCompletionVariants(parameters: CompletionParameters, result: CompletionResultSet) {
        val position = parameters.position
        val schema = JsonSchemaService.Impl.get(position.project).getSchemaObject(parameters.originalFile) ?: return
        val variants = JsonSchemaCompletionContributor.getCompletionVariants(
            schema, position, parameters.originalPosition ?: position, parameters.completionType,
        )
        val insideQuotes = position.elementType == MamlTypes.STRING || position.elementType == MamlTypes.UNTERMINATED_STRING
        result.addAllElements(if (insideQuotes) variants.map(::escaped) else variants)
    }

    private fun escaped(element: LookupElement): LookupElement {
        val text = MamlStringUtil.escape(element.lookupString)
        if (text == element.lookupString) return element
        return object : LookupElementDecorator<LookupElement>(element) {
            override fun getLookupString(): String = text
            override fun getAllLookupStrings(): Set<String> = setOf(text)
        }
    }
}
