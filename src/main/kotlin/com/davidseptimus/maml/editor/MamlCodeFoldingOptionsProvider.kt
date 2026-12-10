package com.davidseptimus.maml.editor

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.settings.MamlSettings
import com.intellij.application.options.editor.CodeFoldingOptionsProvider
import com.intellij.openapi.options.UiDslUnnamedConfigurable
import com.intellij.ui.dsl.builder.Panel
import com.intellij.ui.dsl.builder.bindIntValue
import com.intellij.ui.dsl.builder.bindSelected

/**
 * The MAML group of Editor > General > Code Folding. After the page applies, the platform refreshes the
 * folding of every open editor, so a changed option needs no work here.
 */
class MamlCodeFoldingOptionsProvider : UiDslUnnamedConfigurable.Simple(), CodeFoldingOptionsProvider {

    override fun Panel.createContent() {
        val folding = MamlCodeFoldingSettings.getInstance()
        val settings = MamlSettings.getInstance()
        group(MamlBundle.message("settings.displayName")) {
            row {
                checkBox(MamlBundle.message("folding.unicode.escapes"))
                    .bindSelected(folding::isCollapseUnicodeEscapes)
            }
            row {
                checkBox(MamlBundle.message("folding.unicode.escapes.group"))
                    .bindSelected(folding::isGroupUnicodeEscapes)
            }
            row(MamlBundle.message("settings.commentPreviewLength")) {
                spinner(MamlFoldingBuilder.PREVIEW_WORDS_RANGE).bindIntValue(settings::commentPreviewWords)
            }
            row(MamlBundle.message("settings.stringPreviewLength")) {
                spinner(MamlFoldingBuilder.PREVIEW_WORDS_RANGE).bindIntValue(settings::multilineStringPreviewWords)
            }
        }
    }
}
