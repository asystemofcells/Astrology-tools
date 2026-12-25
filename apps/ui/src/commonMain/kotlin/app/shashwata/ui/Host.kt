package app.shashwata.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import app.shashwata.shared.*

/**
 * What only the system itself can do for the shared screens. There is one of these for Android, for iPhone and iPad, for Ubuntu Touch and for the
 * desktop; a system that cannot do something keeps the answer written here, and the screens leave that part out.
 */
interface Host {
    val version: String
    /** True where reminders can be delivered while the app is closed. */
    val canRemind: Boolean get() = true
    /** False when the person or the system has turned this app's notifications off. */
    val notificationsOn: Boolean get() = true
    fun askForNotifications() {}
    fun openNotificationSettings() {}
    /** Works the reminders and the widgets out again after a change to place, language, choices or people. */
    fun replan() {}
    /** Opens an address outside the app; false when nothing on the device can. */
    fun open(url: String): Boolean
    val canCall: Boolean get() = false
    fun copy(text: String)
    /** Hands [text] to the system's own share sheet. False where there is none; the screen then copies it and says so. */
    fun share(text: String): Boolean = false
    /** Lets the person put a file where they choose. [done] gets the name it was saved under, or null when they changed their mind. Throws when it cannot be written. */
    fun save(name: String, bytes: ByteArray, done: (String?) -> Unit)
    /** Lets the person choose a file and gives its name and contents. */
    fun pick(done: (String, ByteArray) -> Unit)
    /** A picture as a PNG file, and a picture file (PNG or JPEG) the right way up; null when it is not one. */
    fun png(image: ImageBitmap): ByteArray
    fun picture(bytes: ByteArray): ImageBitmap?
    /** True where the system has a share sheet that takes a picture. */
    val canSharePicture: Boolean get() = false
    /** [words] go with the picture where the system can carry both, so that a phone number in them can be tapped. */
    fun sharePicture(name: String, png: ByteArray, words: String = ""): Boolean = false
    val sharesWords: Boolean get() = false
    /** Keeps a picture where the person's pictures are. [done] gets the name, an empty name when it went straight in among them, or null. */
    fun savePicture(name: String, png: ByteArray, done: (String?) -> Unit) = save(name, png, done)
    /** Puts a picture on the clipboard, on a computer. */
    val copyPicture: ((ByteArray) -> Unit)? get() = null
    fun pickPicture(done: (String, ByteArray) -> Unit) = pick(done)
    /** The system's print window for a finished report ("Save as PDF" is one of its choices), or null where a PDF is written directly by [savePdf]. */
    val print: ((Report.Doc, ChartLayout.Style) -> Unit)? get() = null
    val savePdf: ((Report.Doc, ChartLayout.Style, (String?) -> Unit) -> Unit)? get() = null
    /** Settings that only one system has, such as starting with the computer. */
    @Composable fun ExtraSettings() {}
}
