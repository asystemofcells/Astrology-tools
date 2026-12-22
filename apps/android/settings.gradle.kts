pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositories { google(); mavenCentral() }
    // the engine and shared modules use the main build's version catalog
    versionCatalogs { create("libs") { from(files("../../gradle/libs.versions.toml")) } }
}
rootProject.name = "shashwata-android"
include(":app")
// The calculation engine and the shared app logic come from the main build, so the numbers are the same everywhere.
include(":engine", ":shared")
project(":engine").projectDir = file("../../engine")
project(":shared").projectDir = file("../shared")
