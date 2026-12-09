package com.davidseptimus.maml

import com.intellij.testFramework.fixtures.BasePlatformTestCase

class MamlBundleTest : BasePlatformTestCase() {

    fun testArrayItemCountPlural() {
        assertEquals("1 item", MamlBundle.message("inlayHints.arrayItemCount.text", 1))
        assertEquals("2 items", MamlBundle.message("inlayHints.arrayItemCount.text", 2))
    }

    fun testLazyMessage() {
        assertEquals("known key", MamlBundle.messagePointer("completion.type.known.key").get())
    }
}
