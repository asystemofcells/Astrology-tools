package app.shashwata.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** Local-only storage. Nothing here leaves the device. The Android app backs this with its private preferences; the desktop apps with a JSON file. */
interface KeyValueStore { fun get(key: String): String?; fun put(key: String, value: String); fun remove(key: String) }
class MemoryStore : KeyValueStore {
    private val m = LinkedHashMap<String, String>()
    override fun get(key: String) = m[key]; override fun put(key: String, value: String) { m[key] = value }; override fun remove(key: String) { m.remove(key) }
}
class FileStore(private val file: File) : KeyValueStore {
    private val m = LinkedHashMap<String, String>()
    init { if (file.exists()) runCatching { m.putAll(Json.decodeFromString<Map<String, String>>(file.readText())) } }
    private fun save() { file.parentFile?.mkdirs(); file.writeText(Json.encodeToString<Map<String, String>>(m)) }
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
    var placeId: String get() = store.get("place") ?: "delhi"; set(v) = store.put("place", v)
    var dark: Boolean get() = store.get("dark") == "1"; set(v) = store.put("dark", if (v) "1" else "0")
    var ayanamsa: String get() = store.get("ayanamsa") ?: "lahiri"; set(v) = store.put("ayanamsa", v)
    var trueNode: Boolean get() = store.get("trueNode") == "1"; set(v) = store.put("trueNode", if (v) "1" else "0")
    var houseSystem: String get() = store.get("house") ?: "WholeSign"; set(v) = store.put("house", v)
    var chartStyle: String get() = store.get("style") ?: "north"; set(v) = store.put("style", v)
    var reminderLeadMinutes: Int get() = store.get("lead")?.toIntOrNull() ?: 720; set(v) = store.put("lead", v.toString())
    var reminderHour: Int get() = store.get("remindHour")?.toIntOrNull() ?: 7; set(v) = store.put("remindHour", v.toString())
}
