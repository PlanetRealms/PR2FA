plugins {
    `java-library`
    `maven-publish`
    id("io.freefair.lombok") version "8.14"
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.17"
    id("com.gradleup.shadow") version "9.1.0"
}

repositories {
    mavenLocal()
    mavenCentral()
    maven("https://jitpack.io")
    maven("https://repo.papermc.io/repository/maven-public/")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

dependencies {
    paperweight.paperDevBundle("1.21.4-R0.1-SNAPSHOT")

    compileOnly("gg.mylittleplanet:MLPToolkit:0.3-SNAPSHOT:all")
    implementation("gg.mylittleplanet:MLPEvents:0.1-SNAPSHOT")

    implementation("dev.samstevens.totp:totp:1.7.1") {
        exclude(group = "com.beust", module = "jcommander")
    }
    // Add safe alternatives for QR code generation
    implementation("com.google.zxing:core:3.5.1")
    implementation("com.google.zxing:javase:3.5.1")
    implementation("commons-codec:commons-codec:1.15")
}

group = "gg.mylittleplanet"
version = "0.1-SNAPSHOT"
description = "2fa"
java.sourceCompatibility = JavaVersion.VERSION_21

publishing {
    publications {
        create<MavenPublication>("maven") {
            groupId = group.toString()
            artifactId = rootProject.name
            version = version
            from(components["java"])
        }
    }
}

tasks {
    assemble {
        dependsOn(reobfJar)
    }

    build {
        dependsOn(shadowJar)
    }

    compileJava {
        options.encoding = Charsets.UTF_8.name()

        options.release.set(21)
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
