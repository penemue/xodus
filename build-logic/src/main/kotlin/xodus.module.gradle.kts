import java.time.Year

plugins {
    `java-library`
    id("org.jetbrains.kotlin.jvm")
    id("com.github.hierynomus.license")
}

val libs = versionCatalogs.named("libs")
fun library(alias: String) = libs.findLibrary(alias).get()
val javaVersion = libs.findVersion("java").get().requiredVersion.toInt()

group = rootProject.group
version = rootProject.version

base {
    archivesName = "${rootProject.name}-${project.name}"
}

kotlin {
    jvmToolchain(javaVersion)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = javaVersion
}

license {
    header = rootProject.file("license/copyright.ftl")
    strictCheck = true
    ext["inceptionYear"] = 2010
    ext["year"] = Year.now().value
    ext["owner"] = "JetBrains s.r.o."
    include("**/*.kt")
    include("**/*.java")
    mapping("kt", "JAVADOC_STYLE")
}

dependencies {
    api(library("kotlin-stdlib"))
    implementation(library("kotlin-logging"))
    implementation(library("commons-compress"))
    testImplementation(library("junit"))
    testImplementation(library("slf4j-simple"))
}

/**
 * Test classes of the module, consumed by tests of other modules as `project(":module", "testOutput")`.
 */
val testJar = tasks.register<Jar>("testJar") {
    archiveClassifier = "tests"
    from(sourceSets.test.map { it.output })
}

configurations.consumable("testOutput") {
    outgoing.artifact(testJar)
}

tasks.jar {
    manifest {
        attributes(
            "Implementation-Title" to base.archivesName.get(),
            "Implementation-Version" to project.version,
        )
    }
}

tasks.test {
    minHeapSize = "1g"
    maxHeapSize = "1g"
    jvmArgs("-ea")
    // uncomment the following line to attach a debugger
    // jvmArgs("-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=2808")
}

// tests for most of the modules run with database encryption turned on
if (project.name !in setOf("benchmarks", "compress", "crypto", "openAPI", "samples", "utils")) {
    tasks.test {
        systemProperty("exodus.cipherId", "jetbrains.exodus.crypto.streamciphers.JBChaChaStreamCipherProvider")
        systemProperty("exodus.cipherKey", "000102030405060708090a0b0c0d0e0f000102030405060708090a0b0c0d0e0f")
        systemProperty("exodus.cipherBasicIV", "314159262718281828")
        // force v2 database format in tests
        systemProperty("exodus.useVersion1Format", "false")
        // force using bitmaps in entity-store implementation
        systemProperty("exodus.entityStore.useIntForLocalId", "true")
        // uncomment the following line to run tests in-memory
        // systemProperty("exodus.log.readerWriterProvider", "jetbrains.exodus.io.inMemory.MemoryDataReaderWriterProvider")
    }
    dependencies {
        testImplementation(project(":crypto"))
    }
}
