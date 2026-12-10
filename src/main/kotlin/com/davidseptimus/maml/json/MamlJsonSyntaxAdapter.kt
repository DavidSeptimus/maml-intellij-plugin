package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.lang.psi.*
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.PsiParserFacade
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.impl.source.tree.LeafPsiElement
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.psi.util.elementType
import com.intellij.psi.util.siblings
import com.intellij.util.IncorrectOperationException
import com.jetbrains.jsonSchema.extension.JsonLikeSyntaxAdapter

/**
 * Edits MAML for the platform's schema quick fixes (add missing properties, remove a prohibited
 * property, fix a property name typo, replace a value with an allowed one).
 *
 * Separators follow the neighbouring element: a comma when it shares a line with the previous one,
 * and a newline (plus a comma if the object or array already uses them) when it starts its own line.
 */
object MamlJsonSyntaxAdapter : JsonLikeSyntaxAdapter {

    override fun createProperty(name: String, value: String, project: Project): PsiElement {
        val key = if (MamlIdentifiers.isValidUnquotedKey(name)) name else MamlJsonPsiWalker.escapeInvalidIdentifier(name)
        val pair = MamlElementFactory.createKeyValue(project, key, mamlValueText(value))
        if (pair.value != null && !hasErrors(pair)) return pair
        return MamlElementFactory.createKeyValue(project, key, "null")
    }

    /**
     * A string value arrives wrapped in quotes but not escaped. The platform also renders object and
     * array defaults as YAML for languages other than JSON, and passes an empty value when the
     * property has no type; callers fall back to `null` when the result does not parse.
     */
    private fun mamlValueText(value: String): String =
        if (value.length >= 2 && value.startsWith('"') && value.endsWith('"')) {
            "\"" + MamlStringUtil.escape(value.substring(1, value.length - 1)) + "\""
        } else {
            value
        }

    private fun hasErrors(element: PsiElement): Boolean =
        PsiTreeUtil.findChildOfType(element.containingFile, PsiErrorElement::class.java) != null

    override fun createEmptyArray(project: Project, preferInline: Boolean): PsiElement =
        MamlElementFactory.createFile(project, "[]").firstChild

    override fun addArrayItem(array: PsiElement, itemValue: String): PsiElement {
        val target = array as? MamlArray ?: throw IllegalArgumentException("Cannot add an item to a non-array element")
        val newItem = arrayItem(array.project, "[${mamlValueText(itemValue)}]") ?: arrayItem(array.project, "[null]")!!
        val last = target.valueList.lastOrNull() ?: return target.addAfter(newItem, target.firstChild)
        return appendToList(target, last, newItem)
    }

    /** The only item of the array [text], or null when it does not parse as one. */
    private fun arrayItem(project: Project, text: String): MamlValue? {
        val item = (MamlElementFactory.createFile(project, text).firstChild as? MamlArray)?.valueList?.singleOrNull() ?: return null
        return item.takeIf { !hasErrors(it) }
    }

    override fun removeArrayItem(item: PsiElement) {
        val value = PsiTreeUtil.getParentOfType(item, MamlValue::class.java, false)?.takeIf { it.parent is MamlArray }
            ?: throw IllegalArgumentException("Cannot remove an item from a non-array element")
        removeFromList(value)
    }

    override fun ensureComma(self: PsiElement?, newElement: PsiElement?) {
        if (self !is MamlKeyValue || newElement !is MamlKeyValue) return
        if (nextInList(self).isComma()) return
        if (startsLine(newElement) && !usesCommas(self.parent)) return
        self.parent.addAfter(createComma(self.project), self)
    }

    override fun removeIfComma(forward: PsiElement?) {
        if (forward.isComma()) forward!!.delete()
    }

    override fun fixWhitespaceBefore(initialElement: PsiElement?, element: PsiElement?): Boolean = true

    override fun adjustNewProperty(element: PsiElement): PsiElement = element

