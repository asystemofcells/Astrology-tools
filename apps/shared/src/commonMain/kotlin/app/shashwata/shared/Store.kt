package app.shashwata.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Reads what an older or a newer version of the app wrote: unknown fields are skipped, missing ones take their default. */
internal val Lenient = Json { ignoreUnknownKeys = true; coerceInputValues = true }

/** Local-only storage. Nothing here leaves the device. The Android app backs this with its private preferences; the others with a JSON file. */
interface KeyValueStore { fun get(key: String): String?; fun put(key: String, value: String); fun remove(key: String) }
class MemoryStore : KeyValueStore {
    private val m = LinkedHashMap<String, String>()
    override fun get(key: String) = m[key]; override fun put(key: String, value: String) { m[key] = value }; override fun remove(key: String) { m.remove(key) }
}
/**
 * Settings and people in one small JSON file. A file that cannot be read is never written over: it is set aside under another name, the
 * last good copy is used, and [damaged] tells the screen so. The good copy is renewed whenever the file has been read whole.
 */
class JsonStore(private val disk: Disk, private val name: String) : KeyValueStore {
    private val m = LinkedHashMap<String, String>()
    /** The name the unreadable file was given, or null when all is well. */
    var damaged: String? = null; private set
    init {
        val raw = disk.read(name); val good = raw?.let(::parse)
        if (good != null) { m.putAll(good); runCatching { disk.write("$name.bak", raw) } }
        else { if (raw != null) { val aside = "$name.damaged-${nowMillis()}"; runCatching { disk.write(aside, raw) }; damaged = aside }
            disk.read("$name.bak")?.let(::parse)?.let { m.putAll(it); if (damaged == null) damaged = "$name.bak" } }
    }
    private fun parse(b: ByteArray): Map<String, String>? = runCatching { Json.decodeFromString<Map<String, String>>(b.decodeToString()) }.getOrNull()
    private fun save() = disk.write(name, Json.encodeToString<Map<String, String>>(m).encodeToByteArray())
    override fun get(key: String) = m[key]
    override fun put(key: String, value: String) { if (m[key] == value) return; val old = m.put(key, value); try { save() } catch (e: Exception) { if (old == null) m.remove(key) else m[key] = old; throw e } }
    override fun remove(key: String) { if (m.remove(key) != null) save() }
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

/**
 * Someone whose tithi comes round each year. Known by a date ([y], [m], [d], and the time when the family has it) or, when [tithi] is above
 * 0, by the lunar month ([month], 0 = Chaitra, counted from new moon to new moon) and the tithi (1..30) alone. [placeId] is where it happened; the yearly
 * day itself is worked out where the family lives.
 */
@Serializable data class Person(val id: String, val name: String, val kind: String /* birth | death */, val y: Int, val m: Int, val d: Int, val hh: Int, val mm: Int, val placeId: String, val remind: Boolean = true,
    val noTime: Boolean = false, val month: Int = -1, val tithi: Int = 0) {
    val byTithi get() = tithi in 1..30 && month in 0..11
    val byDate get() = y > 0
}
class People(private val store: KeyValueStore) {
    /** An unreadable list is kept under another key before anything can be written over it. */
    fun all(): List<Person> { val raw = store.get("people") ?: return emptyList()
        return try { Lenient.decodeFromString<List<Person>>(raw) } catch (e: Exception) { if (store.get("people.damaged") == null) store.put("people.damaged", raw); emptyList() } }
    fun save(list: List<Person>) = store.put("people", Json.encodeToString(list))
    fun add(p: Person) { val l = all(); save(if (l.any { it.id == p.id }) l.map { if (it.id == p.id) p else it } else l + p) }
    fun remove(id: String) = save(all().filter { it.id != id })

