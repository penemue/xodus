plugins {
    id("xodus.published")
}

dependencies {
    api(project(":vfs"))
    testImplementation(libs.classgraph)
    testImplementation(project(":utils", "testOutput"))
}
