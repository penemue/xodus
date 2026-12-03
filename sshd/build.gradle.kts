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

// add license header to JavaScript files as well
license {
    include("**/*.js")
}
