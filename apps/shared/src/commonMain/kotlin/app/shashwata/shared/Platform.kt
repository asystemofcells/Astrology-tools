package app.shashwata.shared

/** What each system does in its own way. JVM covers the desktop apps and Android; iOS covers iPhone and iPad; JS covers Ubuntu Touch. */
expect object Bundled {
    /** A text file that travels with the app ("content/guide.json", "methods/kp.md"), or null when there is none. */
    fun text(path: String): String?
}
expect object PlatformText { fun nfkc(s: String): String }
/** Ed25519 check of a licence file. Only the desktop apps can be licensed with a file; the others answer false. */
expect object SignatureCheck { fun verify(publicKeyX509Base64: String, message: ByteArray, signature: ByteArray): Boolean }
/** The two steps that lock the chart file. Every system writes the same format, so a file moves between them. */
expect object VaultCrypto {
    fun random(n: Int): ByteArray
    /** PBKDF2 with HMAC-SHA-256, 32 bytes. */
    fun key(passphrase: String, salt: ByteArray, rounds: Int): ByteArray
    /** AES-256-GCM, no extra data; the 16-byte tag stands at the end. */
    fun seal(key: ByteArray, iv: ByteArray, plain: ByteArray): ByteArray
    /** Null when the tag does not fit: a wrong key, or a damaged file. */
    fun open(key: ByteArray, iv: ByteArray, sealed: ByteArray): ByteArray?
}

/** A folder of small files that belongs to this app alone. */
interface Disk {
    fun read(name: String): ByteArray?
    /** Whole or not at all: a crash or a full disk leaves the previous version. Throws when it cannot be written. */
    fun write(name: String, bytes: ByteArray)
    fun delete(name: String)
    fun has(name: String): Boolean = read(name) != null
}
class MemoryDisk : Disk { val files = LinkedHashMap<String, ByteArray>()
    override fun read(name: String) = files[name]; override fun write(name: String, bytes: ByteArray) { files[name] = bytes }; override fun delete(name: String) { files.remove(name) } }

fun nowMillis(): Long = kotlinx.datetime.Clock.System.now().toEpochMilliseconds()
@OptIn(kotlin.uuid.ExperimentalUuidApi::class) fun newId(): String = kotlin.uuid.Uuid.random().toString()

private const val SAFE = "-_.~"
/** Percent-encoding for the text of a link. */
fun percent(s: String) = buildString { for (b in s.encodeToByteArray()) { val c = (b.toInt() and 0xff).toChar()
    if (c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in SAFE) append(c) else append('%').append((b.toInt() and 0xff).toString(16).uppercase().padStart(2, '0')) } }
