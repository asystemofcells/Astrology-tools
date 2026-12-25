package app.shashwata.device

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import android.text.format.DateFormat
import android.webkit.WebView
import android.webkit.WebViewClient
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.FileProvider
import app.shashwata.shared.*
import app.shashwata.ui.*

/** SharedPreferences-backed store, private to the app. Never backed up, never sent anywhere (see data_extraction_rules.xml). */
class AndroidStore(c: Context) : KeyValueStore {
    private val p = c.getSharedPreferences("shashwata", Context.MODE_PRIVATE)
    override fun get(key: String): String? = p.getString(key, null)
    override fun put(key: String, value: String) { p.edit().putString(key, value).apply() }
    override fun remove(key: String) { p.edit().remove(key).apply() }
}
fun phoneLang(c: Context) = Lang.of(c.resources.configuration.locales[0].language)

/**
 * What an Android phone or tablet does for the shared screens, the same for both apps: system bars, Back, the 12 or 24 hour clock, WhatsApp and the
 * dialler, the share sheet, the system's own file windows and its print window. None of it needs a permission.
 */
abstract class AppActivity : ComponentActivity(), Host {
    abstract val lang: Lang
    override val version: String by lazy { packageManager.getPackageInfo(packageName, 0).versionName ?: "" }
    override val canCall by lazy { Intent(Intent.ACTION_DIAL).resolveActivity(packageManager) != null }
    protected fun start(i: Intent): Boolean = try { startActivity(i); true } catch (e: ActivityNotFoundException) { false } catch (e: SecurityException) { false }
    /** The WhatsApp address goes to one of its two apps by name; without them the screen gives the number itself, instead of a web page that asks to install something. */
    override fun open(url: String): Boolean = if (url.startsWith("https://wa.me/")) listOf("com.whatsapp", "com.whatsapp.w4b").any { start(Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(it)) }
        else start(if (url.startsWith("tel:")) Intent(Intent.ACTION_DIAL, Uri.parse(url)) else Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    override fun copy(text: String) { getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("", text)) }
    override fun share(text: String): Boolean = start(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))

    private var toSave: Pair<ByteArray, (String?) -> Unit>? = null; private var toPick: ((String, ByteArray) -> Unit)? = null
    private fun nameOf(u: Uri) = runCatching { contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } }.getOrNull() ?: ""
    private val creating = registerForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { u -> val job = toSave; toSave = null
        if (u == null) job?.second?.invoke(null)
        else try { val out = contentResolver.openOutputStream(u, "wt") ?: throw java.io.IOException("no file"); out.use { it.write(job!!.first) }; job!!.second(nameOf(u)) }
        catch (e: Exception) { runCatching { DocumentsContract.deleteDocument(contentResolver, u) }; say("save_failed") } }                // never leave an empty file that looks like a backup
    private val opening = registerForActivityResult(ActivityResultContracts.OpenDocument()) { u -> val then = toPick; toPick = null
        if (u != null && then != null) try { then(nameOf(u), contentResolver.openInputStream(u)!!.use { it.readBytes() }) } catch (e: Exception) { say("save_failed") } }
    override fun save(name: String, bytes: ByteArray, done: (String?) -> Unit) { toSave = bytes to done; try { creating.launch(name) } catch (e: ActivityNotFoundException) { toSave = null; say("save_failed") } }
    override fun pick(done: (String, ByteArray) -> Unit) { toPick = done; try { opening.launch(arrayOf("*/*")) } catch (e: ActivityNotFoundException) { toPick = null; say("save_failed") } }
    override fun png(image: ImageBitmap): ByteArray = java.io.ByteArrayOutputStream().also { image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    /** Read no larger than a card needs, and turned the way the camera noted. */
    override fun picture(bytes: ByteArray): ImageBitmap? { val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o); if (o.outWidth < 1) return null
        o.inJustDecodeBounds = false; o.inSampleSize = Integer.highestOneBit((maxOf(o.outWidth, o.outHeight) / 1600).coerceAtLeast(1)); val b = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o) ?: return null
        val turn = runCatching { when (ExifInterface(bytes.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) { ExifInterface.ORIENTATION_ROTATE_90 -> 90f; ExifInterface.ORIENTATION_ROTATE_180 -> 180f; ExifInterface.ORIENTATION_ROTATE_270 -> 270f; else -> 0f } }.getOrDefault(0f)
        return (if (turn == 0f) b else Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(turn) }, true)).asImageBitmap() }
    override val canSharePicture get() = true
    /** The picture lies in this app's cache; the app the person chooses may read that one file. */
    override val sharesWords = true
    override fun sharePicture(name: String, png: ByteArray, words: String): Boolean = try { val d = java.io.File(cacheDir, "greetings").apply { deleteRecursively(); mkdirs() }; val f = java.io.File(d, name).apply { writeBytes(png) }; val u = FileProvider.getUriForFile(this, "$packageName.files", f)
        start(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, u).apply { if (words.isNotBlank()) putExtra(Intent.EXTRA_TEXT, words) }.apply { clipData = ClipData.newRawUri(null, u) }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null)) } catch (e: java.io.IOException) { false }
    /** Straight in among the person's pictures from Android 10 on, which needs no permission; before that they choose the place. */
    override fun savePicture(name: String, png: ByteArray, done: (String?) -> Unit) { if (Build.VERSION.SDK_INT < 29) return save(name, png, done)
        val u = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, name); put(MediaStore.Images.Media.MIME_TYPE, "image/png") }) ?: return save(name, png, done)
        try { contentResolver.openOutputStream(u)!!.use { it.write(png) }; done("") } catch (e: Exception) { runCatching { contentResolver.delete(u, null, null) }; say("save_failed") } }
    override fun pickPicture(done: (String, ByteArray) -> Unit) { toPick = done; try { opening.launch(arrayOf("image/*")) } catch (e: ActivityNotFoundException) { toPick = null; say("save_failed") } }
    private fun say(key: String) = android.widget.Toast.makeText(this, Content.ui(key, lang), android.widget.Toast.LENGTH_LONG).show()

    private var printing: WebView? = null                                                                                     // kept until the print window has the pages
    override val print: ((Report.Doc, ChartLayout.Style) -> Unit) = { doc, style ->
        try { printing = WebView(this).apply { settings.javaScriptEnabled = false; settings.blockNetworkLoads = true
            webViewClient = object : WebViewClient() { override fun onPageFinished(v: WebView, url: String?) { getSystemService(PrintManager::class.java).print(doc.title, v.createPrintDocumentAdapter(doc.title), PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build()) } }
            loadDataWithBaseURL(null, Report.html(doc, style), "text/html", "utf-8", null) } } catch (e: Exception) { say("save_failed") } }     // a phone whose web view is switched off

    @OptIn(ExperimentalTextApi::class)
    private val faces by lazy { Faces(
        FontFamily(Font("newsreader.ttf", assets, FontWeight.Normal), Font("newsreader.ttf", assets, FontWeight.Medium)),
        FontFamily(Font("hanken_grotesk.ttf", assets, FontWeight.Normal), Font("hanken_grotesk.ttf", assets, FontWeight.Medium), Font("hanken_grotesk.ttf", assets, FontWeight.Bold)),
        cards = mapOf(Lang.Hi to "devanagari", Lang.Bn to "bengali", Lang.Or to "oriya").mapValues { FontFamily(Font("noto_serif_${it.value}.ttf", assets, FontWeight.Normal)) }) }
    val cardFaces get() = faces.forCards()
    /** The colours, the fonts, Back and the clock around the app's own screens. The two modifiers keep clear of the bars and of the keyboard. */
    @Composable protected fun Frame(theme: String, screens: @Composable (Modifier, Modifier) -> Unit) { val dark = isDark(theme)
        LaunchedEffect(dark) { val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }; enableEdgeToEdge(bars, bars) }
        CompositionLocalProvider(LocalClock24 provides DateFormat.is24HourFormat(this), LocalBack provides { on, back -> BackHandler(on, back) }) {
            ShashwataTheme(dark, faces) { screens(Modifier.windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout)), Modifier.imePadding()) } } }
}
