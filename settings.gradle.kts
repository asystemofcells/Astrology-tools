pluginManagement { repositories { gradlePluginPortal(); mavenCentral(); google() } }
dependencyResolutionManagement { repositories { mavenCentral(); google() } }
rootProject.name = "astrology-tools"
include(":engine", ":apps:shared", ":apps:ui", ":apps:panchang", ":apps:workbench")
// :apps:android is a separate build (apps/android) because the Android SDK is not installed here: see STATUS.md
