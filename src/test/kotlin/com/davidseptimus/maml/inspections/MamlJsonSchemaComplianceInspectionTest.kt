package com.davidseptimus.maml.inspections

import com.davidseptimus.maml.testing.MamlJsonSchemaTestCase
import com.intellij.codeInspection.LocalInspectionEP
import com.intellij.json.JsonBundle
import com.intellij.lang.annotation.HighlightSeverity

class MamlJsonSchemaComplianceInspectionTest : MamlJsonSchemaTestCase() {

    override fun setUp() {
        super.setUp()
        myFixture.enableInspections(MamlJsonSchemaComplianceInspection())
    }

    private fun schemaProblems(): List<String> =
        myFixture.doHighlighting()
            .filter { it.inspectionToolId == SHORT_NAME }
            .map { "${it.text}: ${it.description}" }

    private fun launchPlatformFix(text: String) {
        myFixture.checkPreviewAndLaunchAction(myFixture.findSingleIntention(text))
    }

    /** The platform's add-missing fix has no preview: it reformats the file and starts a template. */
    private fun launchAddMissingFix(names: String) {
        myFixture.launchAction(myFixture.findSingleIntention(JsonBundle.message("add.missing.0", names)))
    }

    private fun removeFix(name: String) = JsonBundle.message("remove.prohibited.property") + " '$name'"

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

    fun testBlankFileWithASchemaHasNoProblems() {
        bindSchema(TEST_SCHEMA)
        configure(" \n\t\n")
        assertEmpty(myFixture.doHighlighting(HighlightSeverity.WARNING))
        assertEmpty(batchProblems(MamlJsonSchemaComplianceInspection()))
    }

    fun testViolationsReported() {
        bindSchema(TEST_SCHEMA)
        configure("{ name: \"x\", count: \"no\", color: \"blue\", extra: 2 }")
        assertSameElements(
            schemaProblems(),
            "\"no\": Incompatible types.\n Required: integer. Actual: string.",
            "\"blue\": Value should be one of: \"red\", \"green\"",
            "extra: Property 'extra' is not allowed",
        )
    }

    // Number and keyword keys are string names (PAR-2), so a string-only propertyNames accepts them.
    fun testNumberAndKeywordKeysAreStringNames() {
        bindSchema("""{ "type": "object", "propertyNames": { "type": "string", "maxLength": 4 } }""")
        configure("{ null: 1, true: 2, false: 3, 200: 4 }")
        // Only the length rule fires: no key is reported as a null, boolean or number.
        assertSameElements(schemaProblems(), "false: String is longer than 4")
    }

    fun testValidDocumentHasNoProblems() {
        bindSchema(TEST_SCHEMA)
        configure("{\n  name: \"x\"\n  count: 1\n  color: \"red\"\n}")
        assertEmpty(schemaProblems())
    }

    fun testRawStringValueValidatedByContent() {
        bindSchema(TEST_SCHEMA)
        configure("{ name: \"x\", count: 1, color: \"\"\"red\"\"\" }")
        assertEmpty(schemaProblems())
    }

    // A key typed without its colon yet is not a property (PAR-5), so the required one is still missing.
    fun testKeyWithoutColonDoesNotSatisfyRequired() {
        bindSchema(TEST_SCHEMA)
        configure("{\n  count: 1\n  name\n}")
        assertContainsElements(schemaProblems(), "{\n  count: 1\n  name\n}: Missing required property 'name'")
    }

    fun testAddMissingRequiredProperty() {
        bindSchema(TEST_SCHEMA)
        configure("{\n  <caret>count: 1\n}")
        assertEquals(listOf("{\n  count: 1\n}: Missing required property 'name'"), schemaProblems())
        launchAddMissingFix("property 'name'")
        myFixture.checkResult("{\n  count: 1\n  name: \"\"\n}")
    }

    fun testAddSeveralMissingPropertiesAtOnce() {
        bindSchema(TEST_SCHEMA)
        configure("{<caret>color: \"red\"}")
        launchAddMissingFix("properties 'count', 'name'")
        myFixture.checkResult("{color: \"red\", name: \"\", count: 0}")
    }

