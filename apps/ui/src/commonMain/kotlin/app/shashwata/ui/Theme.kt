package app.shashwata.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.shashwata.shared.Lang

/**
 * The one theme file for every app (Panchang, Workbench, Android). Colours, type and spacing are defined here and nowhere else.
 * The same family as the website: sandal-paste ground, maroon headings, saffron for what can be pressed, gold for ornament. The apps use
 * it more quietly than the site, because they are opened every day: plain grounds, hairline rules instead of boxes, no gradients, one
 * small ornament under a heading and a garland only where a person arrives. Everything in this source folder is plain Compose with no
 * desktop or Android call in it: the desktop modules and apps/android compile the same files.
 */
object Palette {
    val LightGround = Color(0xFFFBF3E4); val LightText = Color(0xFF2A1A12); val LightMuted = Color(0xFF6E5544); val LightRule = Color(0xFFE6CFA8); val LightAccent = Color(0xFFB5420E); val LightHead = Color(0xFF7A1F1F)
    val DarkGround = Color(0xFF1A0F0C); val DarkText = Color(0xFFF3E6D2); val DarkMuted = Color(0xFFC2A98E); val DarkRule = Color(0xFF4A3226); val DarkAccent = Color(0xFFF2A33A); val DarkHead = Color(0xFFF0B48A)
    val Gold = Color(0xFFC8901E); val Leaf = Color(0xFF4F7A2A); val Marigold = Color(0xFFF29A1F); val Kumkum = Color(0xFFC0262D)
    val GoldOnDark = Color(0xFFE8B64A); val LeafOnDark = Color(0xFF8DB85A); val MarigoldOnDark = Color(0xFFF5A83A); val KumkumOnDark = Color(0xFFE35A4F)
    val Night = Color(0xFF4A2320); val MoonLit = Color(0xFFF1E3B8)
}

/**
 * The colours a screen draws with. Read with [Shashwata.colors]. [head] is for headings and quiet actions, [leaf] marks a favourable time,
 * [accent] what can be pressed, what is chosen and a time to avoid. [gold], [marigold] and [kumkum] are for ornament only: they are too
 * light for words.
 */
data class Tones(val ground: Color, val text: Color, val muted: Color, val rule: Color, val accent: Color, val onAccent: Color, val head: Color, val leaf: Color, val gold: Color, /** the lines of a chart: gold, but dark enough to see on the light ground */ val line: Color, val marigold: Color, val kumkum: Color)
val LightTones = Tones(Palette.LightGround, Palette.LightText, Palette.LightMuted, Palette.LightRule, Palette.LightAccent, Color.White, Palette.LightHead, Palette.Leaf, Palette.Gold, Color(0xFF9A6A10), Palette.Marigold, Palette.Kumkum)
val DarkTones = Tones(Palette.DarkGround, Palette.DarkText, Palette.DarkMuted, Palette.DarkRule, Palette.DarkAccent, Palette.DarkGround, Palette.DarkHead, Palette.LeafOnDark, Palette.GoldOnDark, Palette.GoldOnDark, Palette.MarigoldOnDark, Palette.KumkumOnDark)

/** The bundled type: Newsreader for headings, Hanken Grotesk for text, and a family per Indian script where the system may have none. */
class Faces(val head: FontFamily, val body: FontFamily, val scripts: Map<Lang, FontFamily> = emptyMap(), /** the serif letters of the greeting cards */ val cards: Map<Lang, FontFamily> = emptyMap()) {
    fun head(l: Lang) = scripts[l] ?: head
    fun body(l: Lang) = scripts[l] ?: body
}
val LocalFaces = staticCompositionLocalOf { Faces(FontFamily.Serif, FontFamily.SansSerif) }

/** Text styles in the family of the language on screen. */
object Type {
    private val head: FontFamily @Composable @ReadOnlyComposable get() = LocalFaces.current.head(LocalLang.current)
    private val body: FontFamily @Composable @ReadOnlyComposable get() = LocalFaces.current.body(LocalLang.current)
    val display: TextStyle @Composable @ReadOnlyComposable get() = TextStyle(fontFamily = head, fontWeight = FontWeight.Normal, fontSize = 34.sp, lineHeight = 42.sp)
    val h1: TextStyle @Composable @ReadOnlyComposable get() = TextStyle(fontFamily = head, fontWeight = FontWeight.Normal, fontSize = 28.sp, lineHeight = 36.sp)
    val h2: TextStyle @Composable @ReadOnlyComposable get() = TextStyle(fontFamily = head, fontWeight = FontWeight.Normal, fontSize = 20.sp, lineHeight = 28.sp)
    val bodyText: TextStyle @Composable @ReadOnlyComposable get() = TextStyle(fontFamily = body, fontSize = 16.sp, lineHeight = 24.sp)
    val small: TextStyle @Composable @ReadOnlyComposable get() = TextStyle(fontFamily = body, fontSize = (if (LocalLang.current == Lang.En) 13.5f else 15f).sp, lineHeight = (if (LocalLang.current == Lang.En) 20 else 22).sp)
    /** Words that do something. */
    val action: TextStyle @Composable @ReadOnlyComposable get() = TextStyle(fontFamily = body, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium)
    /** Times and figures that people come for. */
    val strong: TextStyle @Composable @ReadOnlyComposable get() = TextStyle(fontFamily = body, fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium)
    val label: TextStyle @Composable @ReadOnlyComposable get() = TextStyle(fontFamily = body, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
}

val LocalTones = staticCompositionLocalOf { LightTones }
object Shashwata { val colors: Tones @Composable @ReadOnlyComposable get() = LocalTones.current }

/** [theme] is the saved choice: "system", "light" or "dark". */
@Composable fun isDark(theme: String): Boolean = when (theme) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }

@Composable
fun ShashwataTheme(dark: Boolean = isSystemInDarkTheme(), faces: Faces = LocalFaces.current, content: @Composable () -> Unit) {
    val t = if (dark) DarkTones else LightTones
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(background = t.ground, surface = t.ground, onBackground = t.text, onSurface = t.text, primary = t.accent, onPrimary = t.onAccent,
        secondary = t.head, outline = t.rule, surfaceVariant = t.ground, onSurfaceVariant = t.muted, surfaceContainerHighest = t.rule, surfaceTint = t.ground)
    CompositionLocalProvider(LocalTones provides t, LocalFaces provides faces) {
        MaterialTheme(colorScheme = scheme, typography = Typography(bodyLarge = Type.bodyText, bodyMedium = Type.bodyText, titleLarge = Type.h2, headlineMedium = Type.h1, labelMedium = Type.label), content = content) }
}
