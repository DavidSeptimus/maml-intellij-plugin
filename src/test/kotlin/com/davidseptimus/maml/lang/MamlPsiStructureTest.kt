package com.davidseptimus.maml.lang

import com.davidseptimus.maml.lang.psi.*
import com.davidseptimus.maml.testing.MamlParsingTestCase
import com.intellij.psi.NavigatablePsiElement
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil

class MamlPsiStructureTest : MamlParsingTestCase() {

    private fun parse(text: String): MamlFile = parseText(text)

    // MamlFile Tests

    fun testMamlFileContainsTopLevelValue() {
        val file = parse("{ key: \"value\" }")

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertNotNull("MamlFile should contain a top-level value", value)
    }

    fun testEmptyFileHasNoValue() {
        val file = parse("")

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertNull("Empty file should have no value", value)
    }

    fun testFileToString() {
        val file = parse("{}")

        assertEquals("File toString should return 'Maml file'", "Maml file", file.toString())
    }

    // Object Element Tests

    fun testObjectElementType() {
        val file = parse("{}")

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Should find object element", obj)
        assertTrue("Object should be PsiElement", obj is PsiElement)
    }

    fun testEmptyObjectHasNoKeyValues() {
        val file = parse("{}")

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertEquals("Empty object should have no key values", emptyList<MamlKeyValue>(), obj?.keyValueList)
    }

    fun testObjectHoldsItsKeyValues() {
        val file = parse("{ key: \"value\" }")

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertEquals(listOf("key"), obj?.keyValueList?.map { it.key!!.name })
    }

    fun testObjectContainsKeyValueChildren() {
        val file = parse("{ a: 1, b: 2 }")

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        val keyValues = PsiTreeUtil.findChildrenOfType(obj, MamlKeyValue::class.java)

        assertEquals("Object should contain 2 key-value pairs", 2, keyValues.size)
    }

    fun testNestedObjectStructure() {
        val file = parse("{ outer: { inner: \"value\" } }")

        val outerObj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Should find outer object", outerObj)

        val innerObj = PsiTreeUtil.findChildOfType(outerObj, MamlObject::class.java)
        assertNotNull("Should find inner object as child of outer", innerObj)
    }

    // Array Element Tests

    fun testArrayElementType() {
        val file = parse("[]")

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        assertNotNull("Should find array element", array)
        assertTrue("Array should be PsiElement", array is PsiElement)
    }

    fun testEmptyArrayHasNoItems() {
        val file = parse("[]")

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        assertEquals("Empty array should have no items", emptyList<MamlValue>(), array?.valueList)
    }

    fun testArrayHoldsItsItems() {
        val file = parse("[1, 2, 3]")

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        assertEquals(listOf("1", "2", "3"), array?.valueList?.map { it.text })
    }

    fun testArrayContainsValueChildren() {
        val file = parse("[1, 2, 3]")

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        val values = PsiTreeUtil.findChildrenOfType(array, MamlValue::class.java)

        assertEquals("Array should contain 3 value elements", 3, values.size)
    }

    fun testNestedArrayStructure() {
        val file = parse("[[1, 2], [3, 4]]")

        val outerArray = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        assertNotNull("Should find outer array", outerArray)

        val innerArrays = PsiTreeUtil.findChildrenOfType(outerArray, MamlArray::class.java)
        assertEquals("Should find 2 inner arrays as children", 2, innerArrays.size)
    }

    // KeyValue Element Tests

    fun testKeyValueContainsKeyAndValue() {
        val file = parse("{ key: \"value\" }")

        val keyValue = PsiTreeUtil.findChildOfType(file, MamlKeyValue::class.java)
        assertNotNull("Should find key-value element", keyValue)

        val key = keyValue?.key
        val value = keyValue?.value

        assertNotNull("KeyValue should have key", key)
        assertNotNull("KeyValue should have value", value)
    }

    fun testKeyValueKeyIsNotNull() {
        val file = parse("{ key: \"value\" }")

        val keyValue = PsiTreeUtil.findChildOfType(file, MamlKeyValue::class.java)
        val key = keyValue?.key

        // Based on the @NotNull annotation in MamlKeyValue.java
        assertNotNull("Key should never be null in valid KeyValue", key)
    }

    fun testKeyValueWithQuotedKey() {
        val file = parse("{ \"quoted-key\": \"value\" }")

        val keyValue = PsiTreeUtil.findChildOfType(file, MamlKeyValue::class.java)
        val key = keyValue?.key

        assertNotNull("Should have key for quoted string", key)
    }

    fun testKeyValueWithIdentifierKey() {
        val file = parse("{ unquoted: \"value\" }")

        val keyValue = PsiTreeUtil.findChildOfType(file, MamlKeyValue::class.java)
        val key = keyValue?.key

        assertNotNull("Should have key for identifier", key)
    }

    // Key Element Tests

