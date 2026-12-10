package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.lang.psi.*
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.PsiFile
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
 * Pairs live in a `members` list and values in an `items` list, so insertion and removal work on
 * those lists rather than on the object or array itself. Separators follow the neighbouring
 * element: a comma when it shares a line with the previous one, and a newline (plus a comma if the
 * list already uses them) when it starts its own line.
 */
object MamlJsonSyntaxAdapter : JsonLikeSyntaxAdapter {

    override fun createProperty(name: String, value: String, project: Project): PsiElement {
        val key = if (MamlIdentifiers.isValidUnquotedKey(name)) name else MamlJsonPsiWalker.escapeInvalidIdentifier(name)
        // A string default arrives wrapped in quotes but not escaped.
        val valueText = if (value.length >= 2 && value.startsWith('"') && value.endsWith('"')) {
            "\"" + MamlStringUtil.escape(value.substring(1, value.length - 1)) + "\""
        } else {
            value
        }
        val pair = MamlElementFactory.createKeyValue(project, key, valueText)
        // The platform renders object and array defaults as YAML for languages other than JSON, and
        // passes an empty value when the property has no type; neither is a MAML value.
        if (pair.value != null && PsiTreeUtil.findChildOfType(pair.containingFile, PsiErrorElement::class.java) == null) return pair
        return MamlElementFactory.createKeyValue(project, key, "null")
    }

    override fun createEmptyArray(project: Project, preferInline: Boolean): PsiElement =
        MamlElementFactory.createFile(project, "[]").firstChild

    override fun addArrayItem(array: PsiElement, itemValue: String): PsiElement {
        val target = (array as? MamlValue)?.array ?: array as? MamlArray
            ?: throw IllegalArgumentException("Cannot add an item to a non-array element")
        val newItems = (MamlElementFactory.createFile(array.project, "[$itemValue]").firstChild as MamlValue).array!!.items!!
        val items = target.items ?: return (target.addAfter(newItems, target.firstChild) as MamlItems).valueList.single()
        val last = items.valueList.last()
        val added = items.addAfter(newItems.valueList.single(), last)
        insertSeparator(items, last)
        return added
    }

    override fun removeArrayItem(item: PsiElement) {
        val value = PsiTreeUtil.getParentOfType(item, MamlValue::class.java, false)?.takeIf { it.parent is MamlItems }
            ?: throw IllegalArgumentException("Cannot remove an item from a non-array element")
        removeFromList(value)
    }

    override fun ensureComma(self: PsiElement?, newElement: PsiElement?) {
        if (self !is MamlKeyValue || newElement !is MamlKeyValue) return
        if (PsiTreeUtil.skipWhitespacesAndCommentsForward(self).isComma()) return
        if (startsLine(newElement) && self.parent.node.findChildByType(MamlTypes.COMMA) == null) return
        self.parent.addAfter(createComma(self.project), self)
    }

    override fun removeIfComma(forward: PsiElement?) {
        if (forward.isComma()) forward!!.delete()
    }

    override fun fixWhitespaceBefore(initialElement: PsiElement?, element: PsiElement?): Boolean = true

    override fun adjustNewProperty(element: PsiElement): PsiElement = element

    override fun adjustPropertyAnchor(element: LeafPsiElement): PsiElement =
        throw IncorrectOperationException("MAML properties are always inserted into an object")

    /**
     * Inserts [newProperty] before [contextForInsertion] when that is a pair, or as the last pair
     * of the object it denotes otherwise.
     */
    override fun addProperty(contextForInsertion: PsiElement, newProperty: PsiElement): PsiElement {
        if (contextForInsertion is MamlKeyValue) {
            val members = contextForInsertion.parent
            val added = members.addBefore(newProperty, contextForInsertion)
            insertSeparator(members, added)
            return added
        }

        val obj = objectOf(contextForInsertion) ?: throw IllegalArgumentException("Cannot add a property to $contextForInsertion")
        val members = obj.members
        if (members == null) {
            val added = obj.addAfter(newProperty.parent, obj.firstChild) as MamlMembers
            return added.keyValueList.single()
        }
        val last = members.children.last { it is MamlKeyValue || it is MamlIncompleteKeyValue }
        val added = members.addAfter(newProperty, last)
        insertSeparator(members, last)
        return added
    }

    /** Deletes [property] together with one adjacent comma and the whitespace that kept it apart. */
    override fun removeProperty(property: PsiElement) {
        removeFromList(property)
    }

    private fun objectOf(element: PsiElement): MamlObject? = when (element) {
        is MamlObject -> element
        is MamlValue -> element.`object`
        is PsiFile -> (element.firstChild as? MamlValue)?.`object`
        else -> null
    }

    /**
     * Whitespace is removed before the element it separates: deleting the element first would merge
     * the whitespace on both sides into a new node and leave the old one invalid. The lexer splits a
     * run such as a newline and its indent into several whitespace tokens, so runs go together.
     */
    private fun removeFromList(element: PsiElement) {
        val list = element.parent
        val next = PsiTreeUtil.skipWhitespacesAndCommentsForward(element)
        val prev = PsiTreeUtil.skipWhitespacesAndCommentsBackward(element)
        val before = whitespaceBefore(element)
        when {
            next.isComma() -> {
                val after = whitespaceAfter(next!!)
                if (after.isEmpty() || after.hasNewline()) {
                    if (before.hasNewline()) before.deleteAll()
                } else {
                    after.deleteAll()
                }
                list.deleteChildRange(element, next)
            }
            prev.isComma() -> list.deleteChildRange(prev, element)
            prev != null -> {
                before.deleteAll()
                element.delete()
            }
            next != null -> {
                whitespaceAfter(element).deleteAll()
                element.delete()
            }
            else -> {
                val container = list.parent
                list.delete()
                deleteWhitespaceIn(container)
            }
        }
    }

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
        if (list.node.findChildByType(MamlTypes.COMMA) != null) list.addAfter(createComma(project), first)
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

    /** Whitespace that ends a line comment stays, or the closing bracket would join the comment. */
    private fun deleteWhitespaceIn(container: PsiElement) {
        container.firstChild.siblings().filterIsInstance<PsiWhiteSpace>().filter { it.prevSibling !is PsiComment }.toList()
            .forEach { it.delete() }
    }

    private fun startsLine(element: PsiElement): Boolean = whitespaceBefore(element).hasNewline()

    private fun PsiElement?.isComma(): Boolean = this?.elementType == MamlTypes.COMMA

    private fun createComma(project: Project): PsiElement =
        (MamlElementFactory.createFile(project, "[1, 2]").firstChild as MamlValue).array!!.items!!.node
            .findChildByType(MamlTypes.COMMA)!!.psi

    private fun whitespace(project: Project, text: String): PsiElement =
        PsiParserFacade.getInstance(project).createWhiteSpaceFromText(text)
}
