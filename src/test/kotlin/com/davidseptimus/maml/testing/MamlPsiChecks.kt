package com.davidseptimus.maml.testing

import com.intellij.psi.PsiFile
import com.intellij.psi.PsiFileFactory
import com.intellij.psi.impl.DebugUtil
import org.junit.Assert.assertEquals

/**
 * Like `PsiTestUtil.checkFileStructure`: the edited [file] has the tree a fresh parse of its text gives.
 * Error messages are left out. An edit leaves a neighbouring error's text as it was (`got '"200"'` after
 * the key became `200`) until the next reparse, and that is not a structural difference.
 */
fun checkFileStructureIgnoringErrorText(file: PsiFile) {
    val fresh = PsiFileFactory.getInstance(file.project).createFileFromText(file.name, file.fileType, file.text)
    assertEquals(withoutErrorText(DebugUtil.psiToString(fresh, true)), withoutErrorText(DebugUtil.psiToString(file, true)))
}

private fun withoutErrorText(dump: String): String = dump.replace(Regex("PsiErrorElement:.*"), "PsiErrorElement")
