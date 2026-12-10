package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.lang.STRING_LITERALS
import com.davidseptimus.maml.lang.psi.*
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.json.pointer.JsonPointerPosition
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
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
        // For keys, return the entire key-value pair so schema lookup can find the property definition.
        // A key with no colon yet is a name being typed: return the key, so completion offers names.
        val key = element.parentOfType<MamlKey>(withSelf = true)
        if (key != null) {
            val keyValue = key.parent as? MamlKeyValue ?: return key
            return if (keyValue.node.findChildByType(MamlTypes.COLON) == null) key else keyValue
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
                // KeyValue in Members. From its own key, the step is the name being completed: skip it
                // unless forced.
                current is MamlKeyValue && parent is MamlMembers -> {
                    val fromItself = current == element || current.key == element
                    if (!fromItself || forceLastTransition) {
                        position.addPrecedingStep(current.key.name)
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

    override fun escapeInvalidIdentifier(identifier: String): String = "\"" + MamlStringUtil.escape(identifier) + "\""

    override fun isQuotedString(element: PsiElement): Boolean =
        (element is MamlKey || element is MamlValue || element is MamlInvalidValue) &&
            element.node.firstChildNode?.elementType in QUOTED_STRINGS

    /**
     * String values are handed to the validator as their decoded content in double quotes, without
     * escaping it again. That is the form the platform compares enum values against, and it strips
     * one quote per side for pattern and length checks. A raw string drops the newline right after
     * its opening quotes; a quoted string has its escapes decoded.
     */
    override fun getNodeTextForValidation(element: PsiElement): String {
        val token = if (element is MamlValue) element.firstChild else element
        val text = token?.text ?: return element.text
        val content = when (token.node.elementType) {
            MamlTypes.MULTILINE_STRING ->
                if (text.length >= 6 && text.endsWith("\"\"\"")) text.substring(3, text.length - 3).removePrefix("\n") else null
            MamlTypes.STRING -> MamlStringUtil.unescape(text.removeSurrounding("\""))
            else -> null
        }
        return if (content == null) element.text else "\"" + content + "\""
    }

    private val QUOTED_STRINGS = STRING_LITERALS
}