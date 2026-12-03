plugins {
    id("xodus.module")
}

dependencies {
    implementation(project(":entity-store"))
}

tasks.jar {
    enabled = false
}
