package com.davidseptimus.maml.structure

import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlFile
import com.davidseptimus.maml.lang.psi.MamlItems
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlObject
import com.intellij.ide.structureView.StructureViewModel
import com.intellij.ide.structureView.StructureViewModelBase
import com.intellij.ide.structureView.StructureViewTreeElement
import com.intellij.ide.util.treeView.smartTree.Sorter
import com.intellij.openapi.editor.Editor
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile

/**
 * Structure view model for MAML files.
 * Defines which elements are shown in the structure view and how they're sorted.
 */
class MamlStructureViewModel(psiFile: PsiFile, editor: Editor?) :
    StructureViewModelBase(psiFile, editor, MamlStructureViewElement(psiFile as MamlFile)),
    StructureViewModel.ElementInfoProvider {

    /** Only elements that have a node in the tree, so autoscroll from source selects the nearest shown one. */
    override fun isSuitable(element: PsiElement?): Boolean = when (element) {
        is MamlFile, is MamlKeyValue -> true
        is MamlObject, is MamlArray -> element.parent?.parent is MamlItems && isShownArrayItem(element)
        else -> false
    }

    override fun getSorters(): Array<Sorter> {
        return arrayOf(Sorter.ALPHA_SORTER)
    }

    override fun isAlwaysShowsPlus(element: StructureViewTreeElement): Boolean {
        return false
    }

    override fun isAlwaysLeaf(element: StructureViewTreeElement): Boolean {
        val value = element.value
        return value is MamlKeyValue && !hasObjectOrArrayValue(value)
    }

    private fun hasObjectOrArrayValue(keyValue: MamlKeyValue): Boolean {
        val value = keyValue.value ?: return false
        return value.`object` != null || value.array != null
    }
}