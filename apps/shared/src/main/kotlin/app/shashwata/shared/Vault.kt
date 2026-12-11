package app.shashwata.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** A saved chart. This is also the documented import/export record: see docs/methods/chart-format.md. */
@Serializable data class ChartRecord(
    val id: String, val name: String, val y: Int, val m: Int, val d: Int, val hh: Int, val mm: Int, val ss: Int = 0,
    val placeName: String, val lat: Double, val lon: Double, val tz: String, val notes: String = "", val group: String = "",
)
@Serializable data class ChartFile(val format: String = FORMAT, val version: Int = 1, val charts: List<ChartRecord>) { companion object { const val FORMAT = "shashwata-charts" } }

object ChartFormat {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
    fun export(charts: List<ChartRecord>): String = json.encodeToString(ChartFile(charts = charts))
    /** Throws IllegalArgumentException with a message a person can read. */
    fun import(text: String): List<ChartRecord> {
        val f = try { json.decodeFromString<ChartFile>(text) } catch (e: Exception) { throw IllegalArgumentException("This file is not a chart file.") }
        require(f.format == ChartFile.FORMAT) { "This file is not a chart file." }
        require(f.version == 1) { "This chart file is from a newer version (${f.version})." }
        f.charts.forEach { c ->
            require(c.m in 1..12 && c.d in 1..31 && c.hh in 0..23 && c.mm in 0..59 && c.ss in 0..59) { "Chart \"${c.name}\" has an impossible date or time." }
            require(c.lat in -90.0..90.0 && c.lon in -180.0..180.0) { "Chart \"${c.name}\" has an impossible place." }
        }
        return f.charts
    }
}

/** Where charts are kept. The SQLCipher-backed implementation is a recorded gap (STATUS.md); this interface is what the screens use. */
interface ChartStore { fun list(): List<ChartRecord>; fun put(c: ChartRecord); fun delete(id: String) }

/**
 * Charts encrypted at rest with a passphrase: PBKDF2-HMAC-SHA256 (210 000 rounds) derives an AES-256 key, AES-GCM seals the JSON.
 * File layout: "SHV1" | salt(16) | iv(12) | ciphertext+tag. A wrong passphrase fails the tag check and is reported as such.
 */
class EncryptedVault(private val file: java.io.File, private val passphrase: CharArray) : ChartStore {
    private val rnd = SecureRandom()
    private fun key(salt: ByteArray) = SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(passphrase, salt, 210_000, 256)).encoded, "AES")
    private var cache: MutableList<ChartRecord>? = null
    class WrongPassphrase : Exception("Wrong passphrase, or the file is damaged.")

    private fun load(): MutableList<ChartRecord> {
        cache?.let { return it }
        val list = if (!file.exists()) mutableListOf() else {
            val b = file.readBytes()
            if (b.size < 4 + 16 + 12 + 16 || String(b, 0, 4, Charsets.US_ASCII) != "SHV1") throw WrongPassphrase()
            val salt = b.copyOfRange(4, 20); val iv = b.copyOfRange(20, 32)
            val plain = try { Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.DECRYPT_MODE, key(salt), GCMParameterSpec(128, iv)); doFinal(b, 32, b.size - 32) } } catch (e: Exception) { throw WrongPassphrase() }
            ChartFormat.import(String(plain, Charsets.UTF_8)).toMutableList()
        }
        cache = list; return list
    }
    private fun save() {
        val salt = ByteArray(16).also(rnd::nextBytes); val iv = ByteArray(12).also(rnd::nextBytes)
        val ct = Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.ENCRYPT_MODE, key(salt), GCMParameterSpec(128, iv)); doFinal(ChartFormat.export(load()).toByteArray(Charsets.UTF_8)) }
        file.parentFile?.mkdirs(); file.writeBytes("SHV1".toByteArray(Charsets.US_ASCII) + salt + iv + ct)
    }
    override fun list(): List<ChartRecord> = load().toList()
    override fun put(c: ChartRecord) { val l = load(); l.removeAll { it.id == c.id }; l += c; save() }
    override fun delete(id: String) { load().removeAll { it.id == id }; save() }
    /** Opens the file to prove the passphrase is right, without changing it. */
    fun unlock() { load() }
}
