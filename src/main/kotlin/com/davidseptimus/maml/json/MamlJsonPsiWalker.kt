package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.lang.psi.*
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.json.pointer.JsonPointerPosition
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.impl.source.tree.LeafPsiElement
import com.intellij.psi.util.parentOfType
import com.intellij.psi.util.siblings
import com.intellij.util.ThreeState
import com.jetbrains.jsonSchema.extension.JsonLikePsiWalker
import com.jetbrains.jsonSchema.extension.JsonLikeSyntaxAdapter
import com.jetbrains.jsonSchema.extension.adapters.JsonPropertyAdapter
import com.jetbrains.jsonSchema.extension.adapters.JsonValueAdapter

object MamlJsonPsiWalker : JsonLikePsiWalker {
    override fun isName(element: PsiElement?): ThreeState =
        if (element is MamlKey) ThreeState.YES else ThreeState.NO

    override fun isPropertyWithValue(element: PsiElement): Boolean {
        val pair = if (element is MamlKey) element.parent else element
        return pair is MamlKeyValue && pair.value != null
    }

    /** The closest key, value or pair around [element]; a key wins over the pair it belongs to. */
    override fun findElementToCheck(element: PsiElement): PsiElement? =
        PsiTreeUtil.getParentOfType(
            element, false,
            MamlKey::class.java, MamlValue::class.java, MamlKeyValue::class.java,
        )

    /**
     * Each pair adds its key's step once, as the walk passes from its key or value up to the pair,
     * or at the pair itself when the walk starts there. The step for [element]'s own pair or array
     * slot is added only with [forceLastTransition]. Null under an invalid key, which has no name to step by.
     */
    override fun findPosition(element: PsiElement, forceLastTransition: Boolean): JsonPointerPosition? {
        val position = JsonPointerPosition()
        var current: PsiElement = element

        while (current !is PsiFile) {
            val parent = current.parent ?: break
            val addStep = current != element || forceLastTransition
            when {
                parent is MamlKeyValue -> if (addStep) position.addPrecedingStep(parent.key?.name ?: return null)
                current is MamlKeyValue -> if (current == element && forceLastTransition) position.addPrecedingStep(current.key?.name ?: return null)
                current is MamlValue && parent is MamlArray ->
                    if (addStep) position.addPrecedingStep(parent.valueList.indexOf(current))
            }
            current = parent
        }

        return position
    }

    override fun getPropertyNamesOfParentObject(originalPosition: PsiElement, computedPosition: PsiElement?): Set<String> {
        val obj = originalPosition.parentOfType<MamlObject>() ?: return emptySet()
        return MamlPsiUtil.propertyKeys(obj).mapTo(HashSet()) { it.name }
    }

    /**
     * No adapter inside a key typed without its colon yet, whose pair is a different property, or inside a pair with
     * an invalid key, which has no name.
     */
    override fun getParentPropertyAdapter(element: PsiElement): JsonPropertyAdapter? {
        val property = element.parentOfType<MamlKeyValue>(true) ?: return null
        return MamlPsiUtil.propertyKey(property)?.let { MamlJsonPropertyAdapter(property, it) }
    }

    override fun isTopJsonElement(element: PsiElement): Boolean = element is MamlFile

    override fun createValueAdapter(element: PsiElement): JsonValueAdapter? = MamlJsonValueAdapter.createAdapterByType(element)

    override fun getRoots(file: PsiFile): List<PsiElement> {
        if (file !is MamlFile) return emptyList()
        return file.children.filterIsInstance<MamlValue>()
    }

    override fun getPropertyNameElement(property: PsiElement?): PsiElement? = (property as? MamlKeyValue)?.key

    /** True when the next pair starts on the same line without a comma, so an inserted value needs one. */
    override fun hasMissingCommaAfter(element: PsiElement): Boolean {
        val pair = element.parentOfType<MamlKeyValue>(true) ?: return false
        for (sibling in pair.siblings(forward = true, withSelf = false)) {
            when {
                sibling is PsiWhiteSpace -> if (sibling.textContains('\n')) return false
                sibling is PsiComment -> continue
                else -> return sibling is MamlKeyValue
            }
        }
        return false
    }

    override fun acceptsEmptyRoot(): Boolean = true

    override fun requiresNameQuotes(): Boolean = false

    override fun allowsSingleQuotes(): Boolean = false

    override fun isValidIdentifier(string: String, project: Project?): Boolean =
        MamlIdentifiers.isValidUnquotedKey(string)

    override fun escapeInvalidIdentifier(identifier: String): String = "\"" + MamlStringUtil.escape(identifier) + "\""

    override fun isQuotedString(element: PsiElement): Boolean =
        element is MamlStringLiteral || element is MamlRawStringLiteral ||
            element is MamlInvalidValue && !MamlPsiUtil.isInvalidWord(element) ||
            element is MamlKey && element.isQuoted

    override fun getSyntaxAdapter(project: Project): JsonLikeSyntaxAdapter = MamlJsonSyntaxAdapter

    /**
     * String values are handed to the validator as their decoded content in double quotes, without
     * escaping it again. That is the form the platform compares enum values against, and it strips
     * one quote per side for pattern and length checks. A raw string drops the newline right after
     * its opening quotes; a quoted string has its escapes decoded. A key, or its token, is its
     * name: a string however it is written (`200`, `true`).
     */
    override fun getNodeTextForValidation(element: PsiElement): String {
        val key = element as? MamlKey ?: element.parent as? MamlKey
        if (key != null) return "\"" + key.name + "\""
        val literal = if (element is LeafPsiElement) element.parent else element
        val content = (literal as? MamlValue)?.stringValue ?: return element.text
        return "\"" + content + "\""
    }
}
