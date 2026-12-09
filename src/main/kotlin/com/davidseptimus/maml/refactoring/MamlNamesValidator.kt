package com.davidseptimus.maml.refactoring

import com.davidseptimus.maml.lang.MamlIdentifiers
import com.intellij.lang.refactoring.NamesValidator
import com.intellij.openapi.project.Project

/**
 * Validates new key names for rename. Rename writes the name as-is (it does not add quotes), so
 * only names that are valid unquoted keys are accepted.
 */
class MamlNamesValidator : NamesValidator {

    override fun isKeyword(name: String, project: Project?): Boolean = name in KEYWORDS

    override fun isIdentifier(name: String, project: Project?): Boolean = MamlIdentifiers.isValidUnquotedKey(name)
}

private val KEYWORDS = setOf("true", "false", "null")
