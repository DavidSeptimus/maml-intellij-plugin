package com.davidseptimus.maml.util

import com.davidseptimus.maml.lang.MamlIdentifiers
import com.davidseptimus.maml.lang.psi.MamlKey
import com.davidseptimus.maml.lang.psi.MamlKeyValue
import com.davidseptimus.maml.lang.psi.MamlPsiUtil
import com.davidseptimus.maml.lang.psi.MamlTypes

/**
 * Adding and removing the quotes of keys, shared by the formatter's key quoting option and the key
 * inspections. Whether a name may go unquoted is [MamlIdentifiers.unquotedKeyTokenType]'s call.
 */
object MamlKeyQuoting {

    /**
     * The name of [key] without its quotes, when it is quoted and can do without them where it is; null
     * otherwise. A name with an escape sequence keeps its quotes, so its spelling stays as written. A key
     * without its colon is a syntax error to fix first, so it is left as written.
     */
    fun unquotedText(key: MamlKey): String? {
        if ((key.parent as? MamlKeyValue)?.let(MamlPsiUtil::hasColon) != true) return null
        if (!key.isQuoted || key.isUnterminated) return null
        val content = key.text.substring(1, key.text.length - 1)
        return content.takeIf { MamlIdentifiers.unquotedKeyTokenType(it, key) != null }
    }

    /** Removes the quotes of [key] when [unquotedText] allows it. */
    fun unquote(key: MamlKey) {
        val content = unquotedText(key) ?: return
        val type = MamlIdentifiers.unquotedKeyTokenType(content, key) ?: return
        MamlPsiUtil.replaceWithToken(key.firstChild, type, content)
    }

    /** Whether [key] is written without quotes. */
    fun isUnquoted(key: MamlKey): Boolean = !key.isQuoted

    /** Puts an unquoted [key] in quotes. Its text needs no escaping: unquoted keys contain no `"` or `\`. */
    fun quote(key: MamlKey) {
        if (!isUnquoted(key)) return
        MamlPsiUtil.replaceWithToken(key.firstChild, MamlTypes.STRING, "\"${key.firstChild.text}\"")
    }
}
