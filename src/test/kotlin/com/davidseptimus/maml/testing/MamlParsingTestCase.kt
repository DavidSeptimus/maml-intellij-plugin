package com.davidseptimus.maml.testing

import com.davidseptimus.maml.lang.MamlParserDefinition
import com.davidseptimus.maml.lang.psi.MamlFile
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.testFramework.ParsingTestCase

/**
 * Base class for MAML parser tests.
 *
 * Every parse goes through [ParsingTestCase.parseFile], so each one also runs
 * `ensureCorrectReparse` and the range consistency check. Golden dumps live in
 * `src/test/testData/<dataPath>/<testName>.txt` and are compared with [MamlTestData.assertSameLinesWithFile].
 */
abstract class MamlParsingTestCase(dataPath: String = "parser") :
    ParsingTestCase(dataPath, "maml", true, MamlParserDefinition()) {

    override fun getTestDataPath(): String = MamlTestData.ROOT

    /** Parses [text] with the reparse and range checks. */
    protected fun parseText(text: String): MamlFile = parseFile("test", text) as MamlFile

    /** Parses `<testName>.maml` and compares its PSI dump with `<testName>.txt`. */
    protected fun doTest() = doTest(true)

    protected fun errorsIn(file: PsiFile): List<PsiErrorElement> =
        PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java).toList()

    override fun checkResult(fullDataPath: String, targetDataName: String, file: PsiFile) {
        val dump = toParseTreeText(file, skipSpaces(), includeRanges()).trim()
        MamlTestData.assertSameLinesWithFile("$fullDataPath/$targetDataName.txt", dump)
    }
}
