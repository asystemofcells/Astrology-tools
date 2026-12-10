package app.shashwata.shared

import java.net.URLEncoder

/** The only outward link besides the site. No network call is made: the app opens this address and the phone's WhatsApp does the rest. */
object Whatsapp {
    const val PREFIX = "Via the app"
    fun message(context: String? = null): String = if (context.isNullOrBlank()) "$PREFIX: " else "$PREFIX: ${context.trim()}"
    fun url(context: String? = null): String = "https://wa.me/$WHATSAPP_NUMBER?text=" + URLEncoder.encode(message(context), "UTF-8").replace("+", "%20")
}
