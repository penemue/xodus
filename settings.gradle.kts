pluginManagement {
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
    }
}

rootProject.name = "xodus"

include(
    "utils",
    "openAPI",
    "compress",
    "crypto",
    "environment",
    "vfs",
    "lucene-directory",
    "multinode",
    "entity-store",
    "query",
    "benchmarks",
    "samples",
    "sshd",
    "tools",
)