    override fun adjustPropertyAnchor(element: LeafPsiElement): PsiElement =
        objectOf(element) ?: throw IncorrectOperationException("No object to add a property to")

    /**
     * Inserts [newProperty] before [contextForInsertion] when that is a pair, or as the last pair
     * of the object it denotes otherwise.
     */
    override fun addProperty(contextForInsertion: PsiElement, newProperty: PsiElement): PsiElement {
        if (contextForInsertion is MamlKeyValue) {
            val obj = contextForInsertion.parent
            val added = obj.addBefore(newProperty, contextForInsertion)
            insertSeparator(obj, added)
            return added
        }

        val obj = objectOf(contextForInsertion) ?: throw IllegalArgumentException("Cannot add a property to $contextForInsertion")
        val last = obj.keyValueList.lastOrNull() ?: return obj.addAfter(newProperty, obj.firstChild)
        return appendToList(obj, last, newProperty)
    }

    /** Deletes [property] together with one adjacent comma and the whitespace that kept it apart. */
    override fun removeProperty(property: PsiElement) {
        removeFromList(property)
    }

    /**
     * The object [element] denotes: itself, none for another value, or for anything else (a leaf,
     * the file) the nearest object around it, falling back to the root object.
     */
    private fun objectOf(element: PsiElement): MamlObject? = when (element) {
        is MamlObject -> element
        is MamlValue -> null
        else -> PsiTreeUtil.getParentOfType(element, MamlObject::class.java)
            ?: PsiTreeUtil.getChildOfType(element.containingFile, MamlObject::class.java)
    }

    /**
     * Whitespace is removed before the element it separates: deleting the element first would merge
     * the whitespace on both sides into a new node and leave the old one invalid. Edits earlier in
     * the same fix can leave adjacent whitespace nodes, so whitespace is handled as runs.
     */
    private fun removeFromList(element: PsiElement) {
        val list = element.parent
        val next = nextInList(element)
        val prev = prevInList(element)
        val before = whitespaceBefore(element)
        when {
            next.isComma() -> {
                val after = whitespaceAfter(next!!)
                when {
                    after.isNotEmpty() && !after.hasNewline() -> after.deleteAll()
                    after.hasNewline() || !endsComment(before) -> before.deleteAll()
                }
                list.deleteChildRange(element, next)
            }
            prev.isComma() -> {
                prev!!.delete()
                deleteWithWhitespaceBefore(element)
            }
            prev != null -> deleteWithWhitespaceBefore(element)
            next != null -> {
                whitespaceAfter(element).deleteAll()
                element.delete()
            }
            else -> {
                element.delete()
                deleteWhitespaceIn(list)
            }
        }
    }

    /**
     * Deletes [element] and the whitespace before it, unless that whitespace ends a line comment
     * and nothing after [element] would: then the whitespace after it goes instead.
     */
    private fun deleteWithWhitespaceBefore(element: PsiElement) {
        val before = whitespaceBefore(element)
        val after = whitespaceAfter(element)
        if (endsComment(before) && !after.hasNewline()) after.deleteAll() else before.deleteAll()
        element.delete()
    }

    private fun endsComment(whitespace: List<PsiWhiteSpace>): Boolean =
        whitespace.isNotEmpty() && PsiTreeUtil.prevLeaf(whitespace.first()) is PsiComment

    /**
     * Adds [newElement] after [last], the last element of [list], an object or array. A line comment
     * after [last] stays with it: the new element goes on the next line, after the comment.
     */
    private fun appendToList(list: PsiElement, last: PsiElement, newElement: PsiElement): PsiElement {
        val comment = if (startsLine(last)) sameLineCommentAfter(last)?.takeIf { it.parent == list } else null
        if (comment == null) {
            val added = list.addAfter(newElement, last)
            insertSeparator(list, last)
            return added
        }
        val project = list.project
        if (usesCommas(list) && !nextInList(last).isComma()) {
            list.addAfter(createComma(project), last)
        }
        val added = list.addAfter(newElement, comment)
        list.addAfter(whitespace(project, "\n" + indentOf(last)), comment)
        return added
    }

