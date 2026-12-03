plugins {
    id("xodus.published")
}

dependencies {
    api(project(":compress"))
    testImplementation(project(":utils", "testOutput"))
}