    fun testKeyElementType() {
        val file = parse("{ key: \"value\" }")

        val key = PsiTreeUtil.findChildOfType(file, MamlKey::class.java)
        assertNotNull("Should find key element", key)
        assertTrue("Key should be PsiElement", key is PsiElement)
    }

    fun testKeyIsNamedElement() {
        val file = parse("{ key: \"value\" }")

        val key = PsiTreeUtil.findChildOfType(file, MamlKey::class.java)
        assertTrue("Key should implement MamlNamedElement", key is MamlNamedElement)
    }

    // Value Element Tests

    fun testValueElementType() {
        val file = parse("\"hello\"")

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertNotNull("Should find value element", value)
        assertTrue("Value should be PsiElement", value is PsiElement)
    }

    fun testValueIsValueElement() {
        val file = parse("123")

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertTrue("Value should implement MamlValueElement", value is MamlValueElement)
    }

    fun testStringValue() {
        val file = parse("\"hello\"")

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertInstanceOf(value, MamlStringLiteral::class.java)
    }

    fun testRawStringValue() {
        val value = PsiTreeUtil.findChildOfType(parse("\"\"\"hello\"\"\""), MamlValue::class.java)
        assertInstanceOf(value, MamlRawStringLiteral::class.java)
    }

    fun testIdentifierValue() {
        val value = PsiTreeUtil.findChildOfType(parse("hello"), MamlValue::class.java)
        assertInstanceOf(value, MamlIdentifierLiteral::class.java)
    }

    fun testUnterminatedStringValuesAreInvalid() {
        assertInstanceOf(PsiTreeUtil.findChildOfType(parse("\"hello"), MamlValue::class.java), MamlInvalidValue::class.java)
        assertInstanceOf(PsiTreeUtil.findChildOfType(parse("\"\"\"hello"), MamlValue::class.java), MamlInvalidValue::class.java)
    }

