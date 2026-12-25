plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    // Java 17 class files, no newer API: the Android app uses this same build
    jvm { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17; freeCompilerArgs.add("-Xjdk-release=17") } }
    js(IR) { browser(); binaries.library(); generateTypeScriptDefinitions() }
    if (System.getenv("APPLE") == "1") { iosArm64(); if (System.getProperty("os.arch") == "x86_64") iosX64() else iosSimulatorArm64() }          // the simulator of the Mac it is built on
    sourceSets {
        commonMain.dependencies { implementation(libs.kotlinx.datetime); implementation(libs.kotlinx.serialization.json) }
        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.serialization.json)
        }
    }
}

// Tests read the committed fixtures
tasks.withType<Test>().configureEach {
    systemProperty("fixtures.dir", rootProject.file("fixtures").absolutePath)
    testLogging { events("failed", "skipped"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}
