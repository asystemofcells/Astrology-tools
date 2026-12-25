plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}
// One set of screens for every system. commonMain is also compiled by apps/android as plain sources, so nothing in it may be `expect`:
// what a system does in its own way comes in through an interface (see Host). jvm: the desktop apps. js: Ubuntu Touch. iOS: iPhone and iPad (APPLE=1).
kotlin {
    jvm { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17; freeCompilerArgs.add("-Xjdk-release=17") } }
    js(IR) { browser() }
    if (System.getenv("APPLE") == "1") {
        // the one framework both iPhone apps link: apps/ios
        listOf(iosArm64(), if (System.getProperty("os.arch") == "x86_64") iosX64() else iosSimulatorArm64()).forEach { t -> t.binaries.framework { baseName = "Screens"; isStatic = true; binaryOption("bundleId", "app.shashwata.screens"); freeCompilerArgs = freeCompilerArgs + "-Xpartial-linkage-loglevel=WARNING" } }
        sourceSets.iosMain.dependencies { implementation("org.jetbrains.compose.ui:ui-backhandler:${libs.versions.compose.get()}") }
    }
    sourceSets {
        commonMain.dependencies { api(project(":apps:shared")); api(compose.runtime); api(compose.foundation); api(compose.material3); api(compose.ui) }
        jvmMain.dependencies { api(compose.desktop.currentOs) }
        // the layout check that the tests of all three apps share
        jvmTest { kotlin.srcDir("src/audit/kotlin"); dependencies { implementation(kotlin("test")); implementation(compose.desktop.uiTestJUnit4) } }
    }
}
tasks.named<ProcessResources>("jvmProcessResources") { from(listOf("src/fonts", "src/fonts-indic")) { into("fonts") }; val v = providers.gradleProperty("app.version").get(); inputs.property("version", v); doLast { destinationDir.resolve("version.txt").writeText(v) } }
tasks.withType<Test>().configureEach { systemProperty("repo.dir", rootProject.projectDir.absolutePath); testLogging { events("failed"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }
