package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes
import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.codeInspection.LocalQuickFix
import com.intellij.codeInspection.ProblemDescriptor
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiElementVisitor

/**
 * Reports unquoted keys that are not identifiers. The grammar accepts any NUMBER as a key, but the
 * spec's identifier allows only letters, digits, `_` and `-`, so `1.5` and `1e+5` must be quoted.
 * Only NUMBER keys can fail.
 */
class MamlInvalidKeyInspection : LocalInspectionTool(), DumbAware {

    override fun buildVisitor(holder: ProblemsHolder, isOnTheFly: Boolean): PsiElementVisitor {
        return object : PsiElementVisitor() {
            override fun visitElement(element: PsiElement) {
                if (element !is MamlKey || element.node.firstChildNode?.elementType != MamlTypes.NUMBER) return
                // Without a colon a number is more likely a stray value than a key, so it gets only the parser error.
                if ((element.parent as? MamlKeyValue)?.let(MamlPsiUtil::hasColon) != true) return
                if (MamlIdentifiers.isValidUnquotedKey(element.text)) return
                holder.registerProblem(
                    element,
                    MamlBundle.message("inspection.invalid.key.not.identifier", element.text),
                    QuoteKeyQuickFix(),
                )
            }
        }
    }

    private class QuoteKeyQuickFix : LocalQuickFix {
        override fun getFamilyName(): String = MamlBundle.message("inspection.invalid.key.quickfix")

        override fun applyFix(project: Project, descriptor: ProblemDescriptor) {
            val key = descriptor.psiElement as? MamlKey ?: return
            // setName quotes a name that cannot be written unquoted.
            key.setName(key.name)
        }
    }
}
