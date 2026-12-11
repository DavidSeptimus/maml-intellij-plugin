import org.jetbrains.changelog.Changelog
import org.jetbrains.changelog.markdownToHTML
import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.models.ProductRelease
import org.jetbrains.intellij.platform.gradle.tasks.VerifyPluginTask.FailureLevel
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    id("java") // Java support
    alias(libs.plugins.kotlin) // Kotlin support
    alias(libs.plugins.intelliJPlatform) // IntelliJ Platform Gradle Plugin
    alias(libs.plugins.intelliJPlatformGrammarKit) // generateLexer / generateParser for the drift check
    alias(libs.plugins.changelog) // Gradle Changelog Plugin
    alias(libs.plugins.kover) // Gradle Kover Plugin
}

group = providers.gradleProperty("pluginGroup").get()
version = providers.gradleProperty("pluginVersion").get()

// Set the JVM language level used to build the project.
kotlin {
    jvmToolchain(21)
    compilerOptions {
        // Emit metadata and stdlib calls the oldest supported IDE can load. 2025.3 (pluginSinceBuild 253)
        // bundles kotlin-stdlib 2.2.20; keep these in step with pluginSinceBuild in gradle.properties.
        // Kotlin 2.5 deprecates language version 2.2. A Kotlin release that drops it needs a floor of
        // 261 (2026.1 bundles stdlib 2.3.20) before the plugin can move to it.
        languageVersion = KotlinVersion.KOTLIN_2_2
        apiVersion = KotlinVersion.KOTLIN_2_2
    }
}

// Configure project's dependencies
repositories {
    mavenCentral()

    // IntelliJ Platform Gradle Plugin Repositories Extension - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-repositories-extension.html
    intellijPlatform {
        defaultRepositories()
    }
}

// Dependencies are managed with Gradle version catalog - read more: https://docs.gradle.org/current/userguide/platforms.html#sub:version-catalog
dependencies {
    testImplementation(libs.junit)
    testImplementation(libs.opentest4j)

    // IntelliJ Platform Gradle Plugin Dependencies Extension - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-dependencies-extension.html
    intellijPlatform {
        intellijIdea(providers.gradleProperty("platformVersion"))

        // Plugin Dependencies. Uses `platformBundledPlugins` property from the gradle.properties file for bundled IntelliJ Platform plugins.
        bundledPlugins(providers.gradleProperty("platformBundledPlugins").map { it.split(',') })

        // Plugin Dependencies. Uses `platformPlugins` property from the gradle.properties file for plugin from JetBrains Marketplace.
        plugins(providers.gradleProperty("platformPlugins").map { it.split(',') })

        // Module Dependencies. Uses `platformBundledModules` property from the gradle.properties file for bundled IntelliJ Platform modules.
        bundledModules(providers.gradleProperty("platformBundledModules").map { it.split(',') })

        testFramework(TestFrameworkType.Platform)

        // Same versions as the IDE procedure in docs/parsing/code-generation.md
        grammarKit(libs.versions.grammarKit)
        jflex(libs.versions.jflex)
    }
}

