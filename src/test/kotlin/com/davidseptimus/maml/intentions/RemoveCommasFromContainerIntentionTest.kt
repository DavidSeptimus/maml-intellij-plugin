package com.davidseptimus.maml.intentions

import com.davidseptimus.maml.testing.KnownBroken
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase

class RemoveCommasFromContainerIntentionTest : MamlCodeInsightTestCase() {

    @KnownBroken("INT-1", note = "the comma check never sees the commas, so the intention is never offered")
    fun testNotOfferedOnArrayWithCommas() {
        configure("[1, <caret>2, 3]")
        assertNotOffered(TEXT)
    }

    @KnownBroken("INT-1", note = "the comma check never sees the commas, so the intention is never offered")
    fun testNotOfferedOnObjectWithCommas() {
        configure("{a: 1, <caret>b: 2}")
        assertNotOffered(TEXT)
    }

    fun testNotOfferedWithoutCommas() {
        configure("[\n  1\n  <caret>2\n]")
        assertNotOffered(TEXT)
    }

    companion object {
        private const val TEXT = "intention.remove.commas.text"
    }
}
