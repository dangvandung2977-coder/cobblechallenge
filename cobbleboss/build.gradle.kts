plugins {
    id("fabric-loom") version "1.14.6"
    id("maven-publish")
    kotlin("jvm") version "2.3.10"
    id("org.jetbrains.kotlin.plugin.serialization") version "2.3.10"
}

version = "1.0.0"
group = "com.example.cobbleboss"

repositories {
    mavenCentral()
    maven("https://maven.impactdev.net/repository/development/") // Cobblemon
    maven("https://maven.terraformersmc.com/releases/") // ModMenu/ClothConfig if needed
    maven("https://maven.fabricmc.net/") // Fabric
    maven("https://jitpack.io")
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    mappings("net.fabricmc:yarn:${property("yarn_mappings")}:v2")
    modImplementation("net.fabricmc:fabric-loader:${property("loader_version")}")

    modImplementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_version")}")
    modImplementation("net.fabricmc:fabric-language-kotlin:${property("fabric_kotlin_version")}")

    modImplementation("com.cobblemon:fabric:${property("cobblemon_version")}")

    implementation(kotlin("stdlib-jdk8"))
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") {
        expand("version" to project.version)
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(21))
    }
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}
