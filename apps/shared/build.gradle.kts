plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}
// Android runs this code too: Java 17 class files and no API newer than Java 17
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
kotlin { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17; freeCompilerArgs.add("-Xjdk-release=17") } }
dependencies {
    api(project(":engine"))
    api(libs.kotlinx.serialization.json)
    testImplementation(kotlin("test"))
}
// The content JSON (guide, terms, names, checklists, ...) ships inside the app as resources: offline, four languages.
// Paths are relative to this module, because apps/android builds it from another root project.
tasks.processResources {
    from(file("../../content")) { include("*.json", "notices.txt"); exclude("index.json", "yogas.json"); into("content") }
}
tasks.test {
    systemProperty("repo.dir", rootProject.projectDir.absolutePath)
    systemProperty("fixtures.dir", rootProject.file("fixtures").absolutePath)
    testLogging { events("failed"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}
// The method pages travel with the Workbench so every "method" control opens offline.
tasks.processResources { from(file("../../docs/methods")) { include("*.md"); into("methods") } }
