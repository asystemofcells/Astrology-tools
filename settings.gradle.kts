pluginManagement { repositories { gradlePluginPortal(); mavenCentral(); google() } }
dependencyResolutionManagement { repositories { mavenCentral(); google() } }
rootProject.name = "astrology-tools"
include(":engine")
// Apps are added as their phases are built: :apps:android, :apps:workbench, :apps:panchang (see STATUS.md)
