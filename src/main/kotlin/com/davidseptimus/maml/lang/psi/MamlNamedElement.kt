package com.davidseptimus.maml.lang.psi

import com.intellij.psi.PsiNameIdentifierOwner

/**
 * Interface for MAML elements that have a name and can be renamed.
 * This is used for keys in key-value pairs to support refactoring operations.
 */
interface MamlNamedElement : PsiNameIdentifierOwner {
    /**
     * Returns the name of this element without quotes, with escape sequences decoded.
     */
    override fun getName(): String

    /**
     * Sets a new name for this element.
     * This will update the underlying text while preserving quotes if present.
     */
    override fun setName(name: String): MamlNamedElement

    /** Whether the key is written in quotes, closed or not. */
    val isQuoted: Boolean

    /** Whether the key is a quoted string with no closing quote, which runs to the end of its line. */
    val isUnterminated: Boolean
}