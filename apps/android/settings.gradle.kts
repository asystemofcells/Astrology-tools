pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "shashwata-android"
include(":app")
// The calculation engine and the shared app logic come from the main build, so the numbers are the same everywhere.
include(":engine", ":shared")
project(":engine").projectDir = file("../../engine")
project(":shared").projectDir = file("../shared")
