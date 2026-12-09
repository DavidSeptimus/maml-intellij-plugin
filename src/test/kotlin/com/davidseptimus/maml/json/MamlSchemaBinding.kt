package com.davidseptimus.maml.json

import com.intellij.openapi.vfs.VirtualFile
import com.intellij.testFramework.fixtures.CodeInsightTestFixture
import com.jetbrains.jsonSchema.extension.JsonSchemaFileProvider
import com.jetbrains.jsonSchema.extension.JsonSchemaProviderFactory
import com.jetbrains.jsonSchema.extension.SchemaType
import com.jetbrains.jsonSchema.ide.JsonSchemaService

/**
 * Binds [schemaText] to every `.maml` file in the fixture's project until the test ends.
 */
fun CodeInsightTestFixture.bindMamlSchema(schemaText: String) {
    val schemaFile = addFileToProject("schemas/test.schema.json", schemaText).virtualFile
    val provider = object : JsonSchemaFileProvider {
        override fun isAvailable(file: VirtualFile): Boolean = file.extension == "maml"
        override fun getName(): String = "MAML test schema"
        override fun getSchemaFile(): VirtualFile = schemaFile
        override fun getSchemaType(): SchemaType = SchemaType.userSchema
    }
    JsonSchemaProviderFactory.EP_NAME.point.registerExtension(
        JsonSchemaProviderFactory { listOf(provider) },
        testRootDisposable
    )
    JsonSchemaService.Impl.get(project).reset()
}
