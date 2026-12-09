package com.davidseptimus.maml.structure

import com.davidseptimus.maml.testing.MamlCodeInsightTestCase
import com.intellij.testFramework.PlatformTestUtil

class MamlStructureViewTest : MamlCodeInsightTestCase() {

    fun testNestedObjectsAndArrays() {
        configure(
            """
            {
              name: "maml"
              "quoted key": 1
              server: { host: "localhost", ports: [80, 443] }
              items: [{ id: 1 }, "plain"]
            }
            """.trimIndent()
        )
        myFixture.testStructureView { view ->
            PlatformTestUtil.expandAll(view.tree)
            PlatformTestUtil.assertTreeEqual(
                view.tree,
                """
                -test.maml
                 name
                 quoted key
                 -server
                  host
                  ports
                 -items
                  -object
                   id
                """.trimIndent()
            )
        }
    }
}
