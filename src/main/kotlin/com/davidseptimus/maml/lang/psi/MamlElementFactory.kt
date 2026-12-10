package com.davidseptimus.maml.lang.psi

import com.davidseptimus.maml.lang.MamlFileType
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFileFactory
import com.intellij.psi.PsiParserFacade
import com.intellij.psi.util.PsiTreeUtil

/**
 * Creates MAML PSI elements by parsing text in a dummy file. The texts are MAML as written: a key's quotes and
 * escapes are the caller's.
 */
object MamlElementFactory {

    /** The key spelled [text], which may be quoted. */
    fun createKey(project: Project, text: String): MamlKey =
        createKeyValue(project, text, "null").key ?: throw IllegalStateException("Not a key: $text")

    /** The key value `keyText: valueText`. */
    fun createKeyValue(project: Project, keyText: String, valueText: String): MamlKeyValue =
        (createValue(project, "{ $keyText: $valueText }") as? MamlObject)?.keyValueList?.firstOrNull()
            ?: throw IllegalStateException("Failed to create key-value element")

    /** The value [text] parses to, or null when it has none. Errors are the caller's to check. */
    fun createValue(project: Project, text: String): MamlValue? =
        PsiTreeUtil.getChildOfType(createFile(project, text), MamlValue::class.java)

    /** A comma token. */
    fun createComma(project: Project): PsiElement =
        createValue(project, "[1, 2]")!!.node.findChildByType(MamlTypes.COMMA)!!.psi

    /** A whitespace token spelled [text]. */
    fun createWhitespace(project: Project, text: String): PsiElement =
        PsiParserFacade.getInstance(project).createWhiteSpaceFromText(text)

    /** A dummy MAML file with [text]. */
    fun createFile(project: Project, text: String): MamlFile =
        PsiFileFactory.getInstance(project).createFileFromText("dummy.maml", MamlFileType, text) as MamlFile
}
