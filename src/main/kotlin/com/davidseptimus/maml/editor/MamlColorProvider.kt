package com.davidseptimus.maml.editor

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.lang.psi.MamlValue
import com.davidseptimus.maml.util.MamlColorText
import com.intellij.openapi.command.CommandProcessor
import com.intellij.openapi.editor.ElementColorProvider
import com.intellij.psi.PsiDocumentManager
import com.intellij.psi.PsiElement
import com.intellij.psi.util.elementType
import java.awt.Color

/**
 * Shows a colour swatch in the gutter for string values written as `#RGB`, `#RRGGBB`, `#RRGGBBAA`,
 * `rgb(...)` or `rgba(...)`, and writes the picked colour back in the same notation.
 */
class MamlColorProvider : ElementColorProvider {

    override fun getColorFrom(element: PsiElement): Color? = colorText(element)?.color

    override fun setColorTo(element: PsiElement, color: Color) {
        val colorText = colorText(element) ?: return
        val document = PsiDocumentManager.getInstance(element.project).getDocument(element.containingFile)
        CommandProcessor.getInstance().executeCommand(
            element.project,
            { MamlPsiUtil.replaceWithToken(element, MamlTypes.STRING, "\"${colorText.format(color)}\"") },
            MamlBundle.message("color.provider.command.name"),
            document,
        )
    }

    private fun colorText(element: PsiElement): MamlColorText? {
        if (element.elementType != MamlTypes.STRING || element.parent !is MamlValue) return null
        return MamlColorText.parse(element.text.removeSurrounding("\""))
    }
}
