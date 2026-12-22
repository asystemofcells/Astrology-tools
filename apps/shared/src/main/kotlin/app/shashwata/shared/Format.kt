package app.shashwata.shared

import java.util.Locale

/** String.format with fixed Western digits and a point, whatever the device's own language is. */
fun String.fmt(vararg args: Any?): String = String.format(Locale.ROOT, this, *args)
