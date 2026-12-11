package app.shashwata.android

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.shashwata.shared.*

/**
 * Free Android app. Screens: Today (panchang, day line values, next observances), Dates, Anniversaries (tithi birthdays and shraddha with yearly
 * reminders), Checklists, Guide with search, Birth star and Vimshottari, Ask what this means (retrieval only), Talk to Shashwata (WhatsApp).
 *
 * UNBUILT: no Android SDK was available where this was written, so this file has not been compiled. The logic it calls (Almanac, Reminders,
 * Checklists, Search, BirthStar, Whatsapp) is in apps/shared and is tested there. The desktop screens in apps/ui use Compose for Desktop and
 * cannot be shared as they are; making apps/ui a Compose Multiplatform module with an Android target is the planned next step (see STATUS.md).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Notifications.ensureChannel(this); Notifications.replan(this)
        val store = AndroidStore(this)
        setContent { MaterialTheme(colorScheme = lightColorScheme(background = Color(0xFFF2F3EF), onBackground = Color(0xFF1C2233), primary = Color(0xFF9A5B00), secondary = Color(0xFF2B3A67))) { App(store, ::openUrl) } }
    }
    private fun openUrl(url: String) = startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
}

@Composable fun App(store: KeyValueStore, open: (String) -> Unit) {
    val settings = remember { Settings(store) }; val lang = settings.lang; var tab by remember { mutableStateOf("today") }
    val city = Content.cities.first { it.id == settings.placeId }; val alm = remember(city, lang) { Almanac(city.place(), lang) }
    val now = remember { app.shashwata.engine.AstroTime.fromEpochMillis(System.currentTimeMillis()) }; val (y, m, d) = city.place().civilDate(now)
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf("today", "dates", "people", "guide", "birth_star", "ask", "settings").forEach { Text(Content.ui(it, lang), Modifier.clickable { tab = it }, color = if (tab == it) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary) } }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(top = 16.dp)) {
            when (tab) {
                "today" -> { val p = alm.day(y, m, d); Text(Content.vara(p.weekday, lang) + " · $y-%02d-%02d".format(m, d), style = MaterialTheme.typography.headlineSmall)
                    Text(Content.tithi(p.tithi.num, lang)); Text(Content.nakshatra(p.nakshatra.idx, lang)); alm.next(y, m, d, 3).forEach { Text(it.date + "  " + it.label) } }
                "dates" -> alm.entries(y, m, d, 120).forEach { Text(it.date + "  " + it.label) }
                "people" -> People(store).all().forEach { Text(it.name) }
                "guide" -> Content.guide.forEach { Text(it.title(lang)) }
                "birth_star" -> Text(Content.ui("birth_star", lang))
                "ask" -> { var q by remember { mutableStateOf("") }; TextField(q, { q = it }); Search.search(q, lang).forEach { Text(it.title + ": " + it.one) }
                    TextButton({ open(Whatsapp.url(q)) }) { Text(Content.ui("talk", lang)) } }
                else -> Text(Content.ui("no_network", lang))
            }
        }
    }
}
