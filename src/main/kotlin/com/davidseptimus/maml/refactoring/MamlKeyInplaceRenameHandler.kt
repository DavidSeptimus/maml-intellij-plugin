package com.davidseptimus.maml.refactoring

import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.lang.Language
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.command.impl.StartMarkAction
import com.intellij.openapi.util.TextRange
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.PsiNameIdentifierOwner
import com.intellij.psi.PsiNamedElement
import com.intellij.psi.util.elementType
import com.intellij.refactoring.rename.inplace.MemberInplaceRenameHandler
import com.intellij.refactoring.rename.inplace.MemberInplaceRenamer
import com.intellij.refactoring.rename.inplace.VariableInplaceRenamer

/**
 * In-place rename of a key. What is typed inside a quoted key is source text, so its escapes are decoded
 * into the new name. A key spelled with escapes is renamed in the dialog instead: the template starts
 * from the decoded name and would write it over the escaped text.
 */
class MamlKeyInplaceRenameHandler : MemberInplaceRenameHandler() {

    override fun isAvailable(element: PsiElement?, editor: Editor, file: PsiFile): Boolean {
        if (!editor.settings.isVariableInplaceRenameEnabled || element !is MamlKey) return false
        val reference = element.reference ?: return false
        return reference.rangeInElement.substring(element.text) == element.name
    }

    override fun createMemberRenamer(element: PsiElement, elementToRename: PsiNameIdentifierOwner, editor: Editor): MemberInplaceRenamer =
        MamlKeyInplaceRenamer(elementToRename as MamlKey, element, editor, elementToRename.name, elementToRename.name)
}

private class MamlKeyInplaceRenamer(
    key: MamlKey,
    substituted: PsiElement?,
    editor: Editor,
    initialName: String?,
    oldName: String?,
) : MemberInplaceRenamer(key, substituted, editor, initialName, oldName) {

    private val quoted = key.isQuoted && !key.isUnterminated

    /** The text inside a quoted key's quotes, as for its usages; the template would otherwise replace the quotes too. */
    override fun getRangeToRename(element: PsiElement): TextRange =
        if (element.elementType == MamlTypes.STRING) TextRange(1, element.textLength - 1) else super.getRangeToRename(element)

    override fun isIdentifier(newName: String?, language: Language?): Boolean =
        super.isIdentifier(newName, language) && (!quoted || MamlStringUtil.quotedStringValue("\"$newName\"") != null)

    override fun performRefactoringRename(newName: String, markAction: StartMarkAction) {
        super.performRefactoringRename(if (quoted) MamlStringUtil.unescape(newName) else newName, markAction)
    }

    override fun createInplaceRenamerToRestart(variable: PsiNamedElement, editor: Editor, initialName: String): VariableInplaceRenamer =
        MamlKeyInplaceRenamer(variable as MamlKey, substituted, editor, initialName, myOldName)
}
