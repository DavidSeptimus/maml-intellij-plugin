package com.davidseptimus.maml.testing

import com.intellij.openapi.project.Project
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.testFramework.ExtensionTestUtil
import com.jetbrains.jsonSchema.extension.JsonSchemaFileProvider
import com.jetbrains.jsonSchema.extension.JsonSchemaProviderFactory
import com.jetbrains.jsonSchema.extension.SchemaType
import com.jetbrains.jsonSchema.ide.JsonSchemaService

/**
 * Light fixture base for tests that need a JSON Schema bound to the MAML file under test.
 *
 * [bindSchema] replaces every schema provider for the duration of the test with one that maps
 * all `.maml` files to the given schema, following the platform's `JsonSchemaHighlightingTestBase`.
 */
abstract class MamlJsonSchemaTestCase : MamlCodeInsightTestCase() {

    protected fun bindSchema(schemaJson: String) {
        val schemaFile = myFixture.addFileToProject("schemas/test-schema.json", schemaJson).virtualFile
        val provider = object : JsonSchemaFileProvider {
            override fun isAvailable(file: VirtualFile): Boolean = file.extension == "maml"
            override fun getName(): String = "MAML test schema"
            override fun getSchemaFile(): VirtualFile = schemaFile
            override fun getSchemaType(): SchemaType = SchemaType.userSchema
        }
        val factory = object : JsonSchemaProviderFactory {
            override fun getProviders(project: Project): List<JsonSchemaFileProvider> = listOf(provider)
        }
        // Registered before the mask so it runs after the mask is lifted and clears the cached mapping.
        Disposer.register(testRootDisposable) { JsonSchemaService.Impl.get(project).reset() }
        ExtensionTestUtil.maskExtensions(JsonSchemaProviderFactory.EP_NAME, listOf(factory), testRootDisposable)
        JsonSchemaService.Impl.get(project).reset()
    }

    companion object {
        /** Shared by the schema-bound inspection and completion tests. */
        const val TEST_SCHEMA = """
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
