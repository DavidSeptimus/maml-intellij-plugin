package com.davidseptimus.maml.lang.psi

import com.intellij.psi.PsiElement

/** A MAML value. */
interface MamlValueElement : PsiElement {
    /** The value of a string or raw string, with its escapes decoded, or null for any other value. */
    val stringValue: String?
}
