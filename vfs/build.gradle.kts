plugins {
    id("xodus.published")
}

dependencies {
    api(project(":environment"))
    testImplementation(project(":environment", "testOutput"))
    testImplementation(project(":utils", "testOutput"))
    testImplementation(libs.aircompressor)
}
