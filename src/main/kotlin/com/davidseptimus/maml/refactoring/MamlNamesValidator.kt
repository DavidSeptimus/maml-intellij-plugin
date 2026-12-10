package com.davidseptimus.maml.refactoring

import com.intellij.lang.refactoring.NamesValidator
import com.intellij.openapi.project.Project

/**
 * Validates new key names for rename. Any non-empty name is a valid key: `MamlKeyMixin.setName`
 * quotes and escapes a name that cannot be written unquoted. No name is reserved; `true`, `false`
 * and `null` are valid unquoted keys (PAR-2).
 */
class MamlNamesValidator : NamesValidator {

    override fun isKeyword(name: String, project: Project?): Boolean = false

    override fun isIdentifier(name: String, project: Project?): Boolean = name.isNotEmpty()
}