    /**
     * The entry or comma after [element] in its object or array, or null at the closing bracket. The empty
     * error where a closer or separator is missing is not an entry.
     */
    private fun nextInList(element: PsiElement): PsiElement? = neighbourInList(element.nextSibling) { it.nextSibling }

    /** The entry or comma before [element] in its object or array, or null at the opening bracket. */
    private fun prevInList(element: PsiElement): PsiElement? = neighbourInList(element.prevSibling) { it.prevSibling }

    private fun neighbourInList(first: PsiElement?, step: (PsiElement) -> PsiElement?): PsiElement? =
        generateSequence(first, step)
            .firstOrNull { it !is PsiWhiteSpace && it !is PsiComment && it.textLength > 0 }
            ?.takeUnless(MamlPsiUtil::isOwnBracket)

    private fun sameLineCommentAfter(element: PsiElement): PsiComment? {
        var leaf = PsiTreeUtil.nextLeaf(element)
        while (leaf is PsiWhiteSpace && !leaf.textContains('\n') || leaf.isComma()) leaf = PsiTreeUtil.nextLeaf(leaf!!)
        return leaf as? PsiComment
    }

    private fun usesCommas(list: PsiElement): Boolean = list.node.findChildByType(MamlTypes.COMMA) != null

    /**
     * Puts a separator between [first] and the list element that follows it: a newline indented
     * like [first] when [first] starts its line, otherwise a comma on the same line.
     */
    private fun insertSeparator(list: PsiElement, first: PsiElement) {
        val project = list.project
        if (!startsLine(first)) {
            list.addAfter(whitespace(project, " "), first)
            list.addAfter(createComma(project), first)
            return
        }
        list.addAfter(whitespace(project, "\n" + indentOf(first)), first)
        if (usesCommas(list)) list.addAfter(createComma(project), first)
    }

    private fun indentOf(element: PsiElement): String =
        whitespaceBefore(element).joinToString("") { it.text }.substringAfterLast('\n', missingDelimiterValue = "")

    /** The whitespace tokens right before [element], in document order. */
    private fun whitespaceBefore(element: PsiElement): List<PsiWhiteSpace> =
        generateSequence(PsiTreeUtil.prevLeaf(element)) { PsiTreeUtil.prevLeaf(it) }
            .takeWhile { it is PsiWhiteSpace }.map { it as PsiWhiteSpace }.toList().asReversed()

    private fun whitespaceAfter(element: PsiElement): List<PsiWhiteSpace> =
        generateSequence(PsiTreeUtil.nextLeaf(element)) { PsiTreeUtil.nextLeaf(it) }
            .takeWhile { it is PsiWhiteSpace }.map { it as PsiWhiteSpace }.toList()

    private fun List<PsiWhiteSpace>.hasNewline(): Boolean = any { it.textContains('\n') }

    private fun List<PsiWhiteSpace>.deleteAll() = forEach { if (it.isValid) it.delete() }

    /**
     * Whitespace next to a comment stays: after a line comment it keeps the closing bracket off the
     * comment, and before one it keeps the comment on its own line.
     */
    private fun deleteWhitespaceIn(container: PsiElement) {
        container.firstChild.siblings().filterIsInstance<PsiWhiteSpace>()
            .filter { it.prevSibling !is PsiComment && it.nextSibling !is PsiComment }.toList()
            .forEach { it.delete() }
    }

    private fun startsLine(element: PsiElement): Boolean = whitespaceBefore(element).hasNewline()

    private fun PsiElement?.isComma(): Boolean = this?.elementType == MamlTypes.COMMA

    private fun createComma(project: Project): PsiElement =
        MamlElementFactory.createFile(project, "[1, 2]").firstChild.node.findChildByType(MamlTypes.COMMA)!!.psi

    private fun whitespace(project: Project, text: String): PsiElement =
        PsiParserFacade.getInstance(project).createWhiteSpaceFromText(text)
}
