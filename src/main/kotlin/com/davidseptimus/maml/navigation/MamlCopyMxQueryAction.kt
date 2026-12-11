package com.davidseptimus.maml.navigation

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.MamlFileType
import com.intellij.ide.actions.CopyReferenceAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.psi.PsiElement

/**
 * Copies the path of the key or array item at the caret as a query for mx, the MAML command line tool
 * (`mx file.maml .a.list[1].c`). Built like the JSON plugin's `JsonCopyPointerAction`: a Copy Reference with its own
 * format ([MamlValuePath.mxQuery]), shown only in MAML files. Where there is no path (the root, a stray value, under an
 * invalid key or a key whose name is not known) it is disabled and copies nothing, where Copy Reference would fall back
 * to the file name and line.
 */
class MamlCopyMxQueryAction : CopyReferenceAction() {

    override fun update(e: AnActionEvent) {
        super.update(e)
        e.presentation.text = MamlBundle.message("action.MamlCopyMxQuery.text")
        e.presentation.description = MamlBundle.message("action.MamlCopyMxQuery.description")
        val editor = e.getData(CommonDataKeys.EDITOR)
        val inMaml = editor != null && FileDocumentManager.getInstance().getFile(editor.document)?.fileType == MamlFileType
        e.presentation.isVisible = inMaml
        e.presentation.isEnabled = inMaml && e.presentation.isEnabled && query(e, editor) != null
    }

    override fun actionPerformed(e: AnActionEvent) {
        if (query(e, e.getData(CommonDataKeys.EDITOR)) == null) return
        super.actionPerformed(e)
    }

    override fun getQualifiedName(editor: Editor?, elements: List<PsiElement>): String? {
        val element = elements.singleOrNull() ?: return null
        return MamlValuePath.steps(element)?.let(MamlValuePath::mxQuery)
    }

    private fun query(e: AnActionEvent, editor: Editor?): String? = getQualifiedName(editor, getPsiElements(e.dataContext, editor))
}
