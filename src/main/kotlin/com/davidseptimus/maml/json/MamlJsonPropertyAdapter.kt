package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlObject
import com.intellij.psi.PsiElement
import com.intellij.psi.util.parentOfType
import com.jetbrains.jsonSchema.extension.adapters.JsonObjectValueAdapter
import com.jetbrains.jsonSchema.extension.adapters.JsonPropertyAdapter
import com.jetbrains.jsonSchema.extension.adapters.JsonValueAdapter

/** A property: [keyValue] with its [key], [com.davidseptimus.maml.lang.psi.MamlPsiUtil.propertyKey]. */
class MamlJsonPropertyAdapter(private val keyValue: MamlKeyValue, private val key: MamlKey) : JsonPropertyAdapter {
    override fun getName(): String {
        return key.name
    }

    override fun getNameValueAdapter(): JsonValueAdapter {
        return MamlJsonGenericValueAdapter(key)
    }

    override fun getDelegate(): PsiElement = keyValue

    override fun getValues(): Collection<JsonValueAdapter> {
        val value = keyValue.value ?: return emptyList()
        val adapter = MamlJsonValueAdapter.createAdapterByType(value)
        return if (adapter != null) listOf(adapter) else emptyList()
    }

    override fun getParentObject(): JsonObjectValueAdapter? {
        val parent = keyValue.parentOfType<MamlObject>()
        return if (parent != null) MamlJsonObjectAdapter(parent) else null
    }
}