package app.shashwata.ui

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import app.shashwata.shared.Lang

/** The fonts that travel with the desktop apps, so every script is readable on a computer that has none installed. All SIL OFL 1.1. */
object DesktopFaces {
    private fun family(file: String) = FontFamily(Font("fonts/$file"))
    val faces by lazy { Faces(family("newsreader.ttf"), family("hanken_grotesk.ttf"),
        mapOf(Lang.Hi to family("noto_sans_devanagari.ttf"), Lang.Bn to family("noto_sans_bengali.ttf"), Lang.Or to family("noto_sans_oriya.ttf")),
        mapOf(Lang.Hi to family("noto_serif_devanagari.ttf"), Lang.Bn to family("noto_serif_bengali.ttf"), Lang.Or to family("noto_serif_oriya.ttf"))) }
    val files = listOf("newsreader.ttf" to "Newsreader", "hanken_grotesk.ttf" to "Hanken Grotesk", "noto_sans_devanagari.ttf" to "Noto Sans Devanagari", "noto_sans_bengali.ttf" to "Noto Sans Bengali", "noto_sans_oriya.ttf" to "Noto Sans Oriya")
    fun bytes(file: String): ByteArray = DesktopFaces::class.java.getResourceAsStream("/fonts/$file")!!.use { it.readBytes() }
}
