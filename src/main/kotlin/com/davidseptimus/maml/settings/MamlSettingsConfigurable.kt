package com.davidseptimus.maml.settings

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.editor.MamlFoldingBuilder
import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.ui.DialogPanel
import com.intellij.ui.dsl.builder.bindIntValue
import com.intellij.ui.dsl.builder.panel

class MamlSettingsConfigurable : BoundConfigurable(MamlBundle.message("settings.displayName")) {

    override fun createPanel(): DialogPanel {
        val settings = MamlSettings.getInstance()
        return panel {
            group(MamlBundle.message("settings.codeFolding")) {
                row(MamlBundle.message("settings.commentPreviewLength")) {
                    spinner(MamlFoldingBuilder.PREVIEW_WORDS_RANGE).bindIntValue(settings::commentPreviewWords)
                }
                row(MamlBundle.message("settings.stringPreviewLength")) {
                    spinner(MamlFoldingBuilder.PREVIEW_WORDS_RANGE).bindIntValue(settings::multilineStringPreviewWords)
                }
            }
        }
    }
}
