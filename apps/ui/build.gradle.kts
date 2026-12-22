plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
kotlin { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17; freeCompilerArgs.add("-Xjdk-release=17") } }
// src/main holds the screens and is compiled by apps/android as well; src/desktop holds what only a computer has (its bundled fonts).
sourceSets.main { kotlin.srcDir("src/desktop/kotlin"); resources.srcDir("src/desktop/resources") }
// the layout check that the tests of all three apps share
sourceSets.test { kotlin.srcDir("src/audit/kotlin") }
tasks.processResources { from("src/fonts") { into("fonts") } }
dependencies {
    api(project(":apps:shared"))
    api(compose.desktop.currentOs)
    api(compose.material3)
    testImplementation(kotlin("test"))
    testImplementation(compose.desktop.uiTestJUnit4)
}
tasks.test { systemProperty("repo.dir", rootProject.projectDir.absolutePath); testLogging { events("failed"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }
