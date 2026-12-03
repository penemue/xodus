plugins {
    id("xodus.module")
    alias(libs.plugins.jmh)
    alias(libs.plugins.jmh.report)
}

dependencies {
    jmh(project(":environment"))
    jmh(project(":entity-store"))
    jmh(project(":query"))
    jmh(project(":crypto"))
    jmh(libs.jmh.core)
    jmh(libs.jmh.generator.annprocess)
    jmh(libs.junit)
    jmh(libs.mapdb)
    jmh(libs.chronicle.map)
    jmh(libs.h2.mvstore)
    jmh(libs.lmdbjava)
    jmh(libs.persistit)
}

jmh {
    // uncomment the following line to exclude all benchmarks except Xodus Tokyo Cabinet
    // excludes = listOf("dataStructures|util|chronicle|h2|mapdb|lmdb|persistit|query|crypto")
    jmhVersion = libs.versions.jmh.asProvider()
    jvmArgsPrepend = listOf(
        "-Xmx1g", "-Xms1g",
        // required by LMDB and Chronicle Map
        "--add-opens=java.base/java.nio=ALL-UNNAMED",
        "--add-opens=java.base/sun.nio.ch=ALL-UNNAMED",
        "--add-opens=java.base/java.lang=ALL-UNNAMED",
        "--add-opens=java.base/java.lang.reflect=ALL-UNNAMED",
        "--add-opens=java.base/jdk.internal.misc=ALL-UNNAMED",
        "--add-exports=java.base/jdk.internal.ref=ALL-UNNAMED",
        "--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED",
        "--add-exports=java.base/sun.nio.ch=ALL-UNNAMED",
        "--add-exports=jdk.unsupported/sun.misc=ALL-UNNAMED",
        "--add-exports=jdk.compiler/com.sun.tools.javac.file=ALL-UNNAMED",
        "--enable-native-access=ALL-UNNAMED",
    )
    duplicateClassesStrategy = DuplicatesStrategy.WARN
    resultFormat = "JSON"
}

jmhReport {
    jmhResultPath = layout.buildDirectory.file("results/jmh/results.json").get().asFile.path
    jmhReportOutput = layout.buildDirectory.dir("reports/jmh").get().asFile.path
}

tasks.jmh {
    finalizedBy(tasks.jmhReport)
}
