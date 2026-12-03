plugins {
    id("xodus.published")
}

dependencies {
    api(project(":entity-store"))
    api(libs.aws.s3)
    implementation(libs.aws.netty.nio.client)
    implementation(libs.jackson.databind)
    implementation(platform(libs.netty.bom))
    implementation(libs.netty.transport)
    implementation(libs.netty.codec.http)

    testImplementation(project(":environment", "testOutput"))
    testImplementation(project(":utils", "testOutput"))
    testImplementation(libs.s3mock)
    testImplementation(libs.kotlinx.coroutines.core)
}