    fun testAddMissingPropertyToEmptyObject() {
        bindSchema(TEST_SCHEMA)
        configure("{<caret>}")
        launchAddMissingFix("properties 'count', 'name'")
        myFixture.checkResult("{name: \"\", count: 0}")
    }

    fun testAddMissingPropertyQuotesNameThatNeedsQuotes() {
        bindSchema(
            """
            {
              "type": "object",
              "required": ["my key", "${'$'}schema", "1.5", "true", "200"],
              "properties": {
                "my key": { "type": "string" }, "${'$'}schema": { "type": "string" }, "1.5": { "type": "number" },
                "true": { "type": "boolean" }, "200": { "type": "string" }
              }
            }
            """.trimIndent()
        )
        configure("{\n  <caret>a: 1\n}")
        launchAddMissingFix("properties '\$schema', '1.5', '200', 'my key', 'true', ...")
        // All-digit and keyword names are identifiers (PAR-2); 1.5 is not.
        myFixture.checkResult("{\n  a: 1\n  \"my key\": \"\"\n  \"\$schema\": \"\"\n  \"1.5\": 0\n  true: false\n  200: \"\"\n}")
    }

    fun testAddMissingPropertyNextToAnIncompletePair() {
        bindSchema("""{ "required": ["name"], "properties": { "name": { "type": "string" } } }""")
        configure("{\n  <caret>na\n}")
        launchAddMissingFix("property 'name'")
        myFixture.checkResult("{\n  na\n  name: \"\"\n}")
    }

    fun testStringDefaultIsEscaped() {
        bindSchema("""{ "required": ["path"], "properties": { "path": { "type": "string", "default": "C:\\temp \"x\"" } } }""")
        configure("{\n  <caret>a: 1\n}")
        launchAddMissingFix("property 'path'")
        myFixture.checkResult("{\n  a: 1\n  path: \"C:\\\\temp \\\"x\\\"\"\n}")
    }

    fun testRemoveDisallowedPropertyInTheMiddle() {
        bindSchema(TEST_SCHEMA)
        configure("{name: \"x\", ex<caret>tra: 2, count: 1}")
        assertEquals(listOf("extra: Property 'extra' is not allowed"), schemaProblems())
        launchPlatformFix(removeFix("extra"))
        myFixture.checkResult("{name: \"x\", count: 1}")
    }

    fun testRemoveDisallowedPropertyAtTheEnd() {
        bindSchema(TEST_SCHEMA)
        configure("{name: \"x\", count: 1, ex<caret>tra: 2}")
        launchPlatformFix(removeFix("extra"))
        myFixture.checkResult("{name: \"x\", count: 1}")
    }

    fun testRemoveDisallowedPropertyAtTheStart() {
        bindSchema(TEST_SCHEMA)
        configure("{ex<caret>tra: 2, name: \"x\", count: 1}")
        launchPlatformFix(removeFix("extra"))
        myFixture.checkResult("{name: \"x\", count: 1}")
    }

    fun testRemoveDisallowedPropertyOnItsOwnLine() {
        bindSchema(TEST_SCHEMA)
        configure("{\n  name: \"x\"\n  ex<caret>tra: 2\n  count: 1\n}")
        launchPlatformFix(removeFix("extra"))
        myFixture.checkResult("{\n  name: \"x\"\n  count: 1\n}")
    }

    fun testRemoveDisallowedPropertyOnItsOwnLineWithCommas() {
        bindSchema(TEST_SCHEMA)
        configure("{\n  name: \"x\",\n  ex<caret>tra: 2,\n  count: 1\n}")
        launchPlatformFix(removeFix("extra"))
        myFixture.checkResult("{\n  name: \"x\",\n  count: 1\n}")
    }

    fun testRemoveFirstDisallowedPropertyOnItsOwnLine() {
        bindSchema(TEST_SCHEMA)
        configure("{\n  ex<caret>tra: 2\n  name: \"x\"\n  count: 1\n}")
        launchPlatformFix(removeFix("extra"))
        myFixture.checkResult("{\n  name: \"x\"\n  count: 1\n}")
    }

    fun testRemoveOnlyProperty() {
        bindSchema("""{ "type": "object", "additionalProperties": false }""")
        configure("{ex<caret>tra: 2}")
        launchPlatformFix(removeFix("extra"))
        myFixture.checkResult("{}")
    }

    fun testRemoveOnlyPropertyKeepsLineComment() {
        bindSchema("""{ "type": "object", "additionalProperties": false }""")
        configure("{\n  ex<caret>tra: 2 # note\n}")
        launchPlatformFix(removeFix("extra"))
        myFixture.checkResult("{\n  # note\n}")
    }

    fun testRemoveLastPropertyKeepsCommentOfThePreviousOne() {
        bindSchema("""{ "type": "object", "additionalProperties": false, "properties": { "a": {} } }""")
        configure("{\n  a: 1, # keep me\n  ex<caret>tra: 2\n}")
        launchPlatformFix(removeFix("extra"))
        myFixture.checkResult("{\n  a: 1 # keep me\n}")
    }

    fun testRemoveLastPropertyRightBeforeTheBraceKeepsComment() {
        bindSchema("""{ "type": "object", "additionalProperties": false, "properties": { "a": {} } }""")
        configure("{\n  a: 1 # keep me\n  ex<caret>tra: 2}")
        launchPlatformFix(removeFix("extra"))
        assertTrue(myFixture.editor.document.text.contains("# keep me\n"))
        assertTrue(myFixture.editor.document.text.trimEnd().endsWith("}"))
    }

    fun testAddMissingPropertyKeepsTrailingCommentOnItsPair() {
        bindSchema("""{ "required": ["n"], "properties": { "n": { "type": "integer" } } }""")
        configure("{\n  <caret>a: 1 # note about a\n}")
        launchAddMissingFix("property 'n'")
        myFixture.checkResult("{\n  a: 1 # note about a\n  n: 0\n}")
    }

    fun testRemoveProhibitedNumberAndKeywordKeys() {
        bindSchema("""{ "type": "object", "additionalProperties": false, "properties": { "a": {} } }""")
        configure("{a: 1, 2<caret>00: 2, true: 3}")
        launchPlatformFix(removeFix("200"))
        myFixture.checkResult("{a: 1, true: 3}")
    }

    fun testFixTypoToANumberName() {
        bindSchema("""{ "type": "object", "additionalProperties": false, "properties": { "200": {}, "a": {} } }""")
        configure("{a: 1, 20<caret>1: 2}")
        launchPlatformFix(JsonBundle.message("fix.property.name.spelling", "200"))
        myFixture.checkResult("{a: 1, 200: 2}")
    }

    fun testFixTypoInPropertyName() {
        bindSchema(TEST_SCHEMA)
        configure("{name: \"x\", count: 1, colr<caret>: \"red\"}")
        assertEquals(listOf("colr: Property 'colr' is not allowed. A typo?"), schemaProblems())
        launchPlatformFix(JsonBundle.message("fix.property.name.spelling", "color"))
        myFixture.checkResult("{name: \"x\", count: 1, color: \"red\"}")
    }

    fun testReplaceWithAllowedValue() {
        bindSchema(TEST_SCHEMA)
        configure("{\n  name: \"x\"\n  count: 1\n  color: \"bl<caret>ue\"\n}")
        launchPlatformFix(JsonBundle.message("replace.with.allowed.value"))
        myFixture.checkResult("{\n  name: \"x\"\n  count: 1\n  color: \"red\"\n}")
    }

    fun testRemoveDuplicateArrayItems() {
        bindSchema("""{ "properties": { "tags": { "type": "array", "uniqueItems": true } } }""")
        configure("{\n  tags: [\"a\", \"b\", \"<caret>a\"]\n}")
        launchPlatformFix(JsonBundle.message("remove.duplicated.items"))
        myFixture.checkResult("{\n  tags: [\"b\", \"a\"]\n}")
    }

    fun testObjectDefaultThatIsNotMamlBecomesNull() {
        bindSchema(
            """
            {
              "required": ["opts"],
              "properties": { "opts": { "type": "object", "default": { "a": 1 } } }
            }
            """.trimIndent()
        )
        configure("{\n  <caret>b: 1\n}")
        launchAddMissingFix("property 'opts'")
        myFixture.checkResult("{\n  b: 1\n  opts: null\n}")
    }

    companion object {
        private const val SHORT_NAME = "MamlSchemaCompliance"
    }
}
