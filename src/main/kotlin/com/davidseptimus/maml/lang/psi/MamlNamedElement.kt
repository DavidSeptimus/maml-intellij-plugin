package com.davidseptimus.maml.lang.psi

import com.intellij.psi.PsiNameIdentifierOwner

/**
 * A MAML key, the only named element: [MamlKey] implements it, with [MamlKeyMixin] behind it. Its members are
 * the key's, declared here because the grammar adds no methods of its own to [MamlKey].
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

    /**
     * Whether [getName] is the key's name: false for an unterminated key and for one with an invalid escape
     * sequence, whose name keeps the escape as written. Such a key, and every key under it, has no structural
     * path, so rename and Find Usages skip it. Duplicate-key checks and known-key completion skip it too.
     */
    val isNameKnown: Boolean
}