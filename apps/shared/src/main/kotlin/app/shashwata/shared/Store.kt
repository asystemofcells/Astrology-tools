package app.shashwata.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Local-only storage. Nothing here leaves the device. The Android app backs this with its private preferences; the desktop apps with a JSON file. */
interface KeyValueStore { fun get(key: String): String?; fun put(key: String, value: String); fun remove(key: String) }
class MemoryStore : KeyValueStore {
    private val m = LinkedHashMap<String, String>()
    override fun get(key: String) = m[key]; override fun put(key: String, value: String) { m[key] = value }; override fun remove(key: String) { m.remove(key) }
}
/** Writes beside the file and then swaps it in, so a crash or a full disk leaves the previous version whole. */
object SafeFile {
    fun write(file: File, bytes: ByteArray) {
        val target = file.absoluteFile; target.parentFile.mkdirs(); val tmp = File(target.parentFile, target.name + ".tmp"); tmp.writeBytes(bytes)
        try { Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE) }
        catch (e: AtomicMoveNotSupportedException) { Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }
}
class FileStore(private val file: File) : KeyValueStore {
    private val m = LinkedHashMap<String, String>()
    init { if (file.exists()) runCatching { m.putAll(Json.decodeFromString<Map<String, String>>(file.readText())) } }
    private fun save() = SafeFile.write(file, Json.encodeToString<Map<String, String>>(m).toByteArray(Charsets.UTF_8))
    override fun get(key: String) = m[key]
    override fun put(key: String, value: String) { m[key] = value; save() }
    override fun remove(key: String) { m.remove(key); save() }
}

/** Checklist ticks are kept per observance and per date, so each year starts clean. */
class Checklists(private val store: KeyValueStore) {
    private fun k(id: String, date: String) = "tick/$id/$date"
    fun ticked(id: String, date: String): Set<Int> = store.get(k(id, date))?.split(',')?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
    fun set(id: String, date: String, index: Int, on: Boolean) {
        val s = ticked(id, date).toMutableSet(); if (on) s += index else s -= index
        if (s.isEmpty()) store.remove(k(id, date)) else store.put(k(id, date), s.sorted().joinToString(","))
    }
}

@Serializable data class Person(val id: String, val name: String, val kind: String /* birth | death */, val y: Int, val m: Int, val d: Int, val hh: Int, val mm: Int, val placeId: String, val remind: Boolean = true)
class People(private val store: KeyValueStore) {
    fun all(): List<Person> = store.get("people")?.let { runCatching { Json.decodeFromString<List<Person>>(it) }.getOrNull() } ?: emptyList()
    fun save(list: List<Person>) = store.put("people", Json.encodeToString(list))
    fun add(p: Person) = save(all().filter { it.id != p.id } + p)
    fun remove(id: String) = save(all().filter { it.id != id })
}
class Settings(private val store: KeyValueStore) {
    var lang: Lang get() = Lang.of(store.get("lang") ?: "en"); set(v) = store.put("lang", v.code)
    var placeId: String get() = store.get("place") ?: Content.DEFAULT_CITY; set(v) = store.put("place", v)
    /** "system", "light" or "dark". */
    var theme: String get() = store.get("theme") ?: "system"; set(v) = store.put("theme", v)
    /** False until the person has seen the first screen, where language and place are chosen. */
    var setupDone: Boolean get() = store.get("setup") == "1"; set(v) = store.put("setup", if (v) "1" else "0")
    /** Morning reminders for festivals and monthly vratas. Off until the person turns them on. People have their own switch. */
    var remindObservances: Boolean get() = store.get("remindObs") == "1"; set(v) = store.put("remindObs", if (v) "1" else "0")
    var ayanamsa: String get() = store.get("ayanamsa") ?: "lahiri"; set(v) = store.put("ayanamsa", v)
    var trueNode: Boolean get() = store.get("trueNode") == "1"; set(v) = store.put("trueNode", if (v) "1" else "0")
    var houseSystem: String get() = store.get("house") ?: "WholeSign"; set(v) = store.put("house", v)
    var chartStyle: String get() = store.get("style") ?: "north"; set(v) = store.put("style", v)
    var reminderHour: Int get() = store.get("remindHour")?.toIntOrNull() ?: 7; set(v) = store.put("remindHour", v.toString())
}
