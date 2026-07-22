plugins {
    `java-library`
    `maven-publish`
    id("io.freefair.lombok") version "9.5.0"
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.21"
    id("com.gradleup.shadow") version "9.6.0"
}

repositories {
    mavenLocal()
    mavenCentral()
    maven("https://jitpack.io")
    maven("https://repo.papermc.io/repository/maven-public/")
}

val javaVersion = 21

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))
}

dependencies {
    paperweight.paperDevBundle("1.21.11-R0.1-SNAPSHOT")

    compileOnly("com.planetrealms:PRToolkit-shadow:0.3-SNAPSHOT")

    implementation("dev.samstevens.totp:totp:1.7.1") {
        exclude(group = "com.beust", module = "jcommander")
    }
    // Add safe alternatives for QR code generation
    implementation("com.google.zxing:core:3.5.1")
    implementation("com.google.zxing:javase:3.5.1")
    implementation("commons-codec:commons-codec:1.15")
}

group = "com.planetrealms"
version = "0.1-SNAPSHOT"
description = "2fa"

publishing {
    publications {
        create<MavenPublication>("shadow") {
            from(components["shadow"])
            groupId = group.toString()
            // Doing this to fix my local issue where IDE doesn't resolve it correctly in other projects
            artifactId = rootProject.name + "-shadow"
            version = version.toString()
        }
    }
}

tasks {
    jar {
        enabled = false
    }
    shadowJar {
        archiveClassifier.set("")
    }
    
    build {
        dependsOn(shadowJar)
    }

    compileJava {
        options.encoding = Charsets.UTF_8.name()

        options.release.set(javaVersion)
    }
    javadoc {
        options.encoding = Charsets.UTF_8.name()
    }
    processResources {
        filesMatching("plugin.yml") {
            expand("version" to project.version)
        }
    }
}
