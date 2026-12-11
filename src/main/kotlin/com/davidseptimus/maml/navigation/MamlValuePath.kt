package com.davidseptimus.maml.navigation

import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlFile
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlValue
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.PsiFile

/**
 * The path from the root of a MAML file to a key or array item: the one walk behind Copy Reference
 * ([MamlQualifiedNameProvider]) and Copy mx Query ([MamlCopyMxQueryAction]), each of which formats it its own way.
 */
sealed interface MamlPathStep {
    /** A property, by its decoded name. */
    data class Key(val name: String) : MamlPathStep

    /** An item of an array, by its position. */
    data class Index(val index: Int) : MamlPathStep
}

object MamlValuePath {

    /**
     * The steps from the root down to [element], outermost first, or null when it has none: outside a MAML file, at the
     * root itself, in a stray value that only recovery placed, or in or under a key that is no property
     * ([MamlPsiUtil.propertyKey]: an invalid key, or a key without its colon) or whose name is not known
     * ([com.davidseptimus.maml.lang.psi.MamlNamedElement.isNameKnown]).
     */
    fun steps(element: PsiElement): List<MamlPathStep>? {
        if (element.containingFile !is MamlFile) return null
        val steps = ArrayList<MamlPathStep>()
        var current: PsiElement = element
        while (current !is PsiFile) {
            val parent = current.parent ?: break
            when {
                current is MamlKeyValue -> steps.add(MamlPathStep.Key(MamlPsiUtil.propertyKey(current)?.takeIf { it.isNameKnown }?.name ?: return null))
                current is MamlValue && parent is MamlArray -> steps.add(MamlPathStep.Index(parent.valueList.indexOf(current)))
                current is MamlValue && parent is PsiErrorElement -> return null
            }
            current = parent
        }
        return steps.asReversed().takeIf { it.isNotEmpty() }
    }

    /**
     * The JSON plugin's format (`JsonQualifiedNameProvider`): names joined by dots, indices in brackets, and a `$`
     * before a leading bracket (`a.list[1].c`, `$[0].id`). It adds one thing: a name that MAML would need to quote
     * ([MamlIdentifiers.isValidUnquotedKey] is false) is written in brackets as a MAML quoted string, so the path stays
     * unambiguous (`$["a.b"].c`).
     */
    fun qualifiedName(steps: List<MamlPathStep>): String {
        val path = steps.joinToString("") { step ->
            when (step) {
                is MamlPathStep.Index -> "[${step.index}]"
                is MamlPathStep.Key ->
                    if (MamlIdentifiers.isValidUnquotedKey(step.name)) ".${step.name}" else "[${MamlStringUtil.toQuotedString(step.name)}]"
            }
        }
        return if (path.startsWith("[")) "$$path" else path.removePrefix(".")
    }

    /**
     * The query format of mx, the MAML command line tool: `.a.list[1].c`, and `.[0].id` for a path that starts at a root
     * array. mx reads a name after a dot only when it is a plain identifier, `[a-zA-Z_][a-zA-Z_0-9]*`. Any other name
     * (dotted, dashed, numeric), and the keywords `true`, `false` and `null`, are written jq-style in brackets as a MAML
     * quoted string: `.["a.b"].c`, `.a["my key"]`.
     */
    fun mxQuery(steps: List<MamlPathStep>): String = buildString {
        for ((i, step) in steps.withIndex()) {
            val first = i == 0
            when (step) {
                is MamlPathStep.Index -> append(if (first) ".[" else "[").append(step.index).append(']')
                is MamlPathStep.Key ->
                    if (isMxIdentifier(step.name)) {
                        append('.').append(step.name)
                    } else {
                        append(if (first) ".[" else "[").append(MamlStringUtil.toQuotedString(step.name)).append(']')
                    }
            }
        }
    }

    private val MX_IDENTIFIER = Regex("[a-zA-Z_][a-zA-Z_0-9]*")

    private val KEYWORDS = setOf("true", "false", "null")

    private fun isMxIdentifier(name: String): Boolean = MX_IDENTIFIER.matches(name) && name !in KEYWORDS
}
