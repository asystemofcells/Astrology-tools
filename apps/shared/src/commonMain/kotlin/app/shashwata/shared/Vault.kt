package app.shashwata.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * A saved chart. This is also the documented import/export record: see docs/methods/chart-format.md. [time] says how sure the birth time
 * is: "exact", "about" (give or take [give] minutes) or "unknown"; then [hh] and [mm] are noon and nothing that hangs on them is shown.
 */
@Serializable data class ChartRecord(
    val id: String, val name: String, val y: Int, val m: Int, val d: Int, val hh: Int, val mm: Int, val ss: Int = 0,
    val placeName: String, val lat: Double, val lon: Double, val tz: String, val notes: String = "", val group: String = "",
    val time: String = "exact", val give: Int = 0, val opened: Long = 0,
) { val timeKnown get() = time != "unknown" }
@Serializable data class ChartFile(val format: String = FORMAT, val version: Int = 1, val charts: List<ChartRecord>) { companion object { const val FORMAT = "shashwata-charts" } }

object ChartFormat {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
    fun export(charts: List<ChartRecord>): String = json.encodeToString(ChartFile(charts = charts))
    /** The places the calculations hold for: the Sun has to rise and set on the day, which it may not do beyond 66 degrees. */
    fun validPlace(lat: Double, lon: Double) = lat in -66.0..66.0 && lon in -180.0..180.0
    fun validZone(tz: String) = try { kotlinx.datetime.TimeZone.of(tz); true } catch (e: IllegalArgumentException) { false }
    /** Throws [Readable], a message a person can read. Every chart it lets through can be calculated. */
    fun import(text: String): List<ChartRecord> {
        val f = try { json.decodeFromString<ChartFile>(text) } catch (e: Exception) { throw Readable("not_chart_file") }
        if (f.format != ChartFile.FORMAT) throw Readable("not_chart_file")
        if (f.version != 1) throw Readable("newer_chart_file", f.version.toString())
        f.charts.forEach { c ->
            if (!validDate(c.y, c.m, c.d) || c.hh !in 0..23 || c.mm !in 0..59 || c.ss !in 0..59) throw Readable("chart_bad_date", c.name)
            if (!validPlace(c.lat, c.lon) || !validZone(c.tz)) throw Readable("chart_bad_place", c.name)
        }
        return f.charts
    }
}

/** Where charts are kept. The screens know only this. */
interface ChartStore { fun list(): List<ChartRecord>; fun put(c: ChartRecord); fun putAll(cs: List<ChartRecord>); fun delete(id: String) }

/**
 * Charts encrypted at rest with a passphrase: PBKDF2-HMAC-SHA256 (210 000 rounds) derives an AES-256 key, AES-GCM seals the JSON.
 * File layout: "SHV1" | salt(16) | iv(12) | ciphertext+tag. A wrong passphrase fails the tag check and is reported as such. The key is
 * worked out once per opening; every save has a fresh iv. The version before the last save is kept beside the file as ".bak".
 */
class EncryptedVault(private val disk: Disk, private val name: String, private var passphrase: String) : ChartStore {
    private var cache: List<ChartRecord>? = null; private var salt = ByteArray(0); private var key = ByteArray(0)
    class WrongPassphrase : Exception("Wrong passphrase, or the file is damaged.")

    private fun load(): List<ChartRecord> { cache?.let { return it }; val b = disk.read(name)
        val list = if (b == null) { salt = VaultCrypto.random(16); key = VaultCrypto.key(passphrase, salt, ROUNDS); emptyList() } else {
            if (b.size < 4 + 16 + 12 + 16 || b.copyOfRange(0, 4).decodeToString() != MARK) throw WrongPassphrase()
            salt = b.copyOfRange(4, 20); key = VaultCrypto.key(passphrase, salt, ROUNDS)
            ChartFormat.import((VaultCrypto.open(key, b.copyOfRange(20, 32), b.copyOfRange(32, b.size)) ?: throw WrongPassphrase()).decodeToString())
        }
        cache = list; return list }
    private fun sealed(list: List<ChartRecord>): ByteArray { val iv = VaultCrypto.random(12); return MARK.encodeToByteArray() + salt + iv + VaultCrypto.seal(key, iv, ChartFormat.export(list).encodeToByteArray()) }
    /** The file first, the list after: when the disk refuses, the screen goes on showing what is really saved, and the error reaches it. */
    private fun save(list: List<ChartRecord>) { val before = disk.read(name); if (before != null) runCatching { disk.write("$name.bak", before) }; disk.write(name, sealed(list)); cache = list }
    override fun list(): List<ChartRecord> = load()
    override fun put(c: ChartRecord) = putAll(listOf(c))
    override fun putAll(cs: List<ChartRecord>) { val ids = cs.map { it.id }.toSet(); save(load().filter { it.id !in ids } + cs) }
    override fun delete(id: String) = save(load().filter { it.id != id })
    /** Opens the file to prove the passphrase is right, without changing it. */
    fun unlock() { load() }
    /** The copy beside the file is locked with the new one too, so that the old password opens nothing any more. */
    fun changePassphrase(new: String) { val l = load(); passphrase = new; salt = VaultCrypto.random(16); key = VaultCrypto.key(new, salt, ROUNDS); disk.write(name, sealed(l)); runCatching { disk.write("$name.bak", sealed(l)) }; cache = l }
    /** The same encrypted file, for keeping elsewhere. */
    fun backup(): ByteArray = sealed(load())
    /** What came of bringing charts in: [added] were new, [same] were here already, [both] were here in another version. */
    data class Merged(val added: Int, val same: Int, val both: Int)
    /** Brings the charts of a backup that was locked with [pass] in beside those that are here. */
    fun restore(file: ByteArray, pass: String, mark: String): Merged { val d = MemoryDisk().also { it.write("b", file) }; return merge(EncryptedVault(d, "b", pass).list(), mark) }
    /** Nothing that is here is ever replaced or changed. A chart that differs from the one here comes in as a second one, its name followed by [mark]. */
    fun merge(cs: List<ChartRecord>, mark: String): Merged { val here = load().toMutableList(); val new = ArrayList<ChartRecord>(); var same = 0; var both = 0; fun bare(c: ChartRecord) = c.copy(id = "", opened = 0, name = c.name.removeSuffix(" $mark"))
        for (c in cs) { val twin = here.any { it.id == c.id }; if (here.any { bare(it) == bare(c) }) { same++; continue }; val n = if (twin) { both++; c.copy(id = newId(), name = "${c.name} $mark") } else c; here += n; new += n }
        if (new.isNotEmpty()) save(here); return Merged(new.size - both, same, both) }
    companion object { const val ROUNDS = 210_000; const val MARK = "SHV1"; fun isBackup(b: ByteArray) = b.size > 48 && b.copyOfRange(0, 4).decodeToString() == MARK }
}
