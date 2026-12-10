package com.davidseptimus.maml.annotators

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlInvalidKey
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.lang.ASTFactory
import com.intellij.modcommand.ActionContext
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.PsiUpdateModCommandAction
import com.intellij.openapi.project.DumbAware

/** Turns an invalid key (`a😂`) into a quoted key with the same name (`"a😂"`). */
class MamlQuoteInvalidKeyQuickFix(key: MamlInvalidKey) : PsiUpdateModCommandAction<MamlInvalidKey>(key), DumbAware {

    override fun getFamilyName(): String = MamlBundle.message("inspection.invalid.key.quickfix")

    override fun invoke(context: ActionContext, element: MamlInvalidKey, updater: ModPsiUpdater) {
        val key = ASTFactory.composite(MamlTypes.KEY).apply {
            rawAddChildren(ASTFactory.leaf(MamlTypes.STRING, MamlStringUtil.toQuotedString(element.text)))
        }
        MamlPsiUtil.replaceVerbatim(element, key)
    }
}
