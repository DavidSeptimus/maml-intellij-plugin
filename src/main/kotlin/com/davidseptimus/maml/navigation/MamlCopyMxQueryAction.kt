package com.davidseptimus.maml.navigation

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlFile
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.ide.actions.CopyReferenceAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataContext
import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiWhiteSpace
import com.intellij.psi.tree.TokenSet
import com.intellij.psi.util.elementType

/**
 * Copies the path of the key or value at the caret as a query for mx, the MAML command line tool
 * (`mx file.maml .a.list[1].c`). Built like the JSON plugin's `JsonCopyPointerAction`: a Copy Reference with its own
 * format ([MamlValuePath.mxQuery]), shown only in MAML files, scratch files included. Where there is no path (the
 * root, a stray value, under an invalid key or a key whose name is not known) it is disabled and copies nothing, where
 * Copy Reference would fall back to the file name and line.
 */
class MamlCopyMxQueryAction : CopyReferenceAction() {

    override fun update(e: AnActionEvent) {
        super.update(e)
        e.presentation.text = MamlBundle.message("action.MamlCopyMxQuery.text")
        e.presentation.description = MamlBundle.message("action.MamlCopyMxQuery.description")
        val editor = e.getData(CommonDataKeys.EDITOR)
        val inMaml = mamlFile(editor) != null
        e.presentation.isVisible = inMaml
        // Right after typing, the tree lags behind the caret; actionPerformed commits and checks again.
        val project = editor?.project
        val committed = project != null && PsiDocumentManager.getInstance(project).isCommitted(editor.document)
        e.presentation.isEnabled = inMaml && (!committed || query(e.dataContext, editor) != null)
    }

    override fun actionPerformed(e: AnActionEvent) {
        val editor = e.getData(CommonDataKeys.EDITOR)
        editor?.project?.let { PsiDocumentManager.getInstance(it).commitDocument(editor.document) }
        if (query(e.dataContext, editor) == null) return
        super.actionPerformed(e)
    }

    /**
     * The element at the caret, whatever it is: a key, a value or punctuation. The default looks only for a reference
     * there, which a number or a plain string does not have. With the caret on the space, comma, colon or closing
     * bracket right after a word or a closing bracket, what is before the caret is taken: the value the caret is after.
     */
    override fun getPsiElements(dataContext: DataContext, editor: Editor?): List<PsiElement> {
        val file = mamlFile(editor) ?: return super.getPsiElements(dataContext, editor)
        val offset = editor!!.caretModel.offset
        val atCaret = file.findElementAt(offset)
        val before = if (offset > 0) file.findElementAt(offset - 1) else null
        val element = if (atCaret.isSeparator() && !before.isBlank()) before else atCaret ?: before
        return listOfNotNull(element)
    }

    private fun PsiElement?.isBlank(): Boolean = this == null || this is PsiWhiteSpace || this is PsiComment

    private fun PsiElement?.isSeparator(): Boolean = isBlank() || this?.elementType in SEPARATORS

    override fun getQualifiedName(editor: Editor?, elements: List<PsiElement>): String? {
        val element = elements.singleOrNull() ?: return null
        return MamlValuePath.steps(element)?.let(MamlValuePath::mxQuery)
    }

    private fun query(dataContext: DataContext, editor: Editor?): String? = getQualifiedName(editor, getPsiElements(dataContext, editor))

    private companion object {
        val SEPARATORS = TokenSet.create(MamlTypes.COMMA, MamlTypes.COLON, MamlTypes.RBRACE, MamlTypes.RBRACKET)
    }

    private fun mamlFile(editor: Editor?): MamlFile? {
        val project = editor?.project ?: return null
        return PsiDocumentManager.getInstance(project).getPsiFile(editor.document) as? MamlFile
    }
}
