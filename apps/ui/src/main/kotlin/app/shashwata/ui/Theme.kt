package app.shashwata.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The one theme file for every app (Panchang, Workbench, Android). Colours, type and spacing are defined here and nowhere else.
 * One accent. No gradients. Hairline rules instead of boxes. Same values as site/src/styles/theme.css.
 *
 * Fonts: Newsreader (headings), Hanken Grotesk (text), Noto Sans/Serif for Devanagari and Bengali, Noto Sans Oriya for Odia. The font files
 * are bundled by the packaging step (apps/fonts, see docs/release.md); until then the system serif and sans-serif are used, which fall back
 * to an installed Noto face for Indic scripts.
 */
object Palette {
    val LightGround = Color(0xFFF2F3EF); val LightText = Color(0xFF1C2233); val LightMuted = Color(0xFF5B6275); val LightRule = Color(0xFFCDD1C6); val LightAccent = Color(0xFF9A5B00)
    val DarkGround = Color(0xFF12151D); val DarkText = Color(0xFFE7E5DD); val DarkMuted = Color(0xFF98A0B3); val DarkRule = Color(0xFF2C3344); val DarkAccent = Color(0xFFE3AE45)
    val Indigo = Color(0xFF2B3A67); val IndigoOnDark = Color(0xFF8FA3DB)
}

/** The colours a screen draws with. Read with [Shashwata.colors]. */
data class Tones(val ground: Color, val text: Color, val muted: Color, val rule: Color, val accent: Color, val indigo: Color)
val LightTones = Tones(Palette.LightGround, Palette.LightText, Palette.LightMuted, Palette.LightRule, Palette.LightAccent, Palette.Indigo)
val DarkTones = Tones(Palette.DarkGround, Palette.DarkText, Palette.DarkMuted, Palette.DarkRule, Palette.DarkAccent, Palette.IndigoOnDark)

object Type {
    private val head = FontFamily.Serif; private val body = FontFamily.SansSerif
    val h1 = TextStyle(fontFamily = head, fontWeight = FontWeight.Normal, fontSize = 28.sp, lineHeight = 34.sp)
    val h2 = TextStyle(fontFamily = head, fontWeight = FontWeight.Normal, fontSize = 20.sp, lineHeight = 26.sp)
    val bodyText = TextStyle(fontFamily = body, fontSize = 15.sp, lineHeight = 23.sp)
    val small = TextStyle(fontFamily = body, fontSize = 13.sp, lineHeight = 19.sp)
    val label = TextStyle(fontFamily = body, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)
}
object Space { val xs = 4; val s = 8; val m = 16; val l = 24; val xl = 40 }

val LocalTones = staticCompositionLocalOf { LightTones }
object Shashwata { val colors: Tones @Composable get() = LocalTones.current }

@Composable
fun ShashwataTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val t = if (dark) DarkTones else LightTones
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(background = t.ground, surface = t.ground, onBackground = t.text, onSurface = t.text, primary = t.accent, onPrimary = t.ground,
        secondary = t.indigo, outline = t.rule, surfaceVariant = t.ground, onSurfaceVariant = t.muted)
    CompositionLocalProvider(LocalTones provides t) { MaterialTheme(colorScheme = scheme, typography = Typography(bodyLarge = Type.bodyText, bodyMedium = Type.bodyText, titleLarge = Type.h2, headlineMedium = Type.h1, labelMedium = Type.label), content = content) }
}
