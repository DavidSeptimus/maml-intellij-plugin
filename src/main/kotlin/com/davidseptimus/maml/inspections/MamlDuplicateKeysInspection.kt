package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlMembers
import com.davidseptimus.maml.lang.psi.MamlObject
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlVisitor
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.codeInsight.template.impl.ConstantNode
import com.intellij.codeInspection.LocalInspectionTool
import com.intellij.codeInspection.ProblemDescriptor
import com.intellij.codeInspection.ProblemsHolder
import com.intellij.modcommand.ModCommand
import com.intellij.modcommand.ModCommandQuickFix
import com.intellij.modcommand.ModPsiUpdater
import com.intellij.modcommand.PsiUpdateModCommandQuickFix
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiElementVisitor

/**
 * Inspection that detects and highlights duplicate keys within MAML objects.
 *
 * According to JSON specification (and by extension, most JSON-like formats),
 * duplicate keys in an object are not allowed. While some parsers may accept them,
 * the behavior is typically undefined (usually the last value wins).
 *
 * This inspection helps catch these issues early.
 */
class MamlDuplicateKeysInspection : LocalInspectionTool(), DumbAware {

    override fun buildVisitor(holder: ProblemsHolder, isOnTheFly: Boolean): PsiElementVisitor {
        return object : MamlVisitor() {
            override fun visitObject(obj: MamlObject) {
                super.visitObject(obj)
                checkForDuplicateKeys(obj, holder)
            }
        }
    }

    private fun checkForDuplicateKeys(obj: MamlObject, holder: ProblemsHolder) {
        val members = obj.members ?: return
        val keyValues = MamlPsiUtil.properties(members)

        // Group key-value pairs by their key text
        val keyGroups = keyValues.groupBy { it.key.name }

        // Report duplicates
        for ((keyName, duplicates) in keyGroups) {
            if (duplicates.size > 1) {
                // All occurrences after the first are duplicates
                for (duplicate in duplicates.drop(1)) {
                    holder.registerProblem(
                        duplicate.key,
                        MamlBundle.message("inspection.duplicate.keys.message", MamlStringUtil.escape(keyName)),
                        RenameKeyQuickFix(),
                        NavigateToDuplicatesQuickFix(),
                    )
                }
            }
        }
    }

    /**
     * Renames only this occurrence: a structural rename would rename the first occurrence too, and every key
     * at the same path. The key gets the first free name (`name2`, `name3`...), which a template then lets
     * the user edit.
     */
    private class RenameKeyQuickFix : PsiUpdateModCommandQuickFix() {
        override fun getFamilyName(): String = MamlBundle.message("inspection.duplicate.keys.quickfix.rename")

        override fun applyFix(project: Project, element: PsiElement, updater: ModPsiUpdater) {
            val key = element as? MamlKey ?: return
            val taken = siblingKeys(key).mapTo(HashSet()) { it.name }
            val newName = generateSequence(2) { it + 1 }.map { key.name + it }.first { it !in taken }
            key.setName(newName)
            val range = key.reference?.rangeInElement ?: return
            updater.templateBuilder().field(key, range, "NAME", ConstantNode(range.substring(key.text)))
        }
    }

    private class NavigateToDuplicatesQuickFix : ModCommandQuickFix() {
        override fun getFamilyName(): String = MamlBundle.message("inspection.duplicate.keys.quickfix.navigate")

        override fun availableInBatchMode(): Boolean = false

        override fun perform(project: Project, descriptor: ProblemDescriptor): ModCommand {
            val key = descriptor.psiElement as? MamlKey ?: return ModCommand.nop()
            val others = siblingKeys(key).filter { it != key && it.name == key.name }
            others.singleOrNull()?.let { return ModCommand.select(it) }
            val document = key.containingFile.fileDocument
            val steps = others.map { other ->
                val line = document.getLineNumber(other.textOffset) + 1
                val title = MamlBundle.message("inspection.duplicate.keys.navigate.item", MamlStringUtil.escape(key.name), line)
                ModCommand.psiBasedStep(other, title, ModCommand::select, PsiElement::getTextRange)
            }
            return ModCommand.chooseAction(MamlBundle.message("inspection.duplicate.keys.navigate.title", MamlStringUtil.escape(key.name)), steps)
        }
    }

    private companion object {
        /** The keys of the properties in [key]'s object, [key] included. */
        fun siblingKeys(key: MamlKey): List<MamlKey> =
            MamlPsiUtil.properties(key.parent?.parent as? MamlMembers).map { it.key }
    }
}
