plugins {
    id("xodus.published")
}

dependencies {
    api(project(":utils"))
    testImplementation(project(":utils", "testOutput"))
}
