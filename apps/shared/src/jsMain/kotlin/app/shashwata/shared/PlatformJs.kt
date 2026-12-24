package app.shashwata.shared

import org.khronos.webgl.Uint8Array
import org.khronos.webgl.get

/** The page loads every bundled file into [files] before the first screen, because a browser cannot read one at once. */
actual object Bundled { val files = HashMap<String, String>(); actual fun text(path: String): String? = files[path] }
actual object PlatformText { actual fun nfkc(s: String): String = s.asDynamic().normalize("NFKC") as String }
actual object SignatureCheck { actual fun verify(publicKeyX509Base64: String, message: ByteArray, signature: ByteArray): Boolean = false }
actual object VaultCrypto {
    actual fun random(n: Int): ByteArray { val a = Uint8Array(n); js("globalThis").crypto.getRandomValues(a); return ByteArray(n) { a[it] } }
    actual fun key(passphrase: String, salt: ByteArray, rounds: Int) = SoftCrypto.pbkdf2(passphrase.encodeToByteArray(), salt, rounds)
    actual fun seal(key: ByteArray, iv: ByteArray, plain: ByteArray) = SoftCrypto.seal(key, iv, plain)
    actual fun open(key: ByteArray, iv: ByteArray, sealed: ByteArray): ByteArray? = SoftCrypto.open(key, iv, sealed)
}
/** The app's own corner of the web view's storage. Bytes are kept as Base64, because it stores text only. */
@OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
class BrowserDisk(private val prefix: String) : Disk { private val ls get() = kotlinx.browser.localStorage
    override fun read(name: String): ByteArray? = ls.getItem("$prefix/$name")?.let { kotlin.io.encoding.Base64.decode(it) }
    override fun write(name: String, bytes: ByteArray) { ls.setItem("$prefix/$name", kotlin.io.encoding.Base64.encode(bytes)) }
    override fun delete(name: String) { ls.removeItem("$prefix/$name") } }
