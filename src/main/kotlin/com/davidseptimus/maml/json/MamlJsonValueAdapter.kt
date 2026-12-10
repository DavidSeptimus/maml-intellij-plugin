package com.davidseptimus.maml.json

import com.davidseptimus.maml.lang.psi.*
import com.intellij.psi.PsiElement
import com.intellij.psi.impl.source.tree.LeafPsiElement
import com.jetbrains.jsonSchema.extension.adapters.JsonArrayValueAdapter
import com.jetbrains.jsonSchema.extension.adapters.JsonObjectValueAdapter
import com.jetbrains.jsonSchema.extension.adapters.JsonPropertyAdapter
import com.jetbrains.jsonSchema.extension.adapters.JsonValueAdapter

sealed class MamlJsonValueAdapter<T : PsiElement>(protected val element: T) : JsonValueAdapter {
    final override fun getDelegate(): PsiElement = element

    override fun isObject(): Boolean = false
    override fun isArray(): Boolean = false
    override fun isNull(): Boolean = false
    override fun isStringLiteral(): Boolean = false
    override fun isNumberLiteral(): Boolean = false
    override fun isBooleanLiteral(): Boolean = false

    override fun getAsObject(): JsonObjectValueAdapter? = null
    override fun getAsArray(): JsonArrayValueAdapter? = null

    companion object {
        fun createAdapterByType(value: PsiElement): MamlJsonValueAdapter<*>? = when (value) {
            is MamlObject -> MamlJsonObjectAdapter(value)
            is MamlArray -> MamlJsonArrayAdapter(value)
            is MamlValue, is MamlKey, is LeafPsiElement -> MamlJsonGenericValueAdapter(value)
            else -> null
        }
    }
}

/**
 * A scalar value, or a key used as its property's name, given as the element or as its token. A key is always a
 * string, whatever token spells it (`200`, `true`). A bare word and an unterminated string are no type at all.
 */
class MamlJsonGenericValueAdapter(value: PsiElement) : MamlJsonValueAdapter<PsiElement>(value) {
    private val owner: PsiElement = if (value is LeafPsiElement) value.parent else value

    override fun isStringLiteral(): Boolean = owner is MamlKey || owner is MamlStringLiteral || owner is MamlRawStringLiteral

    override fun isNumberLiteral(): Boolean = owner is MamlNumberLiteral

    override fun isBooleanLiteral(): Boolean = owner is MamlBooleanLiteral

    override fun isNull(): Boolean = owner is MamlNullLiteral
}

class MamlJsonArrayAdapter(array: MamlArray) : MamlJsonValueAdapter<MamlArray>(array), JsonArrayValueAdapter {
    private val childAdapters by lazy {
        element.valueList.mapNotNull { createAdapterByType(it) }
    }

    override fun isArray(): Boolean = true
    override fun isNull(): Boolean = false

    override fun getAsArray(): JsonArrayValueAdapter = this
    override fun getElements(): List<JsonValueAdapter> = childAdapters
}

class MamlJsonObjectAdapter(obj: MamlObject) : MamlJsonValueAdapter<MamlObject>(obj), JsonObjectValueAdapter {
    private val childAdapters by lazy {
        element.keyValueList.mapNotNull { kv -> MamlPsiUtil.propertyKey(kv)?.let { MamlJsonPropertyAdapter(kv, it) } }
    }

    override fun isObject(): Boolean = true
    override fun isNull(): Boolean = false

    override fun getAsObject(): JsonObjectValueAdapter = this
    override fun getPropertyList(): List<JsonPropertyAdapter> = childAdapters
}