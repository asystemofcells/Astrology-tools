@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, androidx.compose.ui.ExperimentalComposeUiApi::class)
package app.shashwata.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.window.ComposeUIViewController
import app.shashwata.shared.*
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.*
import platform.PhotosUI.*
import platform.UIKit.*
import platform.UniformTypeIdentifiers.UTTypeItem
import platform.UserNotifications.*
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

private fun onMain(f: () -> Unit) = dispatch_async(dispatch_get_main_queue(), f)
private fun font(file: String, name: String, w: FontWeight = FontWeight.Normal) = Font(name + w.weight, Bundled.bytes("fonts/$file") ?: ByteArray(0), w)
private fun one(f: String) = FontFamily(font(f, f))
private val appleFaces by lazy { Faces(one("newsreader.ttf"), one("hanken_grotesk.ttf"), mapOf(Lang.Hi to one("noto_sans_devanagari.ttf"), Lang.Bn to one("noto_sans_bengali.ttf"), Lang.Or to one("noto_sans_oriya.ttf")), mapOf(Lang.Hi to one("noto_serif_devanagari.ttf"), Lang.Bn to one("noto_serif_bengali.ttf"), Lang.Or to one("noto_serif_oriya.ttf"))) }
private fun appleLang() = Lang.of((NSLocale.preferredLanguages.firstOrNull() as? String ?: "en").take(2))
private fun clock24() = NSDateFormatter.dateFormatFromTemplate("j", 0u, NSLocale.currentLocale)?.contains("a") != true
/** The app's own folder, which the person does not see in Files; the system locks it with the device. */
private fun folder() = (NSSearchPathForDirectoriesInDomains(NSApplicationSupportDirectory, NSUserDomainMask, true).first() as String) + "/shashwata"

/** What an iPhone or iPad does for the shared screens, the same for both apps. Nothing here goes over the network. */
abstract class AppleHost : Host {
    lateinit var controller: UIViewController
    protected fun top(): UIViewController { var c = controller; while (true) c = c.presentedViewController ?: return c }
    override val version get() = NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""
    private fun has(url: String) = NSURL.URLWithString(url)?.let { UIApplication.sharedApplication.canOpenURL(it) } == true
    /** The WhatsApp address is opened only where one of its two apps is installed; without them the screen gives the number itself. */
    override fun open(url: String): Boolean { if (url.startsWith("https://wa.me/") && !has("whatsapp://") && !has("whatsapp-smb://")) return false
        val u = NSURL.URLWithString(url) ?: return false; UIApplication.sharedApplication.openURL(u, emptyMap<Any?, Any>(), null); return true }
    override val canCall get() = has("tel://")
    override fun copy(text: String) { UIPasteboard.generalPasteboard.string = text }
    /** An iPad shows these from a point on the screen instead of from its foot. */
    private fun show(c: UIViewController) { c.popoverPresentationController?.let { p -> val v = top().view; p.sourceView = v; p.sourceRect = v.bounds.useContents { CGRectMake(size.width / 2, size.height / 2, 1.0, 1.0) }; p.permittedArrowDirections = 0u }; top().presentViewController(c, true, null) }
    override fun share(text: String): Boolean { show(UIActivityViewController(listOf(text), null)); return true }

    private var picker: NSObject? = null         // the system keeps only a weak hold on the one it reports to
    private class Files(val done: (NSURL?) -> Unit) : NSObject(), UIDocumentPickerDelegateProtocol {
        override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) = done(didPickDocumentsAtURLs.firstOrNull() as? NSURL)
        override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) = done(null) }
    override fun save(name: String, bytes: ByteArray, done: (String?) -> Unit) { val path = NSTemporaryDirectory() + name; if (!bytes.toData().writeToFile(path, true)) throw IllegalStateException("could not write")
        val d = Files { u -> NSFileManager.defaultManager.removeItemAtPath(path, null); picker = null; done(u?.lastPathComponent) }; picker = d
        show(UIDocumentPickerViewController(forExportingURLs = listOf(NSURL.fileURLWithPath(path)), asCopy = true).apply { delegate = d }) }
    override fun pick(done: (String, ByteArray) -> Unit) { val d = Files { u -> picker = null; val b = u?.path?.let { NSFileManager.defaultManager.contentsAtPath(it) }; if (u != null && b != null) done(u.lastPathComponent ?: "", b.toBytes()) }; picker = d
        show(UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypeItem), asCopy = true).apply { delegate = d }) }

    override fun png(image: ImageBitmap): ByteArray = org.jetbrains.skia.Image.makeFromBitmap(image.asSkiaBitmap()).encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG)!!.bytes
    /** The system reads the file, because a phone's photographs are often HEIC and lie on their side; it is drawn again upright and no larger than needed. */
    override fun picture(bytes: ByteArray): ImageBitmap? { val i = UIImage.imageWithData(bytes.toData()) ?: return null; val (w, h) = i.size.useContents { width to height }; if (w < 1 || h < 1) return null; val k = minOf(1.0, 1600.0 / maxOf(w, h)); val to = CGSizeMake(w * k, h * k)
        UIGraphicsBeginImageContextWithOptions(to, false, 1.0); i.drawInRect(CGRectMake(0.0, 0.0, w * k, h * k)); val o = UIGraphicsGetImageFromCurrentImageContext(); UIGraphicsEndImageContext()
        return o?.let { UIImagePNGRepresentation(it) }?.toBytes()?.let { org.jetbrains.skia.Image.makeFromEncoded(it).toComposeImageBitmap() } }
    override val canSharePicture get() = true
    override val sharesWords = true
    override fun sharePicture(name: String, png: ByteArray, words: String): Boolean { val path = NSTemporaryDirectory() + name; if (!png.toData().writeToFile(path, true)) return false; show(UIActivityViewController(listOfNotNull(NSURL.fileURLWithPath(path), words.takeIf { it.isNotBlank() }), null)); return true }
    /** The person's photographs, through the system's own picker, which shows the app only the one that was chosen. */
    private class Photos(val done: (NSData?) -> Unit) : NSObject(), PHPickerViewControllerDelegateProtocol {
        override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) { picker.dismissViewControllerAnimated(true, null); val p = (didFinishPicking.firstOrNull() as? PHPickerResult)?.itemProvider ?: return done(null); p.loadDataRepresentationForTypeIdentifier("public.image") { d, _ -> onMain { done(d) } } } }
    override fun pickPicture(done: (String, ByteArray) -> Unit) { val d = Photos { b -> picker = null; if (b != null) done("photo", b.toBytes()) }; picker = d; show(PHPickerViewController(PHPickerConfiguration().apply { filter = PHPickerFilter.imagesFilter; selectionLimit = 1 }).apply { delegate = d }) }

    private var page: WKWebView? = null; private var waiting: NSObject? = null
    private class Loaded(val then: () -> Unit) : NSObject(), WKNavigationDelegateProtocol { override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) = then() }
    /** The report is laid out by the system's own web view, off the screen, and handed to its print window, where it can also be saved as a PDF. */
    override val print: ((Report.Doc, ChartLayout.Style) -> Unit) = { doc, style -> val v = WKWebView(CGRectMake(0.0, 0.0, 595.0, 842.0), WKWebViewConfiguration()); page = v
        val d = Loaded { val p = UIPrintInteractionController.sharedPrintController; p.printInfo = UIPrintInfo.printInfo().apply { jobName = doc.title; outputType = UIPrintInfoOutputType.UIPrintInfoOutputGeneral }; val sheet = UIPrintPageRenderer().apply { addPrintFormatter(v.viewPrintFormatter(), 0) }; p.printPageRenderer = sheet
            if (UIDevice.currentDevice.userInterfaceIdiom == UIUserInterfaceIdiomPad) p.presentFromRect(top().view.bounds.useContents { CGRectMake(size.width / 2, size.height / 2, 1.0, 1.0) }, top().view, true) { _, _, _ -> page = null } else p.presentAnimated(true) { _, _, _ -> page = null } }
        waiting = d; v.navigationDelegate = d; v.loadHTMLString(Report.html(doc, style), null) }
}

@Composable private fun AppleFrame(theme: String, screens: @Composable (Modifier, Modifier) -> Unit) { val dark = isDark(theme)
    CompositionLocalProvider(LocalClock24 provides clock24(), LocalBack provides { on, back -> BackHandler(on, back) }) { ShashwataTheme(dark, appleFaces) { screens(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)).windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)), Modifier.imePadding()) } } }
private fun on(name: String?, f: () -> Unit) { NSNotificationCenter.defaultCenter.addObserverForName(name, null, NSOperationQueue.mainQueue) { f() } }

/** The free Panchang on iPhone and iPad. [reloadWidgets] is WidgetKit's own call, which only Swift can make. */
class PanchangApple(private val group: String, private val reloadWidgets: () -> Unit) : AppleHost() {
    private val s = MobileState(JsonStore(FolderDisk(folder()), "settings.json"), appleLang()); private val scope = CoroutineScope(SupervisorJob() + Calc.lane); private var allowed by mutableStateOf(true); private val center get() = UNUserNotificationCenter.currentNotificationCenter()
    override val notificationsOn get() = allowed
    private inner class Taps : NSObject(), UNUserNotificationCenterDelegateProtocol {
        override fun userNotificationCenter(center: UNUserNotificationCenter, didReceiveNotificationResponse: UNNotificationResponse, withCompletionHandler: () -> Unit) { openKey(didReceiveNotificationResponse.notification.request.identifier); withCompletionHandler() }
        override fun userNotificationCenter(center: UNUserNotificationCenter, willPresentNotification: UNNotification, withCompletionHandler: (UNNotificationPresentationOptions) -> Unit) = withCompletionHandler(UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList or UNNotificationPresentationOptionSound) }
    private val taps = Taps()
    init { center.delegate = taps; look(); on(UIApplicationDidEnterBackgroundNotification) { s.leaving() }; on(UIApplicationWillEnterForegroundNotification) { s.returning(); look(); replan() } }
    private fun look() = center.getNotificationSettingsWithCompletionHandler { n -> val ok = n?.authorizationStatus != UNAuthorizationStatusDenied; onMain { allowed = ok } }
    override fun askForNotifications() = center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { _, _ -> onMain { look(); replan() } }
    override fun openNotificationSettings() { NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let { UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null) } }
    /** A tapped reminder or widget: the same keys everywhere. */
    private var drawn = false; private var waiting: String? = null
    /** What opened the app from cold comes before there is a screen; it waits until the first one has been drawn. */
    fun openKey(key: String) { if (!drawn) waiting = key else if (s.setupDone) s.openReminder(key.substringAfter("://")) }

    private var asked = 0
    /** The next sixty reminders (the system keeps no more than 64) and the words of the coming weeks for the widget. Only the last of several quick changes is worked out. */
    override fun replan() { val n = ++asked; if (!s.setupDone) return; val place = s.city.place(s.lang); val lang = s.lang; val family = s.family; val choice = s.choice; val months = s.months; val h24 = clock24(); val now = nowMillis()
        scope.launch { delay(400); if (n != asked) return@launch; val alm = Almanac(place, lang); val today = todayIn(place, now)
            writeGlances(Glances.file(alm, today, 3, h24, now, months))                        // the widget has its next days at once, the rest follows
            val plan = Reminders.plan(alm, family, choice, today, 180, h24).filter { it.atMillis > now }.take(60); center.removeAllPendingNotificationRequests()
            plan.forEach { r -> val c = UNMutableNotificationContent().apply { setTitle(r.title); setBody(r.body); setSound(UNNotificationSound.defaultSound) }
                center.addNotificationRequest(UNNotificationRequest.requestWithIdentifier(r.key, c, UNTimeIntervalNotificationTrigger.triggerWithTimeInterval((r.atMillis - now) / 1000.0, false)), null) }
            if (n == asked) writeGlances(Glances.file(alm, today, 60, h24, now, months)) } }
    private fun writeGlances(text: String) { val dir = NSFileManager.defaultManager.containerURLForSecurityApplicationGroupIdentifier(group)?.path ?: return; FolderDisk(dir).write("glances.json", text.encodeToByteArray()); onMain { reloadWidgets() } }

    fun screen(): UIViewController = ComposeUIViewController(configure = { enforceStrictPlistSanityCheck = false }) {
        LaunchedEffect(Unit) { withFrameNanos { }; drawn = true; waiting?.let { waiting = null; openKey(it) } }; LaunchedEffect(Unit) { delay(1_500); replan() }; LaunchedEffect(Unit) { while (true) { s.now = nowMillis(); delay(30_000) } }
        AppleFrame(s.theme) { insets, typing -> MobileApp(s, this, insets, typing) } }.also { controller = it }
}

/** The Jyotish Workbench on iPhone and iPad: the same screens and the same encrypted chart file as on a computer. */
class WorkbenchApple : AppleHost() {
    private val s = FolderDisk(folder()).let { WbState(it, JsonStore(it, "settings.json"), appleLang()) }; private var cover: UIView? = null
    override val canRemind get() = false
    init { on(UIApplicationWillResignActiveNotification) { hide() }; on(UIApplicationDidBecomeActiveNotification) { cover?.removeFromSuperview(); cover = null; lockIfIdle() } }
    /** No client's chart in the list of open apps. */
    private fun hide() { if (cover != null) return; val v = controller.view; cover = UIView(v.bounds).apply { backgroundColor = UIColor.systemBackgroundColor; v.addSubview(this) } }
    private fun lockIfIdle() { if (s.vault != null && nowMillis() - s.used > 15 * 60_000L) s.lock() }
    fun screen(): UIViewController = ComposeUIViewController(configure = { enforceStrictPlistSanityCheck = false }) {
        LaunchedEffect(Unit) { while (true) { s.now = nowMillis(); lockIfIdle(); delay(20_000) } }
        AppleFrame(s.theme) { insets, typing -> WorkbenchApp(s, this, insets, typing) } }.also { controller = it }
}
