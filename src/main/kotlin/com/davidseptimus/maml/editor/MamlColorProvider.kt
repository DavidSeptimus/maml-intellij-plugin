package com.davidseptimus.maml.editor

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.lang.psi.MamlValue
import com.davidseptimus.maml.util.MamlColorText
import com.intellij.lang.ASTFactory
import com.intellij.openapi.command.CommandProcessor
import com.intellij.openapi.editor.ElementColorProvider
import com.intellij.openapi.util.Key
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

    /**
     * The platform's picker calls this with the token it was opened on for every colour the user picks.
     * Writing a colour replaces that token, so the original remembers its latest replacement.
     */
    override fun setColorTo(element: PsiElement, color: Color) {
        val token = element.getUserData(LATEST_TOKEN)?.takeIf { it.isValid } ?: element
        val colorText = colorText(token) ?: return
        val document = PsiDocumentManager.getInstance(token.project).getDocument(token.containingFile)
        CommandProcessor.getInstance().executeCommand(
            token.project,
            {
                val replacement = ASTFactory.leaf(MamlTypes.STRING, "\"${colorText.format(color)}\"")
                MamlPsiUtil.replaceVerbatim(token, replacement)
                element.putUserData(LATEST_TOKEN, replacement.psi)
            },
            MamlBundle.message("color.provider.command.name"),
            document,
        )
    }

    private fun colorText(element: PsiElement): MamlColorText? {
        if (element.elementType != MamlTypes.STRING || element.parent !is MamlValue) return null
        return MamlColorText.parse(element.text.removeSurrounding("\""))
    }

    private companion object {
        val LATEST_TOKEN = Key.create<PsiElement>("maml.color.latest.token")
    }
}
