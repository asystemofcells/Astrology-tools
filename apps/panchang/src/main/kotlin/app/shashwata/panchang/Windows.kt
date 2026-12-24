package app.shashwata.panchang

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.shashwata.shared.*
import app.shashwata.ui.*

/** What opens from the tray: the day line, the limbs with their end times, and the next three observances. Nothing else. */
@Composable fun Popover(s: MobileState, onOpenMain: () -> Unit, onClose: () -> Unit) {
    val lang = s.lang; val today = s.today(); val h24 = LocalClock24.current; val place = s.city.place(lang)
    val data = computed(today, s.placeId, lang, s.now / 60_000) { val alm = Almanac(place, lang); DayView(alm, today, s.now) to alm.next(today.first, today.second, today.third, 3) }
    Column(Modifier.fillMaxSize().background(Shashwata.colors.ground).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column { H2(Content.fullDate(isoOf(today), lang)); Small(place.name) }
        data?.let { (v, next) -> DayLineView(dayLine(v, lang, h24)); Limbs(v); H2(ui("next_three")); UpcomingList(next) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { AccentButton(ui("open"), onOpenMain); QuietButton(ui("close"), onClose) }
    }
}