    // PSI-2: a string value is named by its value, on one line; other values have no name.
    fun testStringValuesAreNamedByTheirValue() {
        val file = parse("[\"a\\nb\", \"\"\"\nraw\nstring\"\"\", 1, { k: 2 }]")
        val items = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)!!.valueList
        assertEquals(listOf("a\\nb", "raw\\nstring", null, null), items.map { (it as NavigatablePsiElement).name })
        assertEquals(listOf("a\nb", "raw\nstring", null, null), items.map { it.stringValue })
    }

    fun testLiteralsAreLiterals() {
        val file = parse("[\"a\", \"\"\"b\"\"\", 1, true, null, c]")
        val items = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)!!.valueList
        assertTrue(items.all { it is MamlLiteral })
    }

    fun testNumberValue() {
        val file = parse("123")

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertInstanceOf(value, MamlNumberLiteral::class.java)
        assertEquals("Number value text should be '123'", "123", value?.text)
    }

    fun testBooleanValue() {
        val file = parse("true")

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertInstanceOf(value, MamlBooleanLiteral::class.java)
        assertEquals("Boolean value text should be 'true'", "true", value?.text)
    }

    fun testNullValue() {
        val file = parse("null")

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        assertInstanceOf(value, MamlNullLiteral::class.java)
        assertEquals("Null value text should be 'null'", "null", value?.text)
    }

    fun testObjectAsValue() {
        val file = parse("{ key: \"value\" }")

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)

        assertInstanceOf(value, MamlObject::class.java)
    }

    fun testArrayAsValue() {
        val file = parse("[1, 2, 3]")

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)

        assertInstanceOf(value, MamlArray::class.java)
    }

    // Parent-Child Relationship Tests

    fun testValueParentIsFile() {
        val file = parse("123")

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        val parent = value?.parent

        assertTrue("Top-level value parent should be MamlFile", parent is MamlFile)
    }

    fun testKeyValueParentIsObject() {
        val file = parse("{ key: \"value\" }")

        val keyValue = PsiTreeUtil.findChildOfType(file, MamlKeyValue::class.java)
        val parent = keyValue?.parent

        assertTrue("KeyValue parent should be MamlObject", parent is MamlObject)
    }

    fun testItemParentIsArray() {
        val file = parse("[1, 2, 3]")

        val item = PsiTreeUtil.findChildOfType(file, MamlNumberLiteral::class.java)
        val parent = item?.parent

        assertTrue("Item parent should be MamlArray", parent is MamlArray)
    }

    fun testNestedValueParentChain() {
        val file = parse("{ key: [1, 2] }")

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)

        // Array -> KeyValue -> Object -> File
        val arrayParent = array?.parent
        assertTrue("Array parent should be KeyValue", arrayParent is MamlKeyValue)

        val keyValueParent = arrayParent?.parent
        assertTrue("KeyValue parent should be Object", keyValueParent is MamlObject)

        assertTrue("Object parent should be File", keyValueParent?.parent is MamlFile)
    }

    // Sibling Navigation Tests

    fun testKeyValueSiblings() {
        val file = parse("{ a: 1, b: 2, c: 3 }")

        val keyValues = PsiTreeUtil.findChildrenOfType(file, MamlKeyValue::class.java).toList()
        assertEquals("Should have 3 key-value pairs", 3, keyValues.size)

        // All should have the same parent (members element)
        val firstParent = keyValues[0].parent
        val secondParent = keyValues[1].parent
        val thirdParent = keyValues[2].parent

        assertEquals("All key-values should have same parent", firstParent, secondParent)
        assertEquals("All key-values should have same parent", firstParent, thirdParent)
    }

    fun testArrayValueSiblings() {
        val file = parse("[1, 2, 3]")

        val values = PsiTreeUtil.findChildrenOfType(file, MamlValue::class.java).toList()
        // One for the array itself, three for the numbers
        assertTrue("Should have at least 3 value elements", values.size >= 3)

        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)!!
        assertEquals("All items should have the array as parent", listOf(array, array, array), array.valueList.map { it.parent })
    }

    // Text Range Tests

    fun testObjectTextRange() {
        val file = parse("{ key: \"value\" }")

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        val textRange = obj?.textRange

        assertNotNull("Object should have text range", textRange)
        assertTrue("Text range should have positive length", textRange!!.length > 0)
    }

    fun testKeyValueTextRange() {
        val file = parse("{ key: \"value\" }")

        val keyValue = PsiTreeUtil.findChildOfType(file, MamlKeyValue::class.java)
        val textRange = keyValue?.textRange

        assertNotNull("KeyValue should have text range", textRange)
        assertTrue("Text range should span key and value", textRange!!.length > 0)
    }

    fun testValueTextRangeMatchesContent() {
        val file = parse("\"hello\"")

        val value = PsiTreeUtil.findChildOfType(file, MamlValue::class.java)
        val text = value?.text

        assertEquals("Value text should match parsed content", "\"hello\"", text)
    }

    // Element Offset Tests

    fun testNestedElementOffsets() {
        val file = parse("{ key: \"value\" }")

        val obj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        val keyValue = PsiTreeUtil.findChildOfType(file, MamlKeyValue::class.java)

        val objOffset = obj?.textRange?.startOffset ?: 0
        val kvOffset = keyValue?.textRange?.startOffset ?: 0

        assertTrue(
            "KeyValue offset should be after Object opening brace",
            kvOffset > objOffset
        )
    }

    // Finding Elements by Type Tests

    fun testFindAllObjectsInComplexStructure() {
        val file = parse("{ a: { b: { c: \"value\" } } }")

        val objects = PsiTreeUtil.findChildrenOfType(file, MamlObject::class.java)

        assertEquals("Should find 3 nested objects", 3, objects.size)
    }

    fun testFindAllArraysInComplexStructure() {
        val file = parse("{ key: [1, [2, 3], 4] }")

        val arrays = PsiTreeUtil.findChildrenOfType(file, MamlArray::class.java)

        assertEquals("Should find 2 arrays (outer and nested)", 2, arrays.size)
    }

    fun testFindAllValuesInMixedStructure() {
        val file = parse("{ a: 1, b: \"string\", c: true }")

        val values = PsiTreeUtil.findChildrenOfType(file, MamlValue::class.java)

        // One for the object, three for the literal values
        assertTrue("Should have at least 4 values", values.size >= 4)
    }

    // Complex Structure Tests

    fun testDeeplyNestedPsiStructure() {
        val file = parse("{ a: { b: { c: { d: \"deep\" } } } }")

        // Navigate down the structure
        val obj1 = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        assertNotNull("Should find first object", obj1)

        val kv1 = PsiTreeUtil.findChildOfType(obj1, MamlKeyValue::class.java)
        assertNotNull("Should find first key-value", kv1)

        val val1 = kv1?.value
        assertNotNull("Should find first value", val1)

        val obj2 = PsiTreeUtil.findChildOfType(val1, MamlObject::class.java)
        assertNotNull("Should find second nested object", obj2)

        // Verify parent relationships work both ways
        assertNotNull("obj1 should not be null", obj1)
        assertNotNull("obj2 should not be null", obj2)
        assertTrue("Child object's ancestor should be parent object",
            PsiTreeUtil.isAncestor(obj1!!, obj2!!, true))
    }

    fun testMixedArrayAndObjectNesting() {
        val file = parse("{ items: [{ name: \"item1\" }, { name: \"item2\" }] }")

        val outerObj = PsiTreeUtil.findChildOfType(file, MamlObject::class.java)
        val array = PsiTreeUtil.findChildOfType(file, MamlArray::class.java)
        val innerObjects = PsiTreeUtil.findChildrenOfType(array, MamlObject::class.java)

        assertNotNull("Should have outer object", outerObj)
        assertNotNull("Should have array", array)
        assertEquals("Array should contain 2 objects", 2, innerObjects.size)

        // Verify containment
        assertNotNull("outerObj should not be null", outerObj)
        assertNotNull("array should not be null", array)
        assertTrue("Outer object should contain array",
            PsiTreeUtil.isAncestor(outerObj!!, array!!, true))
    }
}