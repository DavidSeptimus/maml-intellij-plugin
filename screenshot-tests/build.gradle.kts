// Remote Robot capture of the raw JetBrains Marketplace screenshots. See README.md.
//
// The capture code lives in its own source set, not in `test`, so `./gradlew check` and CI never compile or run it:
// it needs a sandbox IDE started by hand with `./gradlew runIdeForUiTests`, and it takes over the screen.

plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(21)
}

repositories {
    mavenCentral()
    maven("https://packages.jetbrains.team/maven/p/ij/intellij-dependencies")
}

val capture: SourceSet by sourceSets.creating

dependencies {
    // gradle.properties turns off the Kotlin plugin's automatic stdlib dependency for the whole build.
    "captureImplementation"(kotlin("stdlib"))
    "captureImplementation"(libs.remoteRobot)
    "captureImplementation"(libs.remoteRobotFixtures)
    "captureImplementation"(libs.junit)
    "captureRuntimeOnly"(libs.slf4jSimple)
}

// Paths are resolved here, at configuration time, so the task stays configuration-cache safe.
val shotsDir = rootProject.layout.projectDirectory.dir("docs/marketplace/screenshots").asFile.absolutePath

tasks.register<Test>("captureMarketplaceShots") {
    group = "documentation"
    description = "Captures the raw Marketplace screenshots into docs/marketplace/screenshots/. " +
        "Start the sandbox first with ./gradlew runIdeForUiTests."
    testClassesDirs = capture.output.classesDirs
    classpath = capture.runtimeClasspath
    useJUnit()

    systemProperty("robot.server.port", providers.gradleProperty("robotServerPort").getOrElse("8082"))
    systemProperty("shots.output.dir", shotsDir)
    // Outside any home folder, so no user name reaches a title bar or popup. The folder name is the project name.
    systemProperty("shots.project.dir", "/tmp/maml-marketplace/acme-gateway")
    providers.gradleProperty("shots").orNull?.let { filter { includeTestsMatching("*.$it") } }

    // Remote Robot's Gson reads Throwable fields reflectively.
    jvmArgs("--add-opens", "java.base/java.lang=ALL-UNNAMED")
    // The worker uses AWT (Robot, the clipboard). Without this, macOS gives it a Dock icon and it can take focus
    // from the IDE in the middle of a capture.
    systemProperty("apple.awt.UIElement", "true")

    // A capture's result is on the screen, not in anything Gradle tracks: never skip it or take it from the cache.
    doNotTrackState("Captures the screen of a running IDE")
    testLogging {
        events("passed", "skipped", "failed")
        showStandardStreams = true
    }
}
