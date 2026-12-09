package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.testing.KnownBroken
import com.davidseptimus.maml.testing.MamlCodeInsightTestCase

class MamlInvalidKeyInspectionTest : MamlCodeInsightTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(MamlInvalidKeyInspection())
    }

    @KnownBroken("PAR-2", note = "placeholder: the inspection cannot fire until NUMBER keys parse")
    fun testLexableKeysAreNeverReported() {
        // The lexer only produces identifiers made of valid characters, so the inspection cannot fire on
        // parsed input today. The plan repurposes it for NUMBER keys once PAR-2 lands.
        configure("{ plain: 1, with-dash: 2, under_score: 3, 0lead: 4, \"any key\": 5 }")
        assertEmpty(myFixture.doHighlighting().filter { it.inspectionToolId == "MamlInvalidKey" })
    }
}
