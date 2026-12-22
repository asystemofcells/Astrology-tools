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
 * One accent. No gradients. Hairline rules instead of boxes. Everything in this source folder is plain Compose with no desktop or Android
 * call in it: the desktop modules and apps/android compile the same files.
 */
object Palette {
    val LightGround = Color(0xFFF2F3EF); val LightText = Color(0xFF1C2233); val LightMuted = Color(0xFF5B6275); val LightRule = Color(0xFFCDD1C6); val LightAccent = Color(0xFF9A5B00)
    val DarkGround = Color(0xFF12151D); val DarkText = Color(0xFFE7E5DD); val DarkMuted = Color(0xFF98A0B3); val DarkRule = Color(0xFF2C3344); val DarkAccent = Color(0xFFE3AE45)
    val Indigo = Color(0xFF2B3A67); val IndigoOnDark = Color(0xFF8FA3DB); val MoonLit = Color(0xFFF1E3B8)
}

/** The colours a screen draws with. Read with [Shashwata.colors]. */
data class Tones(val ground: Color, val text: Color, val muted: Color, val rule: Color, val accent: Color, val indigo: Color)
val LightTones = Tones(Palette.LightGround, Palette.LightText, Palette.LightMuted, Palette.LightRule, Palette.LightAccent, Palette.Indigo)
val DarkTones = Tones(Palette.DarkGround, Palette.DarkText, Palette.DarkMuted, Palette.DarkRule, Palette.DarkAccent, Palette.IndigoOnDark)

/** The bundled type: Newsreader for headings, Hanken Grotesk for text, and a family per Indian script where the system may have none. */
class Faces(val head: FontFamily, val body: FontFamily, val scripts: Map<Lang, FontFamily> = emptyMap()) {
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
    val small: TextStyle @Composable @ReadOnlyComposable get() = TextStyle(fontFamily = body, fontSize = 13.5.sp, lineHeight = 20.sp)
    val label: TextStyle @Composable @ReadOnlyComposable get() = TextStyle(fontFamily = body, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium)
}

val LocalTones = staticCompositionLocalOf { LightTones }
object Shashwata { val colors: Tones @Composable @ReadOnlyComposable get() = LocalTones.current }

/** [theme] is the saved choice: "system", "light" or "dark". */
@Composable fun isDark(theme: String): Boolean = when (theme) { "dark" -> true; "light" -> false; else -> isSystemInDarkTheme() }

@Composable
fun ShashwataTheme(dark: Boolean = isSystemInDarkTheme(), faces: Faces = LocalFaces.current, content: @Composable () -> Unit) {
    val t = if (dark) DarkTones else LightTones
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(background = t.ground, surface = t.ground, onBackground = t.text, onSurface = t.text, primary = t.accent, onPrimary = t.ground,
        secondary = t.indigo, outline = t.rule, surfaceVariant = t.ground, onSurfaceVariant = t.muted, surfaceContainerHighest = t.rule)
    CompositionLocalProvider(LocalTones provides t, LocalFaces provides faces) {
        MaterialTheme(colorScheme = scheme, typography = Typography(bodyLarge = Type.bodyText, bodyMedium = Type.bodyText, titleLarge = Type.h2, headlineMedium = Type.h1, labelMedium = Type.label), content = content) }
}