// Configure IntelliJ Platform Gradle Plugin - read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin-extension.html
intellijPlatform {
    // Share one extracted-IDE cache across all plugin repos; path comes from global config
    // (INTELLIJ_PLATFORM_IDES_CACHE env or ~/.gradle/gradle.properties), with a portable default.
    caching {
        ides {
            enabled.set(true)
            path.set(layout.dir(
                providers.environmentVariable("INTELLIJ_PLATFORM_IDES_CACHE")
                    .orElse(providers.gradleProperty("org.jetbrains.intellij.platform.intellijPlatformIdesCache"))
                    .orElse("${System.getProperty("user.home")}/idea-sandbox/downloads")
                    .map { file(it).absoluteFile }
            ))
        }
    }

    pluginConfiguration {
        name = providers.gradleProperty("pluginName")
        version = providers.gradleProperty("pluginVersion")

        // Extract the <!-- Plugin description --> section from README.md and provide for the plugin's manifest
        description = providers.fileContents(layout.projectDirectory.file("README.md")).asText.map {
            val start = "<!-- Plugin description -->"
            val end = "<!-- Plugin description end -->"

            with(it.lines()) {
                if (!containsAll(listOf(start, end))) {
                    throw GradleException("Plugin description section not found in README.md:\n$start ... $end")
                }
                subList(indexOf(start) + 1, indexOf(end)).joinToString("\n").let(::markdownToHTML)
            }
        }

        val changelog = project.changelog // local variable for configuration cache compatibility
        // Get the latest available change notes from the changelog file
        changeNotes = providers.gradleProperty("pluginVersion").map { pluginVersion ->
            with(changelog) {
                renderItem(
                    (getOrNull(pluginVersion) ?: getUnreleased())
                        .withHeader(false)
                        .withEmptySections(false),
                    Changelog.OutputType.HTML,
                )
            }
        }

        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
            untilBuild = providers.gradleProperty("pluginUntilBuild")
        }
    }

    signing {
        certificateChain = providers.environmentVariable("CERTIFICATE_CHAIN")
        privateKey = providers.environmentVariable("PRIVATE_KEY")
        password = providers.environmentVariable("PRIVATE_KEY_PASSWORD")
    }

    publishing {
        token = providers.environmentVariable("PUBLISH_TOKEN")
        // The pluginVersion is based on the SemVer (https://semver.org) and supports pre-release labels, like 2.1.7-alpha.3
        // Specify pre-release label to publish the plugin in a custom Release Channel automatically. Read more:
        // https://plugins.jetbrains.com/docs/intellij/deployment.html#specifying-a-release-channel
        channels = providers.gradleProperty("pluginVersion").map { listOf(it.substringAfter('-', "").substringBefore('.').ifEmpty { "default" }) }
    }

    pluginVerification {
        ides {
            // The newest build of each branch from pluginSinceBuild on. An EAP or RC newer than the
            // branch's stable release takes its place, so this covers the latest EAP.
            recommended()
            // The newest stable release of each branch, which recommended() skips while an EAP is out.
            select {
                channels = listOf(ProductRelease.Channel.RELEASE)
            }
        }
        // No untilBuild cap, so every future IDE gets the plugin: fail on anything that would break it there.
        failureLevel = listOf(
            FailureLevel.COMPATIBILITY_PROBLEMS,
            FailureLevel.INVALID_PLUGIN,
            FailureLevel.SCHEDULED_FOR_REMOVAL_API_USAGES,
            FailureLevel.OVERRIDE_ONLY_API_USAGES,
        )
    }
}

// The sandbox that :screenshot-tests:captureMarketplaceShots drives through Remote Robot. It takes over the
// screen, so it is only ever started by hand: nothing in check, build or CI depends on it.
intellijPlatformTesting {
    runIde {
        register("runIdeForUiTests") {
            version = providers.gradleProperty("uiTestIdeVersion")
            task {
                val robotPort = providers.gradleProperty("robotServerPort").orElse("8082")
                jvmArgumentProviders += CommandLineArgumentProvider {
                    listOf(
                        "-Drobot-server.port=${robotPort.get()}",
                        "-Dide.mac.message.dialogs.as.sheets=false",
                        "-Djb.privacy.policy.text=<!--999.999-->",
                        "-Djb.consents.confirmation.enabled=false",
                        "-Didea.trust.all.projects=true",
                        "-Dide.show.tips.on.startup.default.value=false",
                    )
                }

                // The platform saves the built-in HTTP server's fallback port as a custom port. When another IDE
                // holds it on a later run, a sticky "Cannot start built-in HTTP server" balloon sits in every
                // capture. Move the saved port to a lane no other IDE uses before launch.
                val configDir = sandboxConfigDirectory
                doFirst {
                    val optionsFile = configDir.get().file("options/other.xml").asFile
                    if (optionsFile.exists()) {
                        val text = optionsFile.readText()
                        val patched = text.replace(
                            Regex("""<component name="BuiltInServerOptions"[^>]*/>"""),
                            """<component name="BuiltInServerOptions" builtInServerPort="63998" />""",
                        )
                        if (patched != text) optionsFile.writeText(patched)
                    }
                }
            }
            // Air adds its own editor tab and toolbar widget to every project, which has nothing to do with MAML.
            prepareSandboxTask {
                disabledPlugins.add("com.intellij.air")
            }
            plugins {
                // The same version as the Remote Robot client in screenshot-tests, so the protocol matches.
                robotServerPlugin(libs.versions.remoteRobot)
            }
        }
    }
}

// Configure Gradle Changelog Plugin - read more: https://github.com/JetBrains/gradle-changelog-plugin
changelog {
    groups.empty()
    repositoryUrl = providers.gradleProperty("pluginRepositoryUrl")
}

// Configure Gradle Kover Plugin - read more: https://github.com/Kotlin/kotlinx-kover#configuration
kover {
    reports {
        // Grammar-Kit and JFlex output under src/main/java
        filters {
            excludes {
                classes(
                    "com.davidseptimus.maml.lang.MamlLexer",
                    "com.davidseptimus.maml.lang.parser.MamlParser",
                    "com.davidseptimus.maml.lang.parser.MamlParser\$*",
                    "com.davidseptimus.maml.lang.psi.MamlTypes",
                    "com.davidseptimus.maml.lang.psi.MamlTypes\$*",
                    "com.davidseptimus.maml.lang.psi.MamlVisitor",
                    "com.davidseptimus.maml.lang.psi.impl.*",
                )
            }
        }
        total {
            xml {
                onCheck = true
            }
        }
    }
}

