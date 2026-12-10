package com.davidseptimus.maml.editor

import com.davidseptimus.maml.MamlBundle
import com.davidseptimus.maml.lang.MamlFileType
import com.davidseptimus.maml.settings.MamlSettings
import com.intellij.application.options.editor.CodeFoldingOptionsProvider
import com.intellij.codeInsight.folding.CodeFoldingManager
import com.intellij.ide.ui.search.BooleanOptionDescription
import com.intellij.ide.ui.search.OptionDescription
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.application.ReadAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.options.ConfigurableWithOptionDescriptors
import com.intellij.openapi.options.UiDslUnnamedConfigurable
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.TextRange
import com.intellij.ui.dsl.builder.Panel
import com.intellij.ui.dsl.builder.bindIntValue
import com.intellij.ui.dsl.builder.bindSelected
import com.intellij.util.concurrency.AppExecutorUtil
import java.util.function.Function
import kotlin.reflect.KMutableProperty0

/**
 * The MAML group of Editor > General > Code Folding. After the page applies, the platform refreshes the
 * folding of every open editor, which picks up the preview lengths and the collapse option.
 *
 * That refresh keeps a fold whose range and placeholder still match, even when its folding group changed,
 * so a change to the grouping option rebuilds the Unicode escape folds of open MAML editors itself: it
 * removes them, runs the folding pass in the background to add them back, and restores whether each was
 * folded (a group is folded if any of its folds was). Other folds, the user's included, stay as they are.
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
                rebuildUnicodeEscapeFolds()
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
            option(nameConverter, configurableId, "folding.unicode.escapes", folding::isCollapseUnicodeEscapes) {
                for (editor in mamlEditors()) CodeFoldingManager.getInstance(editor.project!!).scheduleAsyncFoldingUpdate(editor)
            },
            option(nameConverter, configurableId, "folding.unicode.escapes.group", folding::isGroupUnicodeEscapes) {
                rebuildUnicodeEscapeFolds()
            },
        )
    }

    private fun option(
        nameConverter: Function<in String?, String?>,
        configurableId: String,
        key: String,
        property: KMutableProperty0<Boolean>,
        onChange: () -> Unit,
    ): OptionDescription {
        val name = "${MamlBundle.message("settings.displayName")}: ${MamlBundle.message(key)}"
        return object : BooleanOptionDescription(nameConverter.apply(name), configurableId) {
            override fun isOptionEnabled(): Boolean = property.get()

            override fun setOptionState(enabled: Boolean) {
                if (property.get() == enabled) return
                property.set(enabled)
                onChange()
            }
        }
    }

    private fun mamlEditors(): List<Editor> = EditorFactory.getInstance().allEditors.filter { editor ->
        val project = editor.project
        project != null && !project.isDefault &&
            FileDocumentManager.getInstance().getFile(editor.document)?.fileType == MamlFileType
    }

    private fun rebuildUnicodeEscapeFolds() {
        for (editor in mamlEditors()) {
            val folding = editor.foldingModel
            val escapes = folding.allFoldRegions.filter {
                MamlUnicodeFoldingBuilder.isEscapeFold(it, editor.document.immutableCharSequence.subSequence(it.startOffset, it.endOffset))
            }
            if (escapes.isEmpty()) continue
            val expanded = escapes.associate { it.textRange to it.isExpanded }
            folding.runBatchFoldingOperation { escapes.forEach(folding::removeFoldRegion) }
            rebuildFolds(editor, editor.project!!, expanded)
        }
    }

    /** Runs the folding pass in the background, then gives the folds at the ranges in [expanded] their old state. */
    private fun rebuildFolds(editor: Editor, project: Project, expanded: Map<TextRange, Boolean>) {
        ReadAction.nonBlocking<Runnable?> { CodeFoldingManager.getInstance(project).updateFoldRegionsAsync(editor, false) }
            .withDocumentsCommitted(project)
            .expireWhen { editor.isDisposed || project.isDisposed }
            .finishOnUiThread(ModalityState.any()) { update ->
                update?.run()
                val folding = editor.foldingModel
                folding.runBatchFoldingOperation {
                    // Folds in one group share a state; collapsed wins, so a fold the user had collapsed stays so.
                    for ((range, isExpanded) in expanded.entries.sortedByDescending { it.value }) {
                        folding.getFoldRegion(range.startOffset, range.endOffset)?.isExpanded = isExpanded
                    }
                }
            }
            .submit(AppExecutorUtil.getAppExecutorService())
    }
}
