package com.davidseptimus.maml.testing

import com.intellij.platform.testFramework.core.FileComparisonFailedError
import com.intellij.testFramework.UsefulTestCase
import com.intellij.testFramework.VfsTestUtil

/**
 * Locations of test data and the golden-file comparison every MAML golden test goes through.
 *
 * Golden files record the behaviour of the code as it is, bugs included. To regenerate them after
 * an intended change, run `MAML_OVERWRITE_TESTDATA=1 ./gradlew test --rerun` and review the diff.
 * A missing golden file is written on the first run and that run fails, so a new case needs two runs.
 * The `<fold>` markup files in `testData/folding` are input and expectation at once; edit them by hand.
 */
object MamlTestData {
    const val ROOT = "src/test/testData"

    private val overwrite: Boolean = System.getenv("MAML_OVERWRITE_TESTDATA").let { it == "1" || it == "true" }

    fun path(relative: String): String = "$ROOT/$relative"

    fun assertSameLinesWithFile(filePath: String, actual: String) {
        if (overwrite) VfsTestUtil.overwriteTestData(filePath, actual, true)
        UsefulTestCase.assertSameLinesWithFile(filePath, actual)
    }

    /** Runs a platform helper that compares with [filePath] itself, and applies the overwrite switch to it. */
    fun checkGoldenFile(filePath: String, check: () -> Unit) {
        try {
            check()
        } catch (e: FileComparisonFailedError) {
            if (!overwrite) throw e
            VfsTestUtil.overwriteTestData(filePath, e.actualStringPresentation, true)
        }
    }
}

/**
 * Marks a test, or a golden case, that records behaviour an audit finding says is wrong.
 *
 * The test passes against today's code. When the finding is fixed the test turns red on purpose:
 * update its expectation (or regenerate its golden file) in the same change as the fix, and drop
 * this annotation. `findings` are IDs from the modernization audit, for example `PAR-1`.
 */
@Retention(AnnotationRetention.SOURCE)
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
annotation class KnownBroken(vararg val findings: String, val note: String = "")
