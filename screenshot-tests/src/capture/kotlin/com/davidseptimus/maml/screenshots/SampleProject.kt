package com.davidseptimus.maml.screenshots

import java.io.File

/**
 * The neutral project the captures show: a small gateway and service config, written from `sample-project/` in the
 * resources. It lives outside any home folder, so no user name can reach a title bar or a popup.
 */
object SampleProject {

    /** Resource path under `sample-project/` to the path in the project. The repository ignores `.idea`. */
    private val FILES = mapOf(
        "gateway.maml" to "gateway.maml",
        "alerts.maml" to "alerts.maml",
        "service.maml" to "service.maml",
        "schemas/service.schema.json" to "schemas/service.schema.json",
        "idea/jsonSchemas.xml" to ".idea/jsonSchemas.xml",
    )

    fun text(relativePath: String): String {
        val stream = SampleProject::class.java.getResourceAsStream("/sample-project/$relativePath")
            ?: error("sample-project/$relativePath is missing from the resources")
        return stream.use { it.readBytes().toString(Charsets.UTF_8) }
    }

    /** Writes every sample file into [dir], leaving files that already match alone. */
    fun create(dir: File) {
        for ((resource, path) in FILES) {
            val target = File(dir, path)
            val content = text(resource)
            if (target.exists() && target.readText() == content) continue
            target.parentFile.mkdirs()
            target.writeText(content)
        }
    }
}
