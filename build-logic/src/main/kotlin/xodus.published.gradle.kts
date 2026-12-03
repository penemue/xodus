plugins {
    id("xodus.module")
    `maven-publish`
    signing
    id("org.jetbrains.dokka-javadoc")
}

fun stringProperty(name: String, default: String = "") = findProperty(name)?.toString() ?: default

val isSnapshot = version.toString().endsWith("SNAPSHOT")
val isDailyBuild = stringProperty("dailyBuild").toBoolean()
val publishUsername = stringProperty("mavenPublishUsername")
val publishPassword = stringProperty("mavenPublishPassword")
val signingKeyId = stringProperty("signingKeyId")

java {
    withSourcesJar()
}

val javadocJar = tasks.register<Jar>("javadocJar") {
    archiveClassifier = "javadoc"
    from(tasks.dokkaGeneratePublicationJavadoc.flatMap { it.outputDirectory })
}

publishing {
    publications {
        register<MavenPublication>("maven") {
            from(components["java"])
            artifact(javadocJar)
            artifactId = base.archivesName.get()
            pom {
                name = "Xodus"
                description = "Xodus is pure Java transactional schema-less embedded database"
                url = "https://github.com/penemue/xodus"
                inceptionYear = "2010"
                scm {
                    url = "https://github.com/penemue/xodus"
                    connection = "scm:git:https://github.com/penemue/xodus.git"
                    developerConnection = "scm:git:https://github.com/penemue/xodus.git"
                }
                licenses {
                    license {
                        name = "The Apache Software License, Version 2.0"
                        url = "https://www.apache.org/licenses/LICENSE-2.0.txt"
                        distribution = "repo"
                    }
                }
                developers {
                    developer {
                        id = "penemue"
                        name = "Vyacheslav Lukianov"
                        url = "https://github.com/penemue"
                    }
                    developer {
                        id = "JetBrains"
                        name = "JetBrains Team"
                        organization = "JetBrains s.r.o"
                        organizationUrl = "https://www.jetbrains.com"
                    }
                }
            }
        }
    }
    repositories {
        val url = if (isDailyBuild) "https://packages.jetbrains.team/maven/p/xodus/xodus-daily" else stringProperty("mavenPublishUrl")
        if (url.isNotEmpty()) {
            maven(url) {
                credentials {
                    username = publishUsername
                    password = publishPassword
                }
            }
        }
    }
}

if (!isSnapshot && signingKeyId.isNotEmpty()) {
    extra["signing.keyId"] = signingKeyId
    extra["signing.password"] = stringProperty("signingPassword")
    extra["signing.secretKeyRingFile"] = stringProperty("signingSecretKeyRingFile", rootProject.file("key.gpg").path)
}

signing {
    isRequired = !isSnapshot && signingKeyId.isNotEmpty()
    sign(publishing.publications["maven"])
}

tasks.withType<Sign>().configureEach {
    onlyIf { signing.isRequired }
}

tasks.withType<PublishToMavenRepository>().configureEach {
    onlyIf { version.toString().isNotEmpty() && !(isDailyBuild && project.name == "tools") }
}
