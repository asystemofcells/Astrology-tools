package app.shashwata.shared

/** The only outward link besides the site. No network call is made: the app opens this address and the device's WhatsApp does the rest. */
object Whatsapp {
    const val PREFIX = "Via the app"
    /** [context] is the title of the page the person came from, never what they typed, a birth detail or a client's name. */
    fun message(context: String? = null): String = if (context.isNullOrBlank()) "$PREFIX: " else "$PREFIX: ${context.trim()}"
    fun url(context: String? = null): String = "https://wa.me/$WHATSAPP_NUMBER?text=" + percent(message(context))
    /** The number as people write it, for the notice shown when WhatsApp is not there. */
    val number get() = "+" + WHATSAPP_NUMBER.take(2) + " " + WHATSAPP_NUMBER.drop(2).chunked(5).joinToString(" ")
    val tel get() = "tel:+$WHATSAPP_NUMBER"
}
