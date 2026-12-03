plugins {
    id("xodus.published")
}

dependencies {
    api(project(":vfs"))
    implementation(libs.lucene.core)
    implementation(libs.lucene.analysis.common)
    implementation(libs.lucene.queries)
    implementation(libs.lucene.queryparser)
    testImplementation(project(":environment", "testOutput"))
    testImplementation(project(":utils", "testOutput"))
}
