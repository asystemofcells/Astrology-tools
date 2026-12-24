import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
kotlin { compilerOptions { jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17 } }
dependencies { implementation(project(":apps:ui")); testImplementation(kotlin("test")); testImplementation(compose.desktop.uiTestJUnit4) }
sourceSets.test { kotlin.srcDir("../ui/src/audit/kotlin") }
tasks.test { systemProperty("repo.dir", rootProject.projectDir.absolutePath); testLogging { events("failed"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }

// the window icon is the same picture the installers use
tasks.processResources { from(rootProject.file("apps/packaging/icons/workbench.png")) { rename { "icon.png" } } }

compose.desktop {
    application {
        mainClass = "app.shashwata.workbench.MainKt"
        nativeDistributions {
            val os = System.getProperty("os.name").lowercase()   // the plugin refuses formats that belong to another system
            when { "mac" in os -> targetFormats(TargetFormat.Dmg); "win" in os -> targetFormats(TargetFormat.Msi); else -> targetFormats(TargetFormat.Deb, TargetFormat.AppImage) }
            // crypto.ec: licence signatures. unsupported: used by the drawing library. accessibility: without it Windows screen readers hear nothing.
            modules("jdk.crypto.ec", "jdk.unsupported", "jdk.accessibility")
            packageName = "ShashwataWorkbench"; packageVersion = property("app.version") as String; description = "Jyotish Workbench: charts, dashas, strengths, matching, muhurta, reports. Works offline."
            vendor = "Shashwata R. Baliga"
            macOS { bundleID = "app.shashwata.workbench"; iconFile.set(rootProject.file("apps/packaging/icons/workbench.icns")) }   // signing: docs/release.md
            windows { menuGroup = "Shashwata"; menu = true; shortcut = true; perUserInstall = true; iconFile.set(rootProject.file("apps/packaging/icons/workbench.ico")); upgradeUuid = "6f1c1c1e-6f5c-4b0e-9a65-1d7b7d7c2a02" }
            linux { menuGroup = "Utility"; shortcut = true; iconFile.set(rootProject.file("apps/packaging/icons/workbench.png")) }
        }
    }
}
