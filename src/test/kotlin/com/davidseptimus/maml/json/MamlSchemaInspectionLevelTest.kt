package com.davidseptimus.maml.json

import com.intellij.codeInspection.LocalInspectionEP
import com.intellij.testFramework.fixtures.BasePlatformTestCase

/**
 * Schema violations are warnings by default, as in JSON and YAML (JSN-6).
 */
class MamlSchemaInspectionLevelTest : BasePlatformTestCase() {

    fun testSchemaComplianceIsRegisteredAsWarning() {
        val ep = LocalInspectionEP.LOCAL_INSPECTION.extensionList.single { it.shortName == "MamlSchemaCompliance" }
        assertEquals("WARNING", ep.level)
    }
}
