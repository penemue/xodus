plugins {
    id("xodus.published") apply false
    alias(libs.plugins.shadow) apply false
    alias(libs.plugins.jmh) apply false
    alias(libs.plugins.jmh.report) apply false
}

group = "org.jetbrains.xodus"
version = findProperty("xodusVersion")?.toString() ?: ""

defaultTasks("assemble")

tasks.wrapper {
    gradleVersion = "9.9.3"
    distributionType = Wrapper.DistributionType.BIN
}
