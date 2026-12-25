pluginManagement { repositories { gradlePluginPortal(); mavenCentral(); google() } }
dependencyResolutionManagement {
    repositories { mavenCentral(); google() }
    // The iPhone and iPad targets need newer compilers than the other systems are built and checked with (Xcode 26). Ubuntu Touch needs the older ones:
    // the drawing library of Compose 1.8 and later asks for a newer browser engine than Ubuntu Touch has.
    if (System.getenv("APPLE") == "1") versionCatalogs { create("libs") { version("kotlin", "2.2.21"); version("compose", "1.9.3"); version("kotlinx-datetime", "0.7.1-0.6.x-compat") } }
}
rootProject.name = "astrology-tools"
include(":engine", ":apps:shared", ":apps:ui", ":apps:panchang", ":apps:workbench")
if (System.getenv("APPLE") != "1") include(":apps:touch")       // Ubuntu Touch: only ever built with the older compilers
// :apps:android is a separate build (apps/android) because the Android SDK is not installed here: see STATUS.md
