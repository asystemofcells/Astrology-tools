package app.shashwata.shared

import java.io.File
import java.nio.channels.FileChannel
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.security.KeyFactory
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

actual object Bundled { actual fun text(path: String): String? = Bundled::class.java.getResourceAsStream("/$path")?.use { it.readBytes().toString(Charsets.UTF_8) } }
actual object PlatformText { actual fun nfkc(s: String): String = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFKC) }
actual object SignatureCheck {
    actual fun verify(publicKeyX509Base64: String, message: ByteArray, signature: ByteArray): Boolean = try {
        val key = KeyFactory.getInstance("Ed25519").generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(publicKeyX509Base64)))
        Signature.getInstance("Ed25519").run { initVerify(key); update(message); verify(signature) }
    } catch (e: Exception) { false }
}
actual object VaultCrypto {
    private val rnd = SecureRandom()
    actual fun random(n: Int) = ByteArray(n).also(rnd::nextBytes)
    actual fun key(passphrase: String, salt: ByteArray, rounds: Int): ByteArray = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(passphrase.toCharArray(), salt, rounds, 256)).encoded
    actual fun seal(key: ByteArray, iv: ByteArray, plain: ByteArray): ByteArray = Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv)); doFinal(plain) }
    actual fun open(key: ByteArray, iv: ByteArray, sealed: ByteArray): ByteArray? = try { Cipher.getInstance("AES/GCM/NoPadding").run { init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv)); doFinal(sealed) } } catch (e: java.security.GeneralSecurityException) { null }
}

/** Writes beside the file, waits until it is on the disk, and then swaps it in, so a crash or a full disk leaves the previous version whole. */
object SafeFile {
    fun write(file: File, bytes: ByteArray) {
        val target = file.absoluteFile; target.parentFile.mkdirs(); val tmp = File(target.parentFile, target.name + ".tmp")
        FileChannel.open(tmp.toPath(), StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING).use { c -> val b = java.nio.ByteBuffer.wrap(bytes); while (b.hasRemaining()) c.write(b); c.force(true) }
        try { Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE) }
        catch (e: AtomicMoveNotSupportedException) { Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING) }
    }
}
/** The app's own folder on a computer or a phone. */
class FolderDisk(private val dir: File) : Disk {
    override fun read(name: String): ByteArray? = File(dir, name).takeIf { it.isFile }?.readBytes()
    override fun write(name: String, bytes: ByteArray) = SafeFile.write(File(dir, name), bytes)
    override fun delete(name: String) { File(dir, name).delete() }
    override fun has(name: String) = File(dir, name).isFile
}
fun FileStore(file: File): JsonStore = JsonStore(FolderDisk(file.absoluteFile.parentFile), file.name)

/**
 * One running copy of a desktop app. The first copy holds a lock in its folder; a second start leaves a note there and ends, and the first
 * brings its window to the front ([wanted]). Without this the older copy, hidden in the tray, would write its old settings over newer ones.
 */
class OneCopy(private val dir: File) {
    private var hold: java.nio.channels.FileLock? = null; private val note = File(dir, "show")
    fun first(): Boolean { dir.mkdirs(); hold = try { java.io.RandomAccessFile(File(dir, "running.lock"), "rw").channel.tryLock() } catch (e: java.nio.channels.OverlappingFileLockException) { null } catch (e: java.io.IOException) { return true }
        if (hold == null) runCatching { note.writeText("1") } else note.delete(); return hold != null }
    /** True once after another start asked for the window. */
    fun wanted(): Boolean = note.exists() && note.delete()
    fun release() { hold?.release(); hold = null }
}
