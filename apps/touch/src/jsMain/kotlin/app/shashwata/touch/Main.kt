package app.shashwata.touch

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.window.CanvasBasedWindow
import app.shashwata.shared.*
import app.shashwata.ui.*
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.delay
import org.jetbrains.skiko.wasm.onWasmReady
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.HTMLInputElement
import org.w3c.dom.events.Event
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag
import org.w3c.files.FileReader
import org.w3c.files.get

/** The time zones of the whole world for the date library; the browser part of it knows only UTC by itself. */
@JsModule("@js-joda/timezone") @JsNonModule private external object Zones
@Suppress("unused") private val zones = Zones

/**
 * Both apps on Ubuntu Touch. The phone runs them in its own web engine, inside a click package without any right to the network, so everything
 * (texts, fonts, the drawing library) is in files beside this one: apps/touch/package.py writes them. What the page cannot do itself it asks of the
 * small QML frame around it (qml/Main.qml) in ways any web engine understands: a link that leaves the page, a download, a file field, a new window.
 */
private val lang get() = Lang.of(window.navigator.language.take(2))
private val clock24 get() = js("new Intl.DateTimeFormat(undefined, { hour: 'numeric' }).resolvedOptions().hour12") != true
private fun bytesOf(b: ByteArray): Int8Array = b.asDynamic().unsafeCast<Int8Array>()

private open class TouchHost(override val version: String) : Host {
    override val canRemind get() = false                  // Ubuntu Touch lets an app wake itself only through its own push server
    override val canCall get() = true
    private val framed = window.navigator.userAgent.contains("UbuntuTouchApp")
    /** Inside the package the frame hands the address to the system, which opens WhatsApp's own page or an app that knows it. */
    override fun open(url: String): Boolean { if (framed) window.location.href = url else window.open(url, "_blank"); return true }
    override fun copy(text: String) { val a = document.createElement("textarea").asDynamic(); a.value = text; document.body!!.appendChild(a.unsafeCast<org.w3c.dom.Node>()); a.select(); document.asDynamic().execCommand("copy"); a.remove() }
    override fun share(text: String): Boolean { if (!framed) return false; window.location.href = "shashwata:share?" + percent(text); return true }
    override fun save(name: String, bytes: ByteArray, done: (String?) -> Unit) { val u = URL.createObjectURL(Blob(arrayOf(bytesOf(bytes)), BlobPropertyBag("application/octet-stream")))
        val a = document.createElement("a") as HTMLAnchorElement; a.href = u; a.download = name; document.body!!.appendChild(a); a.click(); a.remove(); window.setTimeout({ URL.revokeObjectURL(u) }, 60_000); if (!framed) done(name) else { finished = done } }
    override fun png(image: ImageBitmap): ByteArray = org.jetbrains.skia.Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG)!!.bytes
    override fun picture(bytes: ByteArray): ImageBitmap? = try { org.jetbrains.skia.Image.makeFromEncoded(bytes).toComposeImageBitmap() } catch (e: Throwable) { null }
    override val canSharePicture get() = framed
    /** The frame knows a picture that is to be shared by the beginning of its name and opens the share list instead of the place to keep it. */
    override fun sharePicture(name: String, png: ByteArray, words: String): Boolean { save("share-$name", png) {}; return true }
    override fun pick(done: (String, ByteArray) -> Unit) { val i = document.createElement("input") as HTMLInputElement; i.type = "file"; i.onchange = { val f = i.files?.get(0); if (f != null) { val r = FileReader(); r.onload = { done(f.name, Int8Array(r.result as ArrayBuffer).unsafeCast<ByteArray>()) }; r.readAsArrayBuffer(f) }; null }; i.click() }
    /** A second window holds the report; the frame turns it into a PDF and asks where to keep it, a browser shows its print window. */
    override val print: ((Report.Doc, ChartLayout.Style) -> Unit) = { doc, style -> val w = window.open("", "_blank"); if (w != null) { w.document.open(); w.document.write(Report.html(doc, style).replace("<head>", "<head><style>${Bundled.text("fonts.css") ?: ""}</style>")); w.document.close(); if (!framed) w.setTimeout({ w.print() }, 600) } }
    companion object { var finished: ((String?) -> Unit)? = null }
}

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val files = window.asDynamic().shashwataFiles; val product = window.asDynamic().shashwataApp as String; val version = window.asDynamic().shashwataVersion as String
    for (k in js("Object").keys(files).unsafeCast<Array<String>>()) Bundled.files[k] = files[k] as String
    // the frame reports here where a saved file went, or null when the person changed their mind
    window.asDynamic().shashwataSaved = { n: String? -> TouchHost.finished?.invoke(n); TouchHost.finished = null }
    onWasmReady {
        val raw = window.asDynamic().shashwataFonts; fun face(f: String) = FontFamily(Font(f, Int8Array(raw[f].unsafeCast<ArrayBuffer>()).unsafeCast<ByteArray>()))
        val faces = Faces(face("newsreader"), face("hanken_grotesk"), mapOf(Lang.Hi to face("noto_sans_devanagari"), Lang.Bn to face("noto_sans_bengali"), Lang.Or to face("noto_sans_oriya")), mapOf(Lang.Hi to face("noto_serif_devanagari"), Lang.Bn to face("noto_serif_bengali"), Lang.Or to face("noto_serif_oriya")))
        document.getElementById("wait")?.remove(); val host = TouchHost(version)
        CanvasBasedWindow(canvasElementId = "screen") {
            // Back: the edge swipe of the phone is the system's, so the page's own Back word and the keyboard's Escape are the ways
            val back = remember { mutableStateListOf<() -> Unit>() }
            DisposableEffect(Unit) { val l: (Event) -> Unit = { e -> if (e.asDynamic().key == "Escape") back.lastOrNull()?.invoke() }; window.addEventListener("keydown", l); onDispose { window.removeEventListener("keydown", l) } }
            CompositionLocalProvider(LocalClock24 provides clock24, LocalBack provides { on, f -> if (on) DisposableEffect(f) { back.add(f); onDispose { back.remove(f) } } }) {
                if (product == "workbench") { val s = remember { val d = BrowserDisk("workbench"); WbState(d, JsonStore(d, "settings.json"), lang) }
                    LaunchedEffect(Unit) { while (true) { s.now = nowMillis(); if (s.vault != null && s.now - s.used > 15 * 60_000L) s.lock(); delay(20_000) } }
                    ShashwataTheme(isDark(s.theme), faces) { WorkbenchApp(s, host, Modifier.fillMaxSize()) }
                } else { val s = remember { MobileState(JsonStore(BrowserDisk("panchang"), "settings.json"), lang) }
                    LaunchedEffect(Unit) { while (true) { s.now = nowMillis(); delay(30_000) } }
                    DisposableEffect(Unit) { val l: (Event) -> Unit = { if (document.asDynamic().hidden == true) s.leaving() else s.returning() }; document.addEventListener("visibilitychange", l); onDispose { document.removeEventListener("visibilitychange", l) } }
                    ShashwataTheme(isDark(s.theme), faces) { MobileApp(s, host, Modifier.fillMaxSize()) } }
            }
        }
    }
}
