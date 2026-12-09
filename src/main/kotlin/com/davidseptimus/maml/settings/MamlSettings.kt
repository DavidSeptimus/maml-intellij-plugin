package com.davidseptimus.maml.settings

import com.intellij.openapi.components.BaseState
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.SettingsCategory
import com.intellij.openapi.components.SimplePersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service

@State(
    name = "com.davidseptimus.maml.settings.MamlSettings",
    storages = [Storage("MamlSettings.xml")],
    category = SettingsCategory.CODE,
)
@Service(Service.Level.APP)
class MamlSettings : SimplePersistentStateComponent<MamlSettings.State>(State()) {

    class State : BaseState() {
        var commentPreviewWords by property(10)
        var multilineStringPreviewWords by property(10)
        var enableKeywordCompletion by property(true)
        var enableKnownKeysCompletion by property(true)
    }

    var commentPreviewWords: Int
        get() = state.commentPreviewWords
        set(value) {
            state.commentPreviewWords = value
        }

    var multilineStringPreviewWords: Int
        get() = state.multilineStringPreviewWords
        set(value) {
            state.multilineStringPreviewWords = value
        }

    var enableKeywordCompletion: Boolean
        get() = state.enableKeywordCompletion
        set(value) {
            state.enableKeywordCompletion = value
        }

    var enableKnownKeysCompletion: Boolean
        get() = state.enableKnownKeysCompletion
        set(value) {
            state.enableKnownKeysCompletion = value
        }

    companion object {
        fun getInstance(): MamlSettings = service()
    }
}
