package com.davidseptimus.maml.editor

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.lang.psi.MamlStringLiteral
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
     * Writing a colour replaces that token, so the original token keeps the picker session: the notation it was
     * written in, and the token that holds the latest colour.
     */
    override fun setColorTo(element: PsiElement, color: Color) {
        val session = element.getUserData(SESSION) ?: Session(colorText(element) ?: return, element)
        val token = session.token.takeIf { it.isValid && colorText(it) != null } ?: return
        val document = PsiDocumentManager.getInstance(token.project).getDocument(token.containingFile)
        CommandProcessor.getInstance().executeCommand(
            token.project,
            {
                val replacement = ASTFactory.leaf(MamlTypes.STRING, "\"${session.notation.format(color)}\"")
                MamlPsiUtil.replaceVerbatim(token, replacement)
                element.putUserData(SESSION, Session(session.notation, replacement.psi))
            },
            MamlBundle.message("color.provider.command.name"),
            document,
        )
    }

    private fun colorText(element: PsiElement): MamlColorText? {
        if (element.elementType != MamlTypes.STRING || element.parent !is MamlStringLiteral) return null
        return MamlColorText.parse(element.text.removeSurrounding("\""))
    }

    private class Session(val notation: MamlColorText, val token: PsiElement)

    private companion object {
        val SESSION = Key.create<Session>("maml.color.picker.session")
    }
}
