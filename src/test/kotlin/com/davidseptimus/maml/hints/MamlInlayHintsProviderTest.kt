package com.davidseptimus.maml.hints

import com.intellij.codeInsight.hints.InlayDumpUtil
import com.intellij.testFramework.utils.inlays.declarative.DeclarativeInlayHintsProviderTestCase

class MamlInlayHintsProviderTest : DeclarativeInlayHintsProviderTestCase() {

    fun testArrayItemCounts() {
        doTestProvider(
            "test.maml",
            """
            {
              many: [1, 2, 3]/*<# 3 items #>*/
              one: ["x"]/*<# 1 item #>*/
              empty: []
              nested: [[1]/*<# 1 item #>*/, []]/*<# 2 items #>*/
            }
            """.trimIndent(),
            MamlInlayHintsProvider(),
        )
    }

    // Settings shows the preview with its markers removed and draws a hint for each one. The markers
    // must be exactly what the provider produces for that text.
    fun testSettingsPreview() {
        val preview = javaClass.classLoader.getResource("inlayProviders/maml.hints.array/preview.maml")!!.readText()
        assertFalse(InlayDumpUtil.removeInlays(preview).contains("/*<"))
        doTestProvider("preview.maml", preview, MamlInlayHintsProvider())
    }
}
