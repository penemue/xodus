plugins {
    id("xodus.published")
}

dependencies {
    api(project(":entity-store"))
    api(libs.keap)
    testImplementation(project(":entity-store", "testOutput"))
    testImplementation(project(":utils", "testOutput"))
}
