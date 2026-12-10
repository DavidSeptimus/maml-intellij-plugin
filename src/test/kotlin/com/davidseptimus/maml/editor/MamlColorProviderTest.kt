package com.davidseptimus.maml.editor

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.openapi.application.WriteAction
import com.intellij.openapi.editor.ElementColorProvider
import com.intellij.psi.PsiElement
import com.intellij.util.ui.ColorIcon
import java.awt.Color
import java.util.Locale

/**
 * The colour swatch and picker go through the platform [ElementColorProvider] (ANN-1).
 */
class MamlColorProviderTest : MamlCodeInsightTestCase() {

    private val provider get() = ElementColorProvider.EP_NAME.extensionList.filterIsInstance<MamlColorProvider>().single()

    fun testColorOfAStringValue() {
        configure("""{ fg: "#11223380<caret>" }""")
        assertEquals(Color(0x11, 0x22, 0x33, 0x80), provider.getColorFrom(leafAtCaret()))
    }

    fun testNoColorOnAKey() {
        configure("""{ "#112<caret>233": 1 }""")
        assertNull(provider.getColorFrom(leafAtCaret()))
    }

    fun testNoColorOnTheValueComposite() {
        configure("""{ fg: "#112233<caret>" }""")
        assertNull(provider.getColorFrom(leafAtCaret().parent))
    }

    fun testSwatchIsShownInTheGutter() {
        configure("{\n  fg: \"#112233\"\n  bg: \"rgba(1, 2, 3, 0.5)\"\n  name: \"plain\"\n}")
        myFixture.doHighlighting()
        assertEquals(2, myFixture.findAllGutters().count { it.icon is ColorIcon })
    }

    fun testSettingAColorKeepsHexAlpha() {
        configure("""{ fg: "#11223380<caret>" }""")
        setColor(Color(0x44, 0x55, 0x66, 0x40))
        myFixture.checkResult("""{ fg: "#44556640" }""")
    }

    fun testSettingAColorKeepsRgbaInAnyLocale() {
        val defaultLocale = Locale.getDefault()
        Locale.setDefault(Locale.GERMANY)
        try {
            configure("""{ fg: "rgba(17, 34, 51, 0.5)<caret>" }""")
            setColor(Color(68, 85, 102, 128))
            myFixture.checkResult("""{ fg: "rgba(68, 85, 102, 0.5)" }""")
            assertEquals(Color(68, 85, 102, 128), provider.getColorFrom(leafAtCaret()))
        } finally {
            Locale.setDefault(defaultLocale)
        }
    }

    fun testEveryColorFromOnePickerSessionIsApplied() {
        configure("""{ fg: "#112233<caret>" }""")
        val token = leafAtCaret()
        for (color in listOf(Color(0x44, 0x55, 0x66), Color(0x77, 0x88, 0x99), Color(0xAA, 0xBB, 0xCC))) {
            WriteAction.run<RuntimeException> { provider.setColorTo(token, color) }
        }
        myFixture.checkResult("""{ fg: "#aabbcc" }""")
    }

    fun testAPickerSessionKeepsTheOriginalNotation() {
        configure("""{ fg: "rgb(10, 20, 30)<caret>" }""")
        val token = leafAtCaret()
        for (color in listOf(Color(10, 20, 30, 128), Color(10, 20, 30))) {
            WriteAction.run<RuntimeException> { provider.setColorTo(token, color) }
        }
        myFixture.checkResult("""{ fg: "rgb(10, 20, 30)" }""")
    }

    private fun leafAtCaret(): PsiElement = myFixture.file.findElementAt(myFixture.caretOffset - 1)!!

    private fun setColor(color: Color) {
        WriteAction.run<RuntimeException> { provider.setColorTo(leafAtCaret(), color) }
    }
}
