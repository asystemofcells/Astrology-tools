plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvm()
    js(IR) { browser(); binaries.library(); generateTypeScriptDefinitions() }
    // android(): added with the Android SDK in phase 6 (not available in the build container, see STATUS.md)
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
