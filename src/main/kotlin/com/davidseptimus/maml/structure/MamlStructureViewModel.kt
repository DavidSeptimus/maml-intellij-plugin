package com.davidseptimus.maml.structure

import com.davidseptimus.maml.lang.psi.MamlArray
import com.davidseptimus.maml.lang.psi.MamlContainer
import com.davidseptimus.maml.lang.psi.MamlFile
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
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
    override fun isSuitable(element: PsiElement?): Boolean = element != null && hasNode(element)

    /**
     * Whether [element] has a node: the file, a property (a key with its colon), or an object or array in an array
     * that [isShownArrayItem] shows, each inside a container whose items are shown.
     */
    private fun hasNode(element: PsiElement): Boolean = when (element) {
        is MamlFile -> true
        is MamlKeyValue -> MamlPsiUtil.propertyKey(element) != null && itemsShown(element.parent)
        is MamlContainer -> MamlPsiUtil.isArrayItem(element) && isShownArrayItem(element) && itemsShown(element.parent)
        else -> false
    }

    /**
     * Whether the properties or items of [container] get nodes: those of the root value, of a property's value and of a
     * shown array item. Not those of a value that only recovery placed, such as a stray object.
     */
    private fun itemsShown(container: PsiElement?): Boolean = when (val parent = container?.parent) {
        is MamlFile -> true
        is MamlKeyValue -> hasNode(parent)
        is MamlArray -> hasNode(container)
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
        return value is MamlKeyValue && value.value !is MamlContainer
    }
}