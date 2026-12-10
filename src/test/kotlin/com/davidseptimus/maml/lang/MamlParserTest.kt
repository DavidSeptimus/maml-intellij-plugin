package com.davidseptimus.maml.lang

import com.davidseptimus.maml.lang.psi.*
import com.davidseptimus.maml.testing.MamlParsingTestCase
import com.intellij.psi.PsiErrorElement
import com.intellij.psi.util.PsiTreeUtil

class MamlParserTest : MamlParsingTestCase() {

    // Helper methods

    private fun parse(text: String): MamlFile = parseText(text)

    private fun assertNoErrors(file: MamlFile) {
        val errors = PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java)
        if (errors.isNotEmpty()) {
            val errorMessages = errors.joinToString("\n") {
                "Error at ${it.textRange}: ${it.errorDescription}"
            }
            throw AssertionError("Expected no parse errors, but found:\n$errorMessages")
        }
    }

    private fun memberKeys(file: MamlFile): List<String> =
        PsiTreeUtil.findChildrenOfType(file, MamlKeyValue::class.java).map { it.key!!.text }

    /** Keys the parser kept without a colon (PAR-5: a key value with an error where the colon belongs). */
    private fun keysWithoutColon(file: MamlFile): List<String> =
        PsiTreeUtil.findChildrenOfType(file, MamlKeyValue::class.java)
            .filter { it.node.findChildByType(MamlTypes.COLON) == null }
            .map { it.key!!.text }

    private fun assertHasErrors(file: MamlFile) {
        val errors = PsiTreeUtil.findChildrenOfType(file, PsiErrorElement::class.java)
        if (errors.isEmpty()) {
            throw AssertionError("Expected parse errors, but found none")
        }
    }

    // Object Parsing Tests

    fun testEmptyObject() {
        val file = parse("{}")
        assertNoErrors(file)

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an object", obj)
        assertEmpty(obj!!.keyValueList)
    }

    fun testObjectWithSingleProperty() {
        val file = parse("{ key: \"value\" }")
        assertNoErrors(file)

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an object", obj)

        val keyValues = PsiTreeUtil.findChildrenOfType(obj, MamlKeyValue::class.java)
        assertEquals("Expected 1 key-value pair", 1, keyValues.size)
    }

    fun testObjectWithMultipleProperties() {
        val file = parse("{ a: 1, b: 2, c: 3 }")
        assertNoErrors(file)

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        val keyValues = PsiTreeUtil.findChildrenOfType(obj, MamlKeyValue::class.java)
        assertEquals("Expected 3 key-value pairs", 3, keyValues.size)
    }

    fun testNestedObjects() {
        val file = parse("{ outer: { inner: \"value\" } }")
        assertNoErrors(file)

        val objects = PsiTreeUtil.findChildrenOfType(file, MamlObject::class.java)
        assertEquals("Expected 2 objects (outer and inner)", 2, objects.size)
    }

    fun testObjectWithTrailingComma() {
        val file = parse("{ key: \"value\", }")
        assertNoErrors(file)

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an object", obj)
    }

    fun testObjectWithNewlineSeparators() {
        val file = parse("{\n  a: 1\n  b: 2\n}")
        assertNoErrors(file)

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        val keyValues = PsiTreeUtil.findChildrenOfType(obj, MamlKeyValue::class.java)
        assertEquals("Expected 2 key-value pairs", 2, keyValues.size)
    }

    fun testObjectWithMixedSeparators() {
        val file = parse("{ a: 1, b: 2\n  c: 3 }")
        assertNoErrors(file)

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        val keyValues = PsiTreeUtil.findChildrenOfType(obj, MamlKeyValue::class.java)
        assertEquals("Expected 3 key-value pairs", 3, keyValues.size)
    }

    fun testObjectWithQuotedKeys() {
        val file = parse("{ \"quoted-key\": \"value\" }")
        assertNoErrors(file)

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an object", obj)
    }

    fun testObjectWithIdentifierKeys() {
        val file = parse("{ unquoted-key: \"value\" }")
        assertNoErrors(file)

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an object", obj)
    }

    // Array Parsing Tests

    fun testEmptyArray() {
        val file = parse("[]")
        assertNoErrors(file)

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        assertNotNull("Expected an array", array)
        assertEmpty(array!!.valueList)
    }

    fun testArrayWithSingleElement() {
        val file = parse("[1]")
        assertNoErrors(file)

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        assertNotNull("Expected an array", array)

        val values = PsiTreeUtil.findChildrenOfType(array, MamlValue::class.java)
        assertEquals("Expected 1 value", 1, values.size)
    }

    fun testArrayWithMultipleElements() {
        val file = parse("[1, 2, 3]")
        assertNoErrors(file)

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        val values = PsiTreeUtil.findChildrenOfType(array, MamlValue::class.java)
        assertEquals("Expected 3 values", 3, values.size)
    }

    fun testNestedArrays() {
        val file = parse("[[1, 2], [3, 4]]")
        assertNoErrors(file)

        val arrays = PsiTreeUtil.findChildrenOfType(file, MamlArray::class.java)
        assertEquals("Expected 3 arrays (outer and 2 inner)", 3, arrays.size)
    }

    fun testArrayWithTrailingComma() {
        val file = parse("[1, 2, 3,]")
        assertNoErrors(file)

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        assertNotNull("Expected an array", array)
    }

    fun testArrayWithNewlineSeparators() {
        val file = parse("[\n  1\n  2\n  3\n]")
        assertNoErrors(file)

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        val values = PsiTreeUtil.findChildrenOfType(array, MamlValue::class.java)
        assertEquals("Expected 3 values", 3, values.size)
    }

    fun testArrayWithMixedTypes() {
        val file = parse("[1, \"string\", true, false, null]")
        assertNoErrors(file)

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        val values = PsiTreeUtil.findChildrenOfType(array, MamlValue::class.java)
        assertEquals("Expected 5 values", 5, values.size)
    }

    // Value Type Tests

    fun testStringValue() {
        val file = parse("\"hello\"")
        assertNoErrors(file)

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertNotNull("Expected a value", value)
    }

    fun testMultilineStringValue() {
        val file = parse("\"\"\"multiline\nstring\"\"\"")
        assertNoErrors(file)

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertNotNull("Expected a value", value)
    }

    fun testNumberValue() {
        val file = parse("123")
        assertNoErrors(file)

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertNotNull("Expected a value", value)
    }

    fun testDecimalNumberValue() {
        val file = parse("123.456")
        assertNoErrors(file)

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertNotNull("Expected a value", value)
    }

    fun testScientificNotationValue() {
        val file = parse("1.5e-3")
        assertNoErrors(file)

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertNotNull("Expected a value", value)
    }

    fun testTrueValue() {
        val file = parse("true")
        assertNoErrors(file)

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertNotNull("Expected a value", value)
    }

    fun testFalseValue() {
        val file = parse("false")
        assertNoErrors(file)

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertNotNull("Expected a value", value)
    }

    fun testNullValue() {
        val file = parse("null")
        assertNoErrors(file)

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertNotNull("Expected a value", value)
    }

    fun testStandaloneComment() {
        val file = parse("# this is a comment")
        // Standalone comments at the file level are valid and should not cause errors
        assertNoErrors(file)
    }

    // Complex Structure Tests

    fun testObjectInArray() {
        val file = parse("[{ key: \"value\" }]")
        assertNoErrors(file)

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an array", array)
        assertNotNull("Expected an object", obj)
    }

    fun testArrayInObject() {
        val file = parse("{ key: [1, 2, 3] }")
        assertNoErrors(file)

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        assertNotNull("Expected an object", obj)
        assertNotNull("Expected an array", array)
    }

    // The known limit in the README: past about 120 nested objects, or about 75 levels of objects holding arrays, the
    // parser's recursion guard stops it and the rest is reported as unexpected.
    fun testNestingLimit() {
        fun firstFailing(open: String, close: String) = (1..300).firstOrNull { n ->
            errorsIn(parse(open.repeat(n) + "1" + close.repeat(n))).isNotEmpty()
        }
        val objects = firstFailing("{ a: ", " }")
        assertTrue("objects stop at $objects levels", objects != null && objects in 110..140)
        val mixed = firstFailing("{ a: [", "] }")
        assertTrue("objects holding arrays stop at $mixed levels", mixed != null && mixed in 65..90)
    }

    fun testDeeplyNestedStructure() {
        val file = parse("{ a: { b: { c: [1, 2, { d: \"value\" }] } } }")
        assertNoErrors(file)

        val objects = PsiTreeUtil.findChildrenOfType(file, MamlObject::class.java)
        val arrays = PsiTreeUtil.findChildrenOfType(file, MamlArray::class.java)
        assertEquals("Expected 4 objects", 4, objects.size)
        assertEquals("Expected 1 array", 1, arrays.size)
    }

    fun testComplexDocument() {
        val file = parse("""
            {
              name: "MAML"
              version: 1.0
              features: [
                "unquoted keys"
                "multiline strings"
                "comments"
              ]
              metadata: {
                author: "Dave"
                year: 2024
              }
            }
        """.trimIndent())
        assertNoErrors(file)

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an object", obj)
    }

    // Comment Tests

    fun testCommentInObject() {
        val file = parse("{ # comment\n  key: \"value\" }")
        assertNoErrors(file)

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an object", obj)
    }

    fun testCommentInArray() {
        val file = parse("[ # comment\n  1, 2, 3 ]")
        assertNoErrors(file)

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        assertNotNull("Expected an array", array)
    }

    fun testMultipleComments() {
        val file = parse("# comment 1\n# comment 2\n{ key: \"value\" }")
        assertNoErrors(file)

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an object", obj)
    }

    // Edge Cases

    fun testEmptyFile() {
        val file = parse("")
        assertNoErrors(file)
    }

    fun testWhitespaceOnly() {
        val file = parse("   \n\t\n   ")
        assertNoErrors(file)
    }

    fun testOnlyComment() {
        val file = parse("# just a comment")
        assertNoErrors(file)
    }

    // Error Recovery Tests

    fun testUnclosedObject() {
        val file = parse("{ key: \"value\"")
        assertHasErrors(file)

        // Should still parse the object and key-value
        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an object despite error", obj)
    }

    fun testUnclosedArray() {
        val file = parse("[1, 2, 3")
        assertHasErrors(file)

        // Should still parse the array and values
        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        assertNotNull("Expected an array despite error", array)
    }

    fun testMissingColon() {
        val file = parse("{ key \"value\" }")
        assertHasErrors(file)
        assertEquals(listOf("key"), keysWithoutColon(file))
    }

    fun testMissingValue() {
        val file = parse("{ key: }")
        assertHasErrors(file)
    }

    fun testNumberAndKeywordKeysOnTheirOwnLines() {
        val file = parse("{\n  a: 1\n  200: 2\n  true: 3\n  # c\n  null: 4\n}")
        assertNoErrors(file)
        assertEquals(listOf("a", "200", "true", "null"), memberKeys(file))
    }

    // A missing comma does not lose a number or keyword key, as it does not lose an identifier key.
    fun testNumberAndKeywordKeysAfterMissingComma() {
        assertEquals(listOf("a", "200"), memberKeys(parse("{ a: 1 200: 2 }")))
        assertEquals(listOf("a", "true"), memberKeys(parse("{ a: \"x\" true: 1 }")))
        assertEquals(listOf("a", "null"), memberKeys(parse("{ a: [1] null: 1 }")))
    }

    // 2024-01-01 is an invalid value, so the 12 after it is the rest of that value, not a key (PAR-1).
    fun testNumberAfterInvalidBareWordValueIsNotAKey() {
        val file = parse("{ start: 2024-01-01 12:30:00, next: 1 }")
        assertEquals(listOf("start", "next"), memberKeys(file))
    }

    fun testBrokenValueTailIsNotAKey() {
        val file = parse("{ host: 10.0.0.1:8080, next: 1 }")
        assertEquals(listOf("host", "next"), memberKeys(file))
    }

    fun testNumericKeyKeepsFollowingMembers() {
        val file = parse("{ key: value, 123: \"error\", good: \"value\" }")
        assertEquals(listOf("key", "123", "good"), memberKeys(file))
    }

    fun testRecoveryAfterMissingValueKeepsNextMember() {
        val file = parse("{ a:, b: 2 }")
        assertHasErrors(file)
        assertEquals(listOf("a", "b"), memberKeys(file))
    }

    fun testLargeDocumentParsesWithoutErrors() {
        val text = buildString {
            append("{\n  data: [\n")
            for (i in 1..1000) append("    { id: $i, name: \"item$i\" }\n")
            append("  ]\n")
            for (i in 1..100) append("  key$i: \"value$i\"\n")
            append("}\n")
        }
        val file = parse(text)
        assertNoErrors(file)
        assertEquals(1000 * 2 + 101, memberKeys(file).size)
    }

    // After a missing colon the key takes a value on the same line, so the bracketed value is not skipped
    // token by token, and its ']' does not end the object inside the array.
    fun testMissingColonTakesTheValueOnItsLine() {
        val file = parse("[ { tags [1, 2] } ]")
        assertEquals(listOf("tags"), keysWithoutColon(file))
        val keyValue = PsiTreeUtil.findChildOfType(file, MamlKeyValue::class.java)!!
        assertEquals("[1, 2]", keyValue.value?.text)
        assertEquals(1, PsiTreeUtil.findChildOfType(file, MamlArray::class.java)!!.valueList.size)
        assertEquals(listOf("':' expected, got '['"), errorsIn(file).map { it.errorDescription })
    }

    fun testMissingColonDoesNotTakeAKeyOrTheNextLine() {
        assertEquals(listOf("a", "b"), memberKeys(parse("{ a b: 1 }")))
        assertEquals(listOf("a", "b"), memberKeys(parse("{\n  a\n  b: 1\n}")))
    }

    // A '{' or '[' where a member should start is parsed whole inside an error, so recovery never stops at
    // a key or closer inside it.
    fun testStrayContainerInObjectIsParsedWhole() {
        val file = parse("[ { a: 1 \$ [1, 2] b: 2 } ]")
        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)!!
        assertEquals(listOf("a", "b"), MamlPsiUtil.properties(obj).map { it.key!!.text })
        assertEquals(1, PsiTreeUtil.findChildOfType(file, MamlArray::class.java)!!.valueList.size)
        val stray = parse("{ a: 1 {b: 2} c: 3 }")
        val outer = PsiTreeUtil.findChildOfType(stray, MamlObject::class.java)!!
        assertEquals(listOf("a", "c"), MamlPsiUtil.properties(outer).map { it.key!!.text })
    }

    // A ']' in an object inside an array is read as closing the array: the object is left unclosed and the
    // members after the ']' fall out of it. That is one valid reading of input that is already broken, and the
    // intended behaviour (owner, 2026-12-10). Telling an extra ']' from the array's closer would need a lookahead
    // over the rest of the file; three review rounds on one (#39) kept finding cases it got wrong or made slow.
    fun testStrayBracketInObjectInArrayClosesTheArray() {
        val file = parse("[\n  {\n    tags: [1, 2]]\n    name: \"x\"\n  }\n]")
        assertEquals(listOf("tags"), memberKeys(file))
    }

    // A ']' that does close the enclosing array still does, leaving the inner object unclosed.
    fun testBracketClosesEnclosingArray() {
        val closing = parse("{ list: [ { a: 1 ], b: 2 }")
        val outer = PsiTreeUtil.findChildOfType(closing, MamlObject::class.java)!!
        assertEquals(listOf("list", "b"), MamlPsiUtil.properties(outer).map { it.key!!.text })
    }

    fun testWordsOfAnUnquotedUrlAreNotKeys() {
        assertEquals(listOf("url", "next"), memberKeys(parse("{ url: http://example.com/path, next: 1 }")))
        assertEquals(listOf("url", "next"), memberKeys(parse("{ url: http://localhost:8080/path, next: 1 }")))
        assertEquals(listOf("a", "b"), memberKeys(parse("{ a: 1; b: 2 }")))
    }

    // A value still being typed after a colon does not take the key on the next line.
    fun testKeyOnTheLineAfterAnEmptyValueIsAKey() {
        val file = parse("{\n  a:\n  b: 1\n}")
        assertEquals(listOf("<value> expected, got 'b'"), errorsIn(file).map { it.errorDescription })
        assertEquals(listOf("a", "b"), memberKeys(file))
        assertNull(PsiTreeUtil.findChildOfType(file, MamlKeyValue::class.java)!!.value)
        assertEquals(listOf("a", "b"), memberKeys(parse("{\n  a:\n    \"x\"\n  b: 1\n}")))
    }

    fun testRecoveryAfterIncompleteKeyKeepsNextMember() {
        val file = parse("{ a, b: 2 }")
        assertEquals(listOf("a", "b"), memberKeys(file))
        assertEquals(listOf("a"), keysWithoutColon(file))
    }

    fun testRecoveryAfterDoubleCommaInObject() {
        val file = parse("{ a: 1,, b: 2 }")
        assertHasErrors(file)
        assertEquals(listOf("a", "b"), memberKeys(file))
    }

    fun testInvalidValueInArray() {
        val file = parse("[1, :, 3]")
        assertHasErrors(file)
        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)!!
        assertEquals(listOf("1", "3"), array.valueList.map { it.text })
    }

    // Invalid Value Tests (new parser feature)

    fun testPartialKeywordValue() {
        val file = parse("{ key: fa }")
        // Should parse but create an invalid value element
        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an object", obj)

        val invalidValue = PsiTreeUtil.findChildOfType(file, MamlIdentifierLiteral::class.java)
        assertNotNull("Expected an identifier for partial keyword 'fa'", invalidValue)
    }

    fun testUnterminatedStringValue() {
        val file = parse("{ key: \"unterminated }")
        // Should parse with unterminated string as invalid value
        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an object", obj)

        val invalidValue = PsiTreeUtil.findChildOfType(file, MamlInvalidValue::class.java)
        assertNotNull("Expected an invalid value for unterminated string", invalidValue)
    }

    fun testInvalidIdentifierInValue() {
        val file = parse("[someIdentifier]")
        // Should parse with identifier as invalid value
        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        assertNotNull("Expected an array", array)

        val invalidValue = PsiTreeUtil.findChildOfType(file, MamlIdentifierLiteral::class.java)
        assertNotNull("Expected an identifier in value position", invalidValue)
    }

    // A key without a colon is a key value with an error where the colon belongs (PAR-5).

    fun testIncompleteKeyValue() {
        val file = parse("{ myKey }")
        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an object", obj)

        assertEquals(listOf("myKey"), keysWithoutColon(file))
    }

    fun testIncompleteKeyValueWithOthers() {
        val file = parse("{ good: \"value\", incomplete, another: 123 }")
        // Should parse complete ones and mark incomplete one
        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Expected an object", obj)

        assertEquals(listOf("good", "incomplete", "another"), memberKeys(file))
        assertEquals(listOf("incomplete"), keysWithoutColon(file))
    }
}
