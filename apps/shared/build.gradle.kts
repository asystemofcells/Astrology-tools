plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}
// The calculation screens' logic and words for every app. jvm: the desktop apps and Android. js: Ubuntu Touch. iOS: iPhone and iPad (APPLE=1).
kotlin {
    // Android runs this code too: Java 17 class files and no API newer than Java 17
    jvm { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17; freeCompilerArgs.add("-Xjdk-release=17") } }
    js(IR) { browser() }
    if (System.getenv("APPLE") == "1") { iosArm64(); if (System.getProperty("os.arch") == "x86_64") iosX64() else iosSimulatorArm64() }          // the simulator of the Mac it is built on
    sourceSets {
        commonMain.dependencies { api(project(":engine")); api(libs.kotlinx.serialization.json); api(libs.kotlinx.datetime) }
        jvmTest.dependencies { implementation(kotlin("test")) }
    }
    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }
}
// The content JSON (guide, terms, names, checklists, ...) and the method pages ship inside the app as resources: offline, four languages.
// Paths are relative to this module, because apps/android builds it from another root project.
tasks.named<ProcessResources>("jvmProcessResources") {
    from(file("../../content")) { include("*.json", "notices.txt"); exclude("index.json", "yogas.json"); into("content") }
    from(file("../../docs/methods")) { include("*.md"); into("methods") }
}
tasks.withType<Test>().configureEach {
    systemProperty("repo.dir", rootProject.projectDir.absolutePath)
    systemProperty("fixtures.dir", rootProject.file("fixtures").absolutePath)
    testLogging { events("failed"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}
