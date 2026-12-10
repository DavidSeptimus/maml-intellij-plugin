package com.davidseptimus.maml.formatter

import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlObject
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes.*
import com.davidseptimus.maml.util.MamlSpacingUtil
import com.intellij.formatting.*
import com.intellij.lang.ASTNode
import com.intellij.psi.codeStyle.CommonCodeStyleSettings
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.TokenType
import com.intellij.psi.tree.TokenSet


private val MAML_OPEN_BRACES = TokenSet.create(LBRACKET, LBRACE)
private val MAML_CLOSE_BRACES = TokenSet.create(RBRACKET, RBRACE)
private val MAML_ALL_BRACES = TokenSet.orSet(MAML_OPEN_BRACES, MAML_CLOSE_BRACES)
private val MAML_CONTAINERS = TokenSet.create(ARRAY, OBJECT)
private val MAML_SEPARATORS = TokenSet.orSet(MAML_ALL_BRACES, TokenSet.create(COMMA))

/**
 * A block for [node], or with [entries], the block that groups the entries of the array or object [node]
 * between its brackets: from its first entry to its last, with the comments between them but not those
 * before the first entry or after the last. Entries wrap and indent as one group inside the brackets.
 */
class MamlBlock(
    private val parent: MamlBlock?,
    private val node: ASTNode,
    private val customSettings: MamlCodeStyleSettings,
    private val alignment: Alignment?,
    private val indent: Indent,
    private val wrap: Wrap?,
    private val spacingBuilder: SpacingBuilder,
    private val keepBlankLines: Int,
    private val entries: List<ASTNode>? = null,
) : ASTBlock {

    private val psiElement: PsiElement = node.psi

    private val isEntryList: Boolean get() = entries != null

    private val isContainer: Boolean = !isEntryList && MamlPsiUtil.hasElementType(node, MAML_CONTAINERS)

    // The wrap type constant for children of this block
    private val childWrapType: Int = when (psiElement) {
        is MamlObject -> customSettings.OBJECT_WRAPPING
        is MamlArray -> customSettings.ARRAY_WRAPPING
        else -> CommonCodeStyleSettings.DO_NOT_WRAP
    }

    // Shared wrap instance used by chop-down-if-long and wrap-always.
    // For wrap-if-long (WRAP_AS_NEEDED), each child gets its own Wrap via createChildWrap()
    // so items wrap independently based on line length.
    private val childWrap: Wrap? = when {
        // OBJECT/ARRAY: always shared (wraps the entries + closing brace as a group)
        isContainer -> Wrap.createWrap(childWrapType, true)
        // Entries with WRAP_AS_NEEDED: per-child (independent wrapping)
        childWrapType == CommonCodeStyleSettings.WRAP_AS_NEEDED -> null
        // Entries with other types: shared (chop-down or wrap-always)
        childWrapType != CommonCodeStyleSettings.DO_NOT_WRAP ->
            Wrap.createWrap(childWrapType, false)
        else -> null
    }

    private fun createChildWrap(): Wrap? = when (childWrapType) {
        CommonCodeStyleSettings.DO_NOT_WRAP -> null
        CommonCodeStyleSettings.WRAP_AS_NEEDED ->
            if (isEntryList)
                Wrap.createWrap(childWrapType, false) // new instance per child
            else
                childWrap // shared for OBJECT/ARRAY level
        else -> childWrap // shared for chop-down and wrap-always
    }
    private val propertyValueAlignment: Alignment? = when (psiElement) {
        is MamlObject -> Alignment.createAlignment(true)
        else -> null
    }

    private var subBlocks: List<Block>? = null

    override fun getNode(): ASTNode = node

    /** The first and last nodes this block covers: its entries' for an entry list, else its node. */
    private val firstNode: ASTNode get() = entries?.first() ?: node
    private val lastNode: ASTNode get() = entries?.last() ?: node

    override fun getTextRange(): TextRange = TextRange(firstNode.startOffset, lastNode.textRange.endOffset)

    override fun getSubBlocks(): List<Block> {
        if (subBlocks == null) {
            val propertyAlignment = customSettings.PROPERTY_ALIGNMENT
            val children = (entries ?: node.getChildren(null).toList()).filterNot { isWhitespaceOrEmpty(it) }
            val group = if (isContainer) entryRange(children) else null
            subBlocks = if (group == null) {
                children.map { makeSubBlock(it, propertyAlignment) }
            } else {
                children.subList(0, group.first).map { makeSubBlock(it, propertyAlignment) } +
                    entryListBlock(children.subList(group.first, group.last + 1)) +
                    children.subList(group.last + 1, children.size).map { makeSubBlock(it, propertyAlignment) }
            }
        }
        return subBlocks!!
    }

    /**
     * The positions in [children], the non-whitespace children of a container, of its first and last entry, or
     * null when it has none. Everything between its brackets but comments is part of an entry, a stray bracket
     * too.
     */
    private fun entryRange(children: List<ASTNode>): IntRange? {
        val isEntry = { child: ASTNode -> !MamlPsiUtil.isOwnBracket(child.psi) && !MamlPsiUtil.hasElementType(child, COMMENT) }
        val first = children.indexOfFirst(isEntry)
        return if (first < 0) null else first..children.indexOfLast(isEntry)
    }

    private fun entryListBlock(entries: List<ASTNode>): Block =
        MamlBlock(
            this,
            node,
            customSettings,
            null,
            Indent.getNormalIndent(),
            childWrap,
            spacingBuilder,
            keepBlankLines,
            entries,
        )

    private fun makeSubBlock(childNode: ASTNode, propertyAlignment: Int): Block {
        var indent = Indent.getNoneIndent()
        var alignment: Alignment? = null
        var wrap: Wrap? = null

        if (isContainer) {
            if (MamlPsiUtil.hasElementType(childNode, COMMA)) {
                wrap = Wrap.createWrap(WrapType.NONE, true)
            } else if (MamlPsiUtil.hasElementType(childNode, COMMENT)) {
                // Check if this is an inline comment (on same line as code)
                if (isInlineComment(childNode)) {
                    // Inline comments should not wrap to preserve their position on the same line
                    wrap = Wrap.createWrap(WrapType.NONE, true)
                } else {
                    // Line comments get normal wrapping and indentation
                    wrap = this.childWrap
                    indent = Indent.getNormalIndent()
                }
            } else if (!MamlPsiUtil.hasElementType(childNode, MAML_ALL_BRACES)) {
                wrap = this.childWrap
                indent = Indent.getNormalIndent()
            } else if (MamlPsiUtil.hasElementType(childNode, MAML_CLOSE_BRACES)) {
                wrap = this.childWrap
                // Closing braces alignment depends on context:
                // - If container is a property value (key: {...}), align with the key
                // - If container is an array item (e.g., [1,2,3,{...}]), align with start of line (array child level)
                // - Otherwise, align at the container's level
                indent = when {
                    MamlPsiUtil.isPropertyValue(psiElement) || MamlPsiUtil.isArrayItem(psiElement) -> {
                        // Property value case: braces should align with key
                        // Array item case: align with array's child indent level (start of items)
                        // The opening brace may appear after other items like [1,2,3,{
                        // Closing should align with where '1' starts, not where '{' is
                        Indent.getNoneIndent()
                    }

                    else -> {
                        // Other cases: use getSpaceIndent for proper wrapping behavior
                        Indent.getSpaceIndent(0, true)
                    }
                }
            }
        }
        // Handle wrapping of the entries of an array or object
        else if (isEntryList) {
            wrap = when {
                MamlPsiUtil.hasElementType(childNode, COMMA) -> Wrap.createWrap(WrapType.NONE, true)
                MamlPsiUtil.hasElementType(childNode, COMMENT) && isInlineComment(childNode) ->
                    Wrap.createWrap(WrapType.NONE, true)
                else -> createChildWrap()
            }
        }
        // Handle properties alignment
        else if (MamlPsiUtil.hasElementType(node, KEY_VALUE)) {
            parent?.propertyValueAlignment?.let { parentAlignment ->
                if (MamlPsiUtil.hasElementType(childNode, COLON) &&
                    propertyAlignment == MamlCodeStyleSettings.ALIGN_PROPERTY_ON_COLON
                ) {
                    alignment = parentAlignment
                } else if (MamlPsiUtil.isPropertyValue(childNode.psi) &&
                    propertyAlignment == MamlCodeStyleSettings.ALIGN_PROPERTY_ON_VALUE
                ) {
                    // A container's entries and closing bracket are placed relative to its aligned start.
                    alignment = parentAlignment
                }
            }
        } else if (childNode.elementType === MULTILINE_STRING || childNode.elementType === UNTERMINATED_MULTILINE_STRING) {
            // Multiline strings should preserve their internal indentation by aligning at absolute none indent level
            indent = Indent.getAbsoluteNoneIndent()
        }

        return MamlBlock(
            this,
            childNode,
            customSettings,
            alignment,
            indent,
            wrap,
            spacingBuilder,
            keepBlankLines,
        )
    }

    override fun getWrap(): Wrap? = wrap

    override fun getIndent(): Indent = indent

    override fun getAlignment(): Alignment? = alignment

    override fun getSpacing(child1: Block?, child2: Block): Spacing? {
        // Prevent line breaks before inline comments
        if (child1 != null && child2 is MamlBlock) {
            val node1 = (child1 as? MamlBlock)?.node
            val node2 = child2.node

            if (node1 != null &&
                MamlPsiUtil.hasElementType(node2, COMMENT) &&
                isInlineComment(node2)
            ) {
                // Force single space, no line breaks allowed for inline comments
                return Spacing.createSpacing(1, 1, 0, false, 0)
            }

            // Handle multiline string wrapping when enabled
            if (customSettings.WRAP_MULTILINE_STRINGS &&
                node1 != null &&
                MamlPsiUtil.hasElementType(node1, COLON) &&
                MamlPsiUtil.hasElementType(node2, RAW_STRING_LITERAL) &&
                MamlPsiUtil.hasElementType(node, KEY_VALUE)
            ) {
                // Force line break after colon before multiline string
                return Spacing.createSpacing(0, 0, 1, true, 0)
            }
        }

        betweenEntries(child1, child2)?.let { return it }

        return spacingBuilder.getSpacing(this, child1, child2)
    }

    /**
     * Inside an array or object, or at the top level of the file, the spacing between two neighbours on separate
     * lines that no comma or bracket rule covers, such as entries without a comma between them, or an entry and
     * a comment on its own line.
     * The line break stays, since entries without a comma need it, and blank lines follow "keep blank lines".
     * Neighbours on one line are left alone.
     */
    private fun betweenEntries(child1: Block?, child2: Block): Spacing? {
        if (!MamlPsiUtil.hasElementType(node, MAML_CONTAINERS) && psiElement !is PsiFile) return null
        val node1 = (child1 as? MamlBlock)?.lastNode ?: return null
        val node2 = (child2 as? MamlBlock)?.firstNode ?: return null
        if (MamlPsiUtil.hasElementType(node1, MAML_SEPARATORS) || MamlPsiUtil.hasElementType(node2, MAML_SEPARATORS)) return null
        if (!MamlSpacingUtil.lineBreakBetween(node1.psi, node2.psi)) return null
        return Spacing.createSpacing(0, 0, 1, true, keepBlankLines)
    }

    override fun getChildAttributes(newChildIndex: Int): ChildAttributes {
        return if (isContainer) {
            ChildAttributes(Indent.getNormalIndent(), null)
        } else {
            ChildAttributes(Indent.getNoneIndent(), null)
        }
    }

    override fun isIncomplete(): Boolean {
        if (isEntryList) return false
        val lastChildNode = node.lastChildNode
        return when {
            MamlPsiUtil.hasElementType(node, OBJECT) ->
                lastChildNode != null && lastChildNode.elementType != RBRACE

            MamlPsiUtil.hasElementType(node, ARRAY) ->
                lastChildNode != null && lastChildNode.elementType != RBRACKET

            MamlPsiUtil.hasElementType(node, KEY_VALUE) ->
                (psiElement as MamlKeyValue).value == null

            MamlPsiUtil.hasElementType(node, INVALID_VALUE, IDENTIFIER_LITERAL) ->
                true  // Always incomplete - partial/invalid value

            else -> false
        }
    }

    override fun isLeaf(): Boolean = !isEntryList && node.firstChildNode == null

    private fun isWhitespaceOrEmpty(node: ASTNode): Boolean =
        node.elementType == TokenType.WHITE_SPACE || node.textLength == 0

    /** Whether [commentNode] follows a sibling on the same line, rather than starting a line of its own. */
    private fun isInlineComment(commentNode: ASTNode): Boolean {
        var prev = commentNode.treePrev
        while (prev != null && (prev.elementType == TokenType.WHITE_SPACE || prev.textLength == 0)) prev = prev.treePrev
        return prev != null && !MamlSpacingUtil.lineBreakBetween(prev.psi, commentNode.psi)
    }
}
