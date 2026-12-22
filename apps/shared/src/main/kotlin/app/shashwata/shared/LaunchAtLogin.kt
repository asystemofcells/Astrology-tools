package app.shashwata.shared

import java.io.File

/**
 * Starts the desktop app when the person signs in. Each system has its own place for that; this writes (or removes) the one file
 * or registry entry and nothing else. [home] is a parameter so tests can use a temporary folder.
 */
object LaunchAtLogin {
    enum class Os { Linux, Mac, Windows; companion object { fun current(): Os { val n = System.getProperty("os.name").lowercase(); return when { "mac" in n -> Mac; "win" in n -> Windows; else -> Linux } } } }

    fun desktopEntry(appName: String, exec: String) = "[Desktop Entry]\nType=Application\nName=$appName\nExec=$exec\nX-GNOME-Autostart-enabled=true\nTerminal=false\n"
    fun launchAgent(label: String, exec: List<String>) = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<plist version=\"1.0\"><dict>\n<key>Label</key><string>$label</string>\n<key>ProgramArguments</key><array>\n")
        exec.forEach { append("<string>${it.replace("&", "&amp;").replace("<", "&lt;")}</string>\n") }
        append("</array>\n<key>RunAtLoad</key><true/>\n</dict></plist>\n")
    }
    /** Windows uses the per-user Run key; this is the command that adds or removes the value. */
    fun windowsCommand(valueName: String, exec: String?): List<String> =
        if (exec != null) listOf("reg", "add", "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run", "/v", valueName, "/t", "REG_SZ", "/d", "\"$exec\"", "/f")
        else listOf("reg", "delete", "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run", "/v", valueName, "/f")

    fun file(os: Os, home: File, id: String): File? = when (os) {
        Os.Linux -> File(home, ".config/autostart/$id.desktop"); Os.Mac -> File(home, "Library/LaunchAgents/$id.plist"); Os.Windows -> null }

    fun set(os: Os, home: File, id: String, appName: String, exec: String, on: Boolean, runCommand: (List<String>) -> Unit = { ProcessBuilder(it).start().waitFor() }) {
        when (os) {
            Os.Windows -> runCommand(windowsCommand(id, if (on) exec else null))
            else -> { val f = file(os, home, id)!!
                if (on) { f.parentFile.mkdirs(); f.writeText(if (os == Os.Linux) desktopEntry(appName, exec) else launchAgent(id, listOf(exec))) } else f.delete() }
        }
    }
    /** On Windows the registry is asked; elsewhere the file is there or it is not. */
    fun isOn(os: Os, home: File, id: String, ask: (List<String>) -> Int = { runCatching { ProcessBuilder(it).redirectErrorStream(true).start().run { inputStream.readBytes(); waitFor() } }.getOrDefault(1) }): Boolean =
        file(os, home, id)?.exists() ?: (ask(listOf("reg", "query", "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Run", "/v", id)) == 0)
}
