package com.davidseptimus.maml.formatter

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.MamlLanguage
import com.intellij.psi.codeStyle.CodeStyleSettings
import com.intellij.psi.codeStyle.CommonCodeStyleSettings
import com.intellij.psi.codeStyle.CustomCodeStyleSettings

class MamlCodeStyleSettings(container: CodeStyleSettings) :
    CustomCodeStyleSettings(MamlLanguage.id, container) {

    @JvmField
    var SPACE_AFTER_COMMENT_HASH: Int = CommentHashSpaceOptions.AT_LEAST_ONE.id

    @JvmField
    var REMOVE_COMMAS: Boolean = false

    @JvmField
    var KEY_QUOTING_STYLE: Int = KeyQuotingStyle.DO_NOT_MODIFY.id

    @JvmField
    var SPACE_AFTER_COLON: Boolean = true

    @JvmField
    var SPACE_BEFORE_COLON: Boolean = false

    @JvmField
    var KEEP_TRAILING_COMMA: Boolean = false

    @JvmField
    var PROPERTY_ALIGNMENT: Int = PropertyAlignment.DO_NOT_ALIGN.id

    @JvmField
    @CommonCodeStyleSettings.WrapConstant
    var OBJECT_WRAPPING: Int = CommonCodeStyleSettings.WRAP_AS_NEEDED or CommonCodeStyleSettings.WRAP_ON_EVERY_ITEM

    @JvmField
    @CommonCodeStyleSettings.WrapConstant
    var ARRAY_WRAPPING: Int = CommonCodeStyleSettings.WRAP_AS_NEEDED or CommonCodeStyleSettings.WRAP_ON_EVERY_ITEM

    @JvmField
    var WRAP_MULTILINE_STRINGS: Boolean = false

    enum class PropertyAlignment(val id: Int, private val key: String) {
        DO_NOT_ALIGN(0, "formatter.align.properties.none"),
        ALIGN_ON_VALUE(1, "formatter.align.properties.on.value"),
        ALIGN_ON_COLON(2, "formatter.align.properties.on.colon");

        val description: String
            get() = MamlBundle.message(key)
    }

    enum class KeyQuotingStyle(val id: Int, private val key: String) {
        DO_NOT_MODIFY(0, "formatter.key_quoting.do_not_modify"),
        REMOVE_QUOTES(1, "formatter.key_quoting.remove_quotes"),
        ADD_QUOTES(2, "formatter.key_quoting.add_quotes");

        val description: String
            get() = MamlBundle.message(key)
    }

    companion object {
        const val DO_NOT_ALIGN_PROPERTY: Int = 0
        const val ALIGN_PROPERTY_ON_VALUE: Int = 1
        const val ALIGN_PROPERTY_ON_COLON: Int = 2
    }
}

enum class CommentHashSpaceOptions(val id: Int, val key: String) {
    ANY(0, "formatter.space_options.any"),
    AT_LEAST_ONE(1, "formatter.space_options.at_least_one"),
    EXACTLY_ONE(2, "formatter.space_options.exactly_one")
}
