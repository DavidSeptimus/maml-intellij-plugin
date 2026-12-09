package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.testing.KnownBroken
import com.davidseptimus.maml.testing.MamlJsonSchemaTestCase
import com.intellij.codeInspection.LocalInspectionEP

class MamlJsonSchemaComplianceInspectionTest : MamlJsonSchemaTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(MamlJsonSchemaComplianceInspection())
    }

    private fun schemaProblems(): List<String> =
        myFixture.doHighlighting()
            .filter { it.inspectionToolId == SHORT_NAME }
            .map { "${it.text}: ${it.description}" }

    fun testInspectionRegistered() {
        val ep = LocalInspectionEP.LOCAL_INSPECTION.extensionList.singleOrNull { it.shortName == SHORT_NAME }
        assertNotNull("$SHORT_NAME should be registered", ep)
        assertEquals(MamlJsonSchemaComplianceInspection::class.java.name, ep!!.implementationClass)
        // Display name and default state come from the plugin.xml registration
        assertEquals("JSON schema compliance", ep.getDisplayName())
        assertTrue(ep.enabledByDefault)
    }

    fun testNoSchemaNoProblems() {
        configure("{ name: \"x\", extra: 2 }")
        assertEmpty(schemaProblems())
    }

    fun testViolationsReported() {
        bindSchema(SCHEMA)
        configure("{ name: \"x\", count: \"no\", color: \"blue\", extra: 2 }")
        assertSameElements(
            schemaProblems(),
            "\"no\": Incompatible types.\n Required: integer. Actual: string.",
            "\"blue\": Value should be one of: \"red\", \"green\"",
            "extra: Property 'extra' is not allowed",
        )
    }

    fun testValidDocumentHasNoProblems() {
        bindSchema(SCHEMA)
        configure("{\n  name: \"x\"\n  count: 1\n  color: \"red\"\n}")
        assertEmpty(schemaProblems())
    }

    @KnownBroken("JSN-4", note = "a raw-string value is validated with its quotes attached")
    fun testRawStringValueValidatedWithQuotes() {
        bindSchema(SCHEMA)
        configure("{ name: \"x\", count: 1, color: \"\"\"red\"\"\" }")
        assertEquals(listOf("\"\"\"red\"\"\": Value should be one of: \"red\", \"green\""), schemaProblems())
    }

    fun testAddMissingRequiredProperty() {
        bindSchema(SCHEMA)
        configure("{\n  <caret>count: 1\n}")
        assertEquals(listOf("{\n  count: 1\n}: Missing required property 'name'"), schemaProblems())
        launch("inspection.missing.required.property.quickfix.name", "name")
        myFixture.checkResult("{\n  count: 1\n  name: \"\"\n}")
    }

    @KnownBroken("JSN-3", note = "with two missing properties only one add fix is offered")
    fun testOnlyOneAddFixForSeveralMissingProperties() {
        bindSchema(SCHEMA)
        configure("{<caret> color: \"red\" }")
        assertOffered("inspection.missing.required.property.quickfix.name", "count")
        assertNotOffered("inspection.missing.required.property.quickfix.name", "name")
    }

    @KnownBroken("JSN-3", note = "the remove fix matches a message the platform does not produce, so it never appears")
    fun testRemoveDisallowedPropertyFixNeverOffered() {
        bindSchema(SCHEMA)
        configure("{ name: \"x\", count: 1, ex<caret>tra: 2 }")
        assertEquals(listOf("extra: Property 'extra' is not allowed"), schemaProblems())
        assertNotOffered("inspection.disallowed.property.quickfix.name", "extra")
    }

    companion object {
        private const val SHORT_NAME = "MamlSchemaCompliance"

        const val SCHEMA = """
            {
              "type": "object",
              "required": ["name", "count"],
              "properties": {
                "name": { "type": "string" },
                "count": { "type": "integer" },
                "color": { "enum": ["red", "green"] },
                "my key": { "type": "string" }
              },
              "additionalProperties": false
            }
        """
    }
}
