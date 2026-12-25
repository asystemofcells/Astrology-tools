package app.shashwata.ui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import app.shashwata.shared.*
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.awt.Desktop
import java.awt.FileDialog
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.io.File
import java.net.URI
import java.text.DateFormat
import java.text.SimpleDateFormat

/** One version for every app: gradle.properties holds it and the build writes it into this file. */
val VERSION: String by lazy { DesktopHost::class.java.getResourceAsStream("/version.txt")?.use { it.readBytes().decodeToString().trim() } ?: "dev" }

/** What Windows, macOS and Linux do for the shared screens: the system's own file windows, the clipboard, and the browser for the one outward link. */
open class DesktopHost : Host {
    override val version get() = VERSION
    override fun open(url: String): Boolean = try { if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) { Desktop.getDesktop().browse(URI(url)); true } else ProcessBuilder("xdg-open", url).start().let { true } } catch (e: Exception) { false }
    override fun copy(text: String) = Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    protected fun ask(name: String?): File? { val f = FileDialog(null as java.awt.Frame?, "", if (name != null) FileDialog.SAVE else FileDialog.LOAD).apply { if (name != null) file = name; isVisible = true }; return f.file?.let { File(f.directory, it) } }
    override fun save(name: String, bytes: ByteArray, done: (String?) -> Unit) { val f = ask(name) ?: return done(null); SafeFile.write(f, bytes); done(f.path) }
    override fun png(image: ImageBitmap): ByteArray = Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(EncodedImageFormat.PNG)!!.bytes
    override fun picture(bytes: ByteArray): ImageBitmap? = runCatching { Image.makeFromEncoded(bytes).toComposeImageBitmap() }.getOrNull()
    override val copyPicture: ((ByteArray) -> Unit)? = { b -> val img = javax.imageio.ImageIO.read(b.inputStream()); Toolkit.getDefaultToolkit().systemClipboard.setContents(object : Transferable {
        override fun getTransferDataFlavors() = arrayOf(DataFlavor.imageFlavor); override fun isDataFlavorSupported(f: DataFlavor) = f == DataFlavor.imageFlavor
        override fun getTransferData(f: DataFlavor): Any = if (f == DataFlavor.imageFlavor) img else throw UnsupportedFlavorException(f) }, null) }
    override fun pick(done: (String, ByteArray) -> Unit) { ask(null)?.let { f -> if (f.length() < 50_000_000) done(f.name, f.readBytes()) } }
    companion object {
        /** The system's own habit: 14:05 or 2:05 PM. */
        val clock24: Boolean by lazy { (DateFormat.getTimeInstance(DateFormat.SHORT) as? SimpleDateFormat)?.toPattern()?.contains('H') ?: true }
        fun systemLang() = Lang.of(java.util.Locale.getDefault().language)
        fun home(name: String) = File(System.getProperty("user.home"), name)
    }
}
