package com.davidseptimus.maml.editor

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.MamlFileType
import com.davidseptimus.maml.settings.MamlSettings
import com.intellij.application.options.editor.CodeFoldingOptionsProvider
import com.intellij.codeInsight.folding.CodeFoldingManager
import com.intellij.ide.ui.search.BooleanOptionDescription
import com.intellij.ide.ui.search.OptionDescription
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.options.ConfigurableWithOptionDescriptors
import com.intellij.openapi.options.UiDslUnnamedConfigurable
import com.intellij.ui.dsl.builder.Panel
import com.intellij.ui.dsl.builder.bindIntValue
import com.intellij.ui.dsl.builder.bindSelected
import java.util.function.Function
import kotlin.reflect.KMutableProperty0

/**
 * The MAML group of Editor > General > Code Folding. After the page applies, the platform refreshes the
 * folding of every open editor. That refresh keeps an existing fold whose range and placeholder still
 * match, even when its folding group changed, so a change to the grouping option first drops the
 * Unicode escape folds of open MAML editors. Other folds, the user's included, stay as they are.
 */
class MamlCodeFoldingOptionsProvider :
    UiDslUnnamedConfigurable.Simple(), CodeFoldingOptionsProvider, ConfigurableWithOptionDescriptors {

    override fun Panel.createContent() {
        val folding = MamlCodeFoldingSettings.getInstance()
        val settings = MamlSettings.getInstance()
        var grouped = folding.isGroupUnicodeEscapes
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
        onReset { grouped = folding.isGroupUnicodeEscapes }
        // Panel callbacks run after the bindings have stored the new values.
        onApply {
            if (folding.isGroupUnicodeEscapes != grouped) {
                grouped = folding.isGroupUnicodeEscapes
                dropUnicodeEscapeFolds()
            }
        }
    }

    /** The checkboxes, for Search Everywhere. */
    override fun getOptionDescriptors(
        configurableId: String,
        nameConverter: Function<in String?, String?>,
    ): List<OptionDescription> {
        val folding = MamlCodeFoldingSettings.getInstance()
        return listOf(
            option(configurableId, nameConverter, "folding.unicode.escapes", folding::isCollapseUnicodeEscapes),
            option(configurableId, nameConverter, "folding.unicode.escapes.group", folding::isGroupUnicodeEscapes),
        )
    }

    private fun option(
        configurableId: String,
        nameConverter: Function<in String?, String?>,
        key: String,
        property: KMutableProperty0<Boolean>,
    ): OptionDescription {
        val name = "${MamlBundle.message("settings.displayName")}: ${MamlBundle.message(key)}"
        return object : BooleanOptionDescription(nameConverter.apply(name), configurableId) {
            override fun isOptionEnabled(): Boolean = property.get()

            override fun setOptionState(enabled: Boolean) {
                property.set(enabled)
                dropUnicodeEscapeFolds()
                scheduleFoldingUpdate()
            }
        }
    }

    private fun mamlEditors() = EditorFactory.getInstance().allEditors.filter { editor ->
        val project = editor.project
        project != null && !project.isDefault &&
            FileDocumentManager.getInstance().getFile(editor.document)?.fileType == MamlFileType
    }

    private fun dropUnicodeEscapeFolds() {
        for (editor in mamlEditors()) {
            val folding = editor.foldingModel
            val escapes = folding.allFoldRegions.filter { MamlUnicodeFoldingBuilder.isEscapeSequence(editor.document.getText(it.textRange)) }
            if (escapes.isNotEmpty()) folding.runBatchFoldingOperation { escapes.forEach(folding::removeFoldRegion) }
        }
    }

    private fun scheduleFoldingUpdate() {
        for (editor in mamlEditors()) CodeFoldingManager.getInstance(editor.project!!).scheduleAsyncFoldingUpdate(editor)
    }
}
