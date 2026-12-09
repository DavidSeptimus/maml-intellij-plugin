package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.lang.psi.*
import com.intellij.json.pointer.JsonPointerPosition
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.tree.TokenSet
import com.intellij.psi.util.parentOfType
import com.intellij.util.ThreeState
import com.jetbrains.jsonSchema.extension.JsonLikePsiWalker
import com.jetbrains.jsonSchema.extension.adapters.JsonPropertyAdapter
import com.jetbrains.jsonSchema.extension.adapters.JsonValueAdapter

object MamlJsonPsiWalker : JsonLikePsiWalker {
    override fun isName(element: PsiElement?): ThreeState {
        return if (element is MamlKey) ThreeState.YES else ThreeState.NO
    }

    override fun isPropertyWithValue(element: PsiElement): Boolean {
        return element is MamlKeyValue
    }

    override fun findElementToCheck(element: PsiElement): PsiElement? {
        // For keys, return the entire key-value pair so schema lookup can find the property definition
        val key = element.parentOfType<MamlKey>()
        if (key != null) {
            return key.parent as? MamlKeyValue ?: key
        }

        // Otherwise check for value or key-value pair
        return element.parentOfType<MamlValue>() ?: element.parentOfType<MamlKeyValue>()
    }

    override fun findPosition(element: PsiElement, forceLastTransition: Boolean): JsonPointerPosition {
        val position = JsonPointerPosition()
        var current: PsiElement = element

        while (current !is PsiFile) {
            val parent = current.parent

            when {
                // Key in a key-value pair
                current is MamlKey && parent is MamlKeyValue -> {
                    if (current == element && !forceLastTransition) {
                        // Skip the current key if we're not forcing the last transition
                        // (used in completion where the key might be incomplete)
                    } else {
                        position.addPrecedingStep(current.name)
                    }
                }

                // Value in an array
                current is MamlValue && parent is MamlItems -> {
                    val grandParent = parent.parent
                    if (grandParent is MamlArray) {
                        val values = parent.valueList
                        val index = values.indexOf(current)
                        if (index >= 0) {
                            if (current != element || forceLastTransition) {
                                position.addPrecedingStep(index)
                            }
                        }
                    }
                }

                // KeyValue in Members
                current is MamlKeyValue && parent is MamlMembers -> {
                    val key = current.key.name
                    if (current != element || forceLastTransition) {
                        position.addPrecedingStep(key)
                    }
                }
            }

            current = parent
        }

        return position
    }

    override fun getPropertyNamesOfParentObject(originalPosition: PsiElement, computedPosition: PsiElement?): Set<String> {
        val obj = originalPosition.parentOfType<MamlObject>() ?: return emptySet()
        val members = obj.members ?: return emptySet()
        return members.keyValueList.mapNotNullTo(HashSet()) { kv ->
            kv.key.name
        }
    }

    override fun getParentPropertyAdapter(element: PsiElement): JsonPropertyAdapter? {
        val property = element.parentOfType<MamlKeyValue>(true) ?: return null
        return MamlJsonPropertyAdapter(property)
    }

    override fun isTopJsonElement(element: PsiElement): Boolean {
        return element is MamlFile
    }

    override fun createValueAdapter(element: PsiElement): JsonValueAdapter? {
        return MamlJsonValueAdapter.createAdapterByType(element)
    }

    override fun getRoots(file: PsiFile): List<PsiElement> {
        if (file !is MamlFile) return emptyList()
        return file.children.filterIsInstance<MamlValue>()
    }

    override fun getPropertyNameElement(property: PsiElement?): PsiElement? {
        return (property as? MamlKeyValue)?.key
    }

    override fun hasMissingCommaAfter(element: PsiElement): Boolean = false

    override fun acceptsEmptyRoot(): Boolean = true

    override fun requiresNameQuotes(): Boolean = false

    override fun allowsSingleQuotes(): Boolean = false

    override fun isValidIdentifier(string: String, project: Project?): Boolean =
        MamlIdentifiers.isValidUnquotedKey(string)

    override fun escapeInvalidIdentifier(identifier: String): String = buildString {
        append('"')
        for (c in identifier) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c < ' ') append("\\u{").append(Integer.toHexString(c.code)).append('}') else append(c)
            }
        }
        append('"')
    }

    override fun isQuotedString(element: PsiElement): Boolean =
        (element is MamlKey || element is MamlValue || element is MamlInvalidKey || element is MamlInvalidValue) &&
            element.node.firstChildNode?.elementType in QUOTED_STRINGS

    /**
     * Raw strings are handed to the validator as their content in double quotes, unescaped. That is
     * the form the platform compares enum values against, and it strips one quote per side for
     * pattern and length checks. The newline right after the opening quotes is not content.
     */
    override fun getNodeTextForValidation(element: PsiElement): String {
        val token = if (element is MamlValue) element.firstChild else element
        val text = token?.text ?: return element.text
        if (token.node.elementType != MamlTypes.MULTILINE_STRING || text.length < 6 || !text.endsWith("\"\"\"")) {
            return element.text
        }
        val content = text.substring(3, text.length - 3).removePrefix("\n")
        return "\"" + content + "\""
    }

    private val QUOTED_STRINGS =TokenSet.create(MamlTypes.STRING, MamlTypes.MULTILINE_STRING, MamlTypes.UNTERMINATED_STRING)
}