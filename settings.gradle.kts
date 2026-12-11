rootProject.name = "maml-intellij-plugin"

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

// Remote Robot capture of the JetBrains Marketplace screenshots. Run by hand only; see screenshot-tests/README.md.
include("screenshot-tests")
