plugins {
    id("xodus.published")
    alias(libs.plugins.shadow)
}

dependencies {
    implementation(project(":sshd"))
    implementation(project(":crypto"))
    implementation(libs.sshj)
}

// the shadow jar is a self-contained archive with all dependencies packed, it is published instead of the plain jar
tasks.shadowJar {
    archiveClassifier = ""
    manifest {
        attributes("Main-Class" to "jetbrains.exodus.MainKt")
    }
}

tasks.jar {
    archiveClassifier = "plain"
}

for (name in listOf("apiElements", "runtimeElements")) {
    configurations.named(name) {
        outgoing.artifacts.clear()
        outgoing.artifact(tasks.shadowJar)
    }
}
