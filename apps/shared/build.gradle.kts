plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}
dependencies {
    api(project(":engine"))
    api(libs.kotlinx.serialization.json)
    testImplementation(kotlin("test"))
}
// The content JSON (guide, terms, names, checklists, ...) ships inside the app as resources: offline, four languages.
tasks.processResources {
    from(rootProject.file("content")) { include("*.json"); exclude("index.json", "yogas.json"); into("content") }
}
tasks.test {
    systemProperty("repo.dir", rootProject.projectDir.absolutePath)
    systemProperty("fixtures.dir", rootProject.file("fixtures").absolutePath)
    testLogging { events("failed"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
}
// The method pages travel with the Workbench so every "method" control opens offline.
tasks.processResources { from(rootProject.file("docs/methods")) { include("*.md"); into("methods") } }
