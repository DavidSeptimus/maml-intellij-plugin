package com.davidseptimus.maml.structure

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.psi.*
import com.davidseptimus.maml.util.MamlStringUtil
import com.intellij.icons.AllIcons
import com.intellij.ide.projectView.PresentationData
import com.intellij.ide.structureView.StructureViewTreeElement
import com.intellij.ide.util.treeView.smartTree.SortableTreeElement
import com.intellij.ide.util.treeView.smartTree.TreeElement
import com.intellij.navigation.ItemPresentation
import com.intellij.openapi.util.text.StringUtil
import com.intellij.psi.NavigatablePsiElement
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil
import java.util.Locale
import javax.swing.Icon

private const val LOCATION_MAX_LENGTH = 30
private val WHITESPACE = Regex("\\s+")

/**
 * Structure view element for MAML files, modelled on the JSON structure view.
 *
 * Shows the file, key-value pairs, and the objects and arrays inside arrays that contain key-value pairs.
 * [arrayIndex] is the position of an object or array inside its parent array, or -1 for other elements.
 */
class MamlStructureViewElement(
    private val element: PsiElement,
    private val arrayIndex: Int = -1,
) : StructureViewTreeElement, SortableTreeElement {

    override fun getValue(): Any = element

    private val navigatable: NavigatablePsiElement?
        get() = element as? NavigatablePsiElement

    override fun navigate(requestFocus: Boolean) {
        navigatable?.navigate(requestFocus)
    }

    override fun canNavigate(): Boolean = navigatable?.canNavigate() == true

    override fun canNavigateToSource(): Boolean = navigatable?.canNavigateToSource() == true

    override fun getAlphaSortKey(): String = when {
        // Zero-padded so that alphabetical sorting keeps array order (2 before 10).
        arrayIndex >= 0 -> String.format(Locale.ROOT, "%010d", arrayIndex)
        element is MamlKeyValue -> MamlStringUtil.escape(element.key.name)
        else -> navigatable?.name ?: ""
    }

    override fun getPresentation(): ItemPresentation = when (element) {
        is MamlKeyValue -> KeyValuePresentation(element)
        is MamlObject -> PresentationData(MamlBundle.message("structure.view.object"), null, AllIcons.Json.Object, null)
        is MamlArray -> PresentationData(MamlBundle.message("structure.view.array"), null, AllIcons.Json.Array, null)
        else -> navigatable?.presentation ?: PresentationData()
    }

    override fun getChildren(): Array<TreeElement> {
        val container: PsiElement? = when (element) {
            is MamlFile -> PsiTreeUtil.getChildOfType(element, MamlValue::class.java)?.container()
            is MamlKeyValue -> element.value?.container()
            else -> element
        }
        return when (container) {
            is MamlObject -> MamlPsiUtil.properties(container.members)
                .map { MamlStructureViewElement(it) }
                .toTypedArray()

            is MamlArray -> container.items?.valueList.orEmpty()
                .mapIndexedNotNull { index, item -> arrayItemElement(item, index) }
                .toTypedArray()

            else -> TreeElement.EMPTY_ARRAY
        }
    }

    private fun arrayItemElement(item: MamlValue, index: Int): TreeElement? =
        item.container()?.takeIf { isShownArrayItem(it) }?.let { MamlStructureViewElement(it, index) }
}

/**
 * Whether [container], an object or array directly inside an array, gets its own node: objects with members and
 * arrays that contain key-value pairs, as in the JSON structure view.
 */
internal fun isShownArrayItem(container: PsiElement): Boolean = when (container) {
    is MamlObject -> MamlPsiUtil.properties(container.members).isNotEmpty()
    is MamlArray -> PsiTreeUtil.findChildrenOfType(container, MamlKeyValue::class.java).any(MamlPsiUtil::hasColon)
    else -> false
}

private fun MamlValue.container(): PsiElement? = `object` ?: array

private class KeyValuePresentation(private val keyValue: MamlKeyValue) : ItemPresentation {
    // Escaped so that keys with \n or \t stay on one row.
    override fun getPresentableText(): String = MamlStringUtil.escape(keyValue.key.name)

    override fun getLocationString(): String? {
        val value = keyValue.value ?: return null
        if (value.container() != null) return null
        // Bounded prefix so a huge raw string is not scanned on every repaint.
        val oneLine = value.text.trim().take(LOCATION_MAX_LENGTH * 4).replace(WHITESPACE, " ")
        return StringUtil.first(oneLine, LOCATION_MAX_LENGTH, true)
    }

    override fun getIcon(unused: Boolean): Icon = when {
        keyValue.value?.`object` != null -> AllIcons.Json.Object
        keyValue.value?.array != null -> AllIcons.Json.Array
        else -> AllIcons.Nodes.Property
    }
}
