package com.davidseptimus.maml.hints

import com.davidseptimus.maml.lang.MamlLanguage
import com.davidseptimus.maml.testing.KnownBroken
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

    @KnownBroken(
        "UNLISTED-INLAY-PREVIEW",
        note = "preview.maml writes markers as '/*< # n items #>*/'; the platform only strips '/*<#', so Settings shows them as text. Not in the audit.",
    )
    fun testSettingsPreviewKeepsMalformedMarkers() {
        val preview = javaClass.classLoader.getResource("inlayProviders/maml.hints.array/preview.maml")!!.readText()
        // Each real hint is rendered next to the marker text that was left in the document.
        val expected = Regex("""/\*< (# .*? #)>\*/""").replace(preview) { "/*<${it.groupValues[1]}>*/" + it.value }
        doTestPreview(expected, MamlInlayHintsProvider.PROVIDER_ID, MamlInlayHintsProvider(), MamlLanguage)
    }
}