    /** The copy a person can keep or carry to another phone: a plain JSON file. */
    fun export(): String = pretty.encodeToString(PeopleFile(people = all()))
    /** Adds what the file holds; someone already here (same id) is replaced. Returns how many there were. Throws [Readable] when it is not such a file. */
    fun import(text: String): Int {
        val f = try { Lenient.decodeFromString<PeopleFile>(text) } catch (e: Exception) { throw Readable("not_people_file") }
        if (f.format != PeopleFile.FORMAT) throw Readable("not_people_file")
        val good = f.people.filter { it.name.isNotBlank() && (it.byTithi || validDate(it.y, it.m, it.d)) }; val ids = good.map { it.id }.toSet()
        save(all().filter { it.id !in ids } + good); return good.size
    }
    private companion object { val pretty = Json { prettyPrint = true; encodeDefaults = true } }
}
@Serializable data class PeopleFile(val format: String = "", val version: Int = 1, val people: List<Person> = emptyList()) { companion object { const val FORMAT = "shashwata-people" }
    constructor(people: List<Person>) : this(FORMAT, 1, people) }

/** A fault a person can be told about in their own language: [key] is an interface string, [n] fills its {n}. */
class Readable(val key: String, val n: String = "") : IllegalArgumentException(key) { fun text(l: Lang) = Content.ui(key, l).replace("{n}", n) }

/** True when the day exists in the calendar and lies in the years the engine is checked for. */
fun validDate(y: Int, m: Int, d: Int): Boolean = y in 1800..2100 && try { kotlinx.datetime.LocalDate(y, m, d); true } catch (e: IllegalArgumentException) { false }

class Settings(private val store: KeyValueStore) {
    private fun flag(key: String, default: Boolean) = store.get(key)?.let { it == "1" } ?: default
    private fun set(key: String, on: Boolean) = store.put(key, if (on) "1" else "0")
    var lang: Lang get() = Lang.of(store.get("lang") ?: "en"); set(v) = store.put("lang", v.code)
    var placeId: String get() = store.get("place") ?: Content.DEFAULT_CITY; set(v) = store.put("place", v)
    /** "system", "light" or "dark". */
    var theme: String get() = store.get("theme") ?: "system"; set(v) = store.put("theme", v)
    /** False until the person has seen the first screen, where language and place are chosen. */
    var setupDone: Boolean get() = flag("setup", false); set(v) = set("setup", v)
    /** Reminders for festivals. Off until the person turns them on; people have their own switch. The three below follow it until they are set. */
    var remindObservances: Boolean get() = flag("remindObs", false); set(v) = set("remindObs", v)
    var remindEkadashi: Boolean get() = flag("remindEkadashi", remindObservances); set(v) = set("remindEkadashi", v)
    /** Purnima, Amavasya, Pradosh, Chaturthi and the monthly Shivaratri. */
    var remindVrata: Boolean get() = flag("remindVrata", false); set(v) = set("remindVrata", v)
    /** Sankranti, Pitru Paksha and eclipses. */
    var remindOther: Boolean get() = flag("remindOther", remindObservances); set(v) = set("remindOther", v)
    /** "eve": seven the evening before; "day": in the morning at [reminderHour]; "both". */
    var remindWhen: String get() = store.get("remindWhen") ?: "both"; set(v) = store.put("remindWhen", v)
    var reminderHour: Int get() = store.get("remindHour")?.toIntOrNull() ?: 7; set(v) = store.put("remindHour", v.toString())
    /** How lunar months are named: "purnimanta" (they end at the full moon, as in the north) or "amanta" (at the new moon). */
    var months: String get() = store.get("months") ?: "purnimanta"; set(v) = store.put("months", v)
    var ayanamsa: String get() = store.get("ayanamsa") ?: "lahiri"; set(v) = store.put("ayanamsa", v)
    var trueNode: Boolean get() = flag("trueNode", false); set(v) = set("trueNode", v)
    var houseSystem: String get() = store.get("house") ?: "WholeSign"; set(v) = store.put("house", v)
    var chartStyle: String get() = store.get("style") ?: "north"; set(v) = store.put("style", v)
    /** What the Workbench prints on a report: the astrologer who made it. Empty until they fill it in. */
    var reportName: String get() = store.get("reportName") ?: ""; set(v) = store.put("reportName", v)
    var reportContact: String get() = store.get("reportContact") ?: ""; set(v) = store.put("reportContact", v)
    var lastBackup: Long get() = store.get("lastBackup")?.toLongOrNull() ?: 0L; set(v) = store.put("lastBackup", v.toString())
}
