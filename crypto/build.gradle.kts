plugins {
    id("xodus.published")
}

dependencies {
    api(project(":environment"))
    implementation(libs.bouncycastle.bcpg)
    testImplementation(project(":openAPI", "testOutput"))
}
