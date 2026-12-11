package com.davidseptimus.maml.navigation

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlFile
import com.intellij.ide.actions.CopyReferenceAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataContext
import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiElement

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
        e.presentation.isEnabled = inMaml && query(e.dataContext, editor) != null
    }

    override fun actionPerformed(e: AnActionEvent) {
        if (query(e.dataContext, e.getData(CommonDataKeys.EDITOR)) == null) return
        super.actionPerformed(e)
    }

    /**
     * The element at the caret, whatever it is: a key, a value or punctuation. The default looks only for a reference
     * there, which a number or a plain string does not have.
     */
    override fun getPsiElements(dataContext: DataContext, editor: Editor?): List<PsiElement> {
        val element = mamlFile(editor)?.findElementAt(editor!!.caretModel.offset)
        return if (element != null) listOf(element) else super.getPsiElements(dataContext, editor)
    }

    override fun getQualifiedName(editor: Editor?, elements: List<PsiElement>): String? {
        val element = elements.singleOrNull() ?: return null
        return MamlValuePath.steps(element)?.let(MamlValuePath::mxQuery)
    }

    private fun query(dataContext: DataContext, editor: Editor?): String? = getQualifiedName(editor, getPsiElements(dataContext, editor))

    private fun mamlFile(editor: Editor?): MamlFile? {
        val project = editor?.project ?: return null
        return PsiDocumentManager.getInstance(project).getPsiFile(editor.document) as? MamlFile
    }
}