tasks {
    wrapper {
        gradleVersion = providers.gradleProperty("gradleVersion").get()
    }

    publishPlugin {
        dependsOn(patchChangelog)
    }

    // Unit tests load every bundled plugin through one classloader. Vue's LSP service then fails
    // to locate its own lib/ directory (PluginManagerCore.getPluginDistDirByClass) on a pooled
    // thread, and the logged error fails whichever MAML test is running at that moment.
    prepareTestSandbox {
        disabledPlugins.add("org.jetbrains.plugins.vue")
    }

    // The lexer and parser under src/main/java are generated by the IDE and committed
    // (docs/parsing/code-generation.md). These tasks regenerate them headlessly into build/ so
    // verifyGeneratedSources can fail CI when the committed code and the grammars disagree.
    generateLexer {
        // JFlex records the grammar path relative to its working directory in the output header.
        // Running next to the grammar matches the IDE, which writes the bare file name.
        val grammarDir = "src/main/kotlin/com/davidseptimus/maml/lang"
        workingDir = layout.projectDirectory.dir(grammarDir).asFile
        inputs.property("workingDir", grammarDir) // part of the output, so part of the cache key
        sourceFile = layout.projectDirectory.file("src/main/kotlin/com/davidseptimus/maml/lang/MamlLexer.flex")
        pathToClass = "com/davidseptimus/maml/lang/MamlLexer.java"
    }

    generateParser {
        sourceFile = layout.projectDirectory.file("src/main/kotlin/com/davidseptimus/maml/lang/MamlParser.bnf")
        pathToParser = "com/davidseptimus/maml/lang/parser/MamlParser.java"
        pathToPsiRoot = "com/davidseptimus/maml/lang/psi"
        // Grammar-Kit copies constructor annotations from mixin classes it can resolve. The IDE
        // resolves them from the project; headless, they must be on the classpath.
        classpath += sourceSets.main.get().output
    }

    register("verifyGeneratedSources") {
        group = "verification"
        description = "Fails when the committed lexer or parser differs from what the grammars generate."
        dependsOn(generateLexer, generateParser)

        val lexerRoot = generateLexer.flatMap { it.targetRootOutputDir }
        val parserRoot = generateParser.flatMap { it.targetRootOutputDir }
        val committedRoot = layout.projectDirectory.dir("src/main/java")
        inputs.dir(lexerRoot)
        inputs.dir(parserRoot)
        inputs.dir(committedRoot)

        doLast {
            fun javaFiles(root: File) = root.walk().filter { it.isFile && it.extension == "java" }
            // Line endings depend on the checkout (core.autocrlf); the generators write LF.
            fun content(file: File) = file.readText().replace("\r\n", "\n")

            val committed = committedRoot.asFile
            val generated = sequenceOf(lexerRoot.get().asFile, parserRoot.get().asFile)
                .flatMap { root -> javaFiles(root).map { it.relativeTo(root).invariantSeparatorsPath to it } }
                .toMap()
            // Every Java file under src/main/java is generated except the parser util.
            val handWritten = setOf("com/davidseptimus/maml/lang/parser/MamlParserUtil.java")
            val committedPaths = javaFiles(committed)
                .map { it.relativeTo(committed).invariantSeparatorsPath }
                .filterNot { it in handWritten }
                .toSet()

            val problems = buildList {
                (generated.keys - committedPaths).sorted().forEach { add("missing from src/main/java: $it") }
                (committedPaths - generated.keys).sorted().forEach { add("not generated by the grammars: src/main/java/$it") }
                (generated.keys intersect committedPaths).sorted()
                    .filter { content(generated.getValue(it)) != content(committed.resolve(it)) }
                    .forEach { add("differs from the grammars: src/main/java/$it") }
            }
            if (problems.isNotEmpty()) {
                throw GradleException(
                    "Generated sources are out of date. Regenerate them as described in docs/parsing/code-generation.md.\n" +
                        problems.joinToString("\n") { "  $it" },
                )
            }
        }
    }

    // Golden files are read at test time, so a change to them alone must rerun the tests.
    test {
        inputs.dir("src/test/testData").withPathSensitivity(PathSensitivity.RELATIVE)
        inputs.property("mamlOverwriteTestData", providers.environmentVariable("MAML_OVERWRITE_TESTDATA").orElse(""))
    }
}
