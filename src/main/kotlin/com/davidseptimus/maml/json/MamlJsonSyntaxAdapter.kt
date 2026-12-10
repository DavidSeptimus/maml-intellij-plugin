package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.lang.psi.*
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
 * those lists rather than on the object or array itself. Separators follow the container: commas
 * on a single line, and newlines (plus commas if the list already uses them) across lines.
 */
object MamlJsonSyntaxAdapter : JsonLikeSyntaxAdapter {

    override fun createProperty(name: String, value: String, project: Project): PsiElement {
        val key = if (MamlIdentifiers.isValidUnquotedKey(name)) name else MamlJsonPsiWalker.escapeInvalidIdentifier(name)
        val pair = MamlElementFactory.createKeyValue(project, key, value)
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
        insertSeparator(items, last, isMultiline(target))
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
            insertSeparator(members, added, isMultiline(members.parent))
            return added
        }

        val obj = objectOf(contextForInsertion) ?: throw IllegalArgumentException("Cannot add a property to $contextForInsertion")
        val members = obj.members
        if (members == null) {
            val added = obj.addAfter(newProperty.parent, obj.firstChild) as MamlMembers
            return added.keyValueList.single()
        }
        val last = members.keyValueList.last()
        val added = members.addAfter(newProperty, last)
        insertSeparator(members, last, isMultiline(obj))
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
     * the whitespace on both sides into a new node and leave the old one invalid.
     */
    private fun removeFromList(element: PsiElement) {
        val list = element.parent
        val next = PsiTreeUtil.skipWhitespacesAndCommentsForward(element)
        val prev = PsiTreeUtil.skipWhitespacesAndCommentsBackward(element)
        val before = PsiTreeUtil.prevLeaf(element) as? PsiWhiteSpace
        when {
            next.isComma() -> {
                val after = PsiTreeUtil.nextLeaf(next!!) as? PsiWhiteSpace
                if (after == null || after.textContains('\n')) {
                    if (before != null && before.textContains('\n')) before.delete()
                } else {
                    after.delete()
                }
                list.deleteChildRange(element, next)
            }
            prev.isComma() -> list.deleteChildRange(prev, element)
            prev != null -> {
                before?.delete()
                element.delete()
            }
            next != null -> {
                (PsiTreeUtil.nextLeaf(element) as? PsiWhiteSpace)?.delete()
                element.delete()
            }
            else -> {
                val container = list.parent
                list.delete()
                deleteWhitespaceIn(container)
            }
        }
    }

    /** Puts a separator between [first] and the list element that follows it, indented like [first]. */
    private fun insertSeparator(list: PsiElement, first: PsiElement, multiline: Boolean) {
        val project = list.project
        if (!multiline) {
            list.addAfter(whitespace(project, " "), first)
            list.addAfter(createComma(project), first)
            return
        }
        list.addAfter(whitespace(project, "\n" + indentOf(first)), first)
        if (list.node.findChildByType(MamlTypes.COMMA) != null) list.addAfter(createComma(project), first)
    }

    private fun indentOf(element: PsiElement): String {
        val text = (PsiTreeUtil.prevLeaf(element) as? PsiWhiteSpace)?.text ?: return ""
        return text.substringAfterLast('\n', missingDelimiterValue = "")
    }

    /** Whitespace that ends a line comment stays, or the closing bracket would join the comment. */
    private fun deleteWhitespaceIn(container: PsiElement) {
        container.firstChild.siblings().filterIsInstance<PsiWhiteSpace>().filter { it.prevSibling !is PsiComment }.toList()
            .forEach { it.delete() }
    }

    private fun isMultiline(container: PsiElement): Boolean = container.textContains('\n')

    private fun PsiElement?.isComma(): Boolean = this?.elementType == MamlTypes.COMMA

    private fun createComma(project: Project): PsiElement =
        (MamlElementFactory.createFile(project, "[1, 2]").firstChild as MamlValue).array!!.items!!.node
            .findChildByType(MamlTypes.COMMA)!!.psi

    private fun whitespace(project: Project, text: String): PsiElement =
        PsiParserFacade.getInstance(project).createWhiteSpaceFromText(text)
}
