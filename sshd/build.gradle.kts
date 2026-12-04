plugins {
    id("xodus.published")
}

dependencies {
    api(project(":entity-store"))
    implementation(libs.apache.sshd)
    implementation(libs.commons.cli)
    implementation(libs.rhino)
    implementation(libs.rhino.tools)
}

spotless {
    format("javascript") {
        target("src/**/*.js")
        licenseHeader(
            rootProject.file("gradle/license-header.txt").readText().replaceFirst("/**", "/*"),
            "(var |function |println|/\\*\\*)",
        )
    }
}
