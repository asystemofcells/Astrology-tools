@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
package app.shashwata.shared

import kotlinx.cinterop.*
import platform.Foundation.*
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault
import platform.posix.memcpy

fun NSData.toBytes(): ByteArray { val n = length.toInt(); val out = ByteArray(n); if (n > 0) out.usePinned { memcpy(it.addressOf(0), bytes, length) }; return out }
fun ByteArray.toData(): NSData = if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }

/** Content and method pages are copied into the app's bundle as folders with the names they have here. */
actual object Bundled { actual fun text(path: String): String? = bytes(path)?.decodeToString()
    fun bytes(path: String): ByteArray? = NSFileManager.defaultManager.contentsAtPath(NSBundle.mainBundle.bundlePath + "/" + path)?.toBytes() }
actual object PlatformText { actual fun nfkc(s: String): String = NSString.create(string = s).precomposedStringWithCompatibilityMapping }
actual object SignatureCheck { actual fun verify(publicKeyX509Base64: String, message: ByteArray, signature: ByteArray): Boolean = false }
actual object VaultCrypto {
    actual fun random(n: Int): ByteArray { val b = ByteArray(n); if (n > 0) b.usePinned { check(SecRandomCopyBytes(kSecRandomDefault, n.toULong(), it.addressOf(0)) == errSecSuccess) { "no random numbers" } }; return b }
    actual fun key(passphrase: String, salt: ByteArray, rounds: Int) = SoftCrypto.pbkdf2(passphrase.encodeToByteArray(), salt, rounds)
    actual fun seal(key: ByteArray, iv: ByteArray, plain: ByteArray) = SoftCrypto.seal(key, iv, plain)
    actual fun open(key: ByteArray, iv: ByteArray, sealed: ByteArray): ByteArray? = SoftCrypto.open(key, iv, sealed)
}
/** A folder inside the app's own space. */
class FolderDisk(private val dir: String) : Disk {
    private fun path(name: String) = "$dir/$name"
    override fun read(name: String): ByteArray? = NSFileManager.defaultManager.contentsAtPath(path(name))?.toBytes()
    override fun write(name: String, bytes: ByteArray) { NSFileManager.defaultManager.createDirectoryAtPath(dir, true, null, null)
        if (!bytes.toData().writeToFile(path(name), true)) throw IllegalStateException("could not write $name") }
    override fun delete(name: String) { NSFileManager.defaultManager.removeItemAtPath(path(name), null) }
    override fun has(name: String) = NSFileManager.defaultManager.fileExistsAtPath(path(name))
}
