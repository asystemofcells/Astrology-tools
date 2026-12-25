package app.shashwata.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shashwata.engine.*
import app.shashwata.shared.*

@Composable fun LicenceScreen(status: LicenceStatus, onEnter: (String) -> LicenceStatus, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf("") }; var result by remember { mutableStateOf<LicenceStatus?>(null) }; val shown = result ?: status
    Page(modifier) {
        H1(ui("licence"))
        when (shown) {
            is LicenceStatus.Licensed -> Body(ui("licensed_to").replace("{n}", shown.licence.holder))
            is LicenceStatus.Trial -> Body(ui("trial_days").replace("{n}", shown.daysLeft.toString()))
            LicenceStatus.TrialEnded -> Body(ui("trial_over"))
            is LicenceStatus.Invalid -> Body(ui("licence_bad").replace("{why}", shown.reason))
            LicenceStatus.NotOffered -> { Body(ui("preview_build")); return@Page }        // no key in this build: nothing to enter
        }
        Field(ui("licence_enter"), text, { text = it }, Modifier.fillMaxWidth().height(160.dp), singleLine = false)
        AccentButton(ui("licence_enter"), { result = onEnter(text) })
    }
}

/** The guide and the terms in one searchable list. "Ask what this means" is this search: retrieval only, it never writes an answer. */
@Composable fun GuideScreen(modifier: Modifier = Modifier, onOpen: ((Search.Hit) -> Unit)? = null) {
    val lang = LocalLang.current; var q by rememberSaveable { mutableStateOf("") }; var inner by remember { mutableStateOf<Search.Hit?>(null) }
    OnBack(inner != null) { inner = null }
    inner?.let { h -> Column(modifier) { QuietButton(ui("back"), { inner = null }, Modifier.padding(start = 24.dp, top = 8.dp)); EntryScreen(h.kind, h.id) }; return }
    val open: (Search.Hit) -> Unit = onOpen ?: { inner = it }
    val hits = computed(q, lang) { if (q.isBlank()) Content.guide.map { Search.Hit("guide", it.id, it.title(lang), it.section("one", lang)?.text ?: "") } else Search.search(q, lang, 12) }
    Page(modifier) {
        H1(ui("guide")); Field(ui("ask"), q, { q = it }, Modifier.fillMaxWidth()); Small(ui("ask_p"))
        if (hits != null && hits.isEmpty()) Body(ui("no_results"))
        Column { hits?.forEach { h -> OpenRow(h.title, h.one) { open(h) } } }
    }
}

/** One guide entry or term on a page of its own, with the headings the guide was written under. */
@Composable fun EntryScreen(kind: String, id: String, modifier: Modifier = Modifier, onTalk: ((String) -> Unit)? = null) {
    val lang = LocalLang.current; val t = if (kind == "term") Content.terms[id] else null; val g = Content.guide.firstOrNull { it.id == if (t == null) id else t.guide }
    val title = t?.label(lang) ?: g?.title(lang) ?: id
    val texts = listOf("what" to "g_what", "say" to "g_say", "stat" to "g_stat").mapNotNull { (k, h) -> g?.text(k, lang)?.let { h to it } }
    val lists = listOf("myths" to "g_myths", "ask" to "g_ask", "flags" to "g_flags").mapNotNull { (k, h) -> g?.items(k, lang)?.let { h to it } }
    val fell = t?.definition(lang)?.fellBack == true || texts.any { it.second.fellBack } || lists.any { it.second.second }
    Page(modifier) {
        H1(title)
        if (t != null) Body(t.definition(lang).text)
        if (g != null) {
            if (t != null) H2(g.title(lang), Modifier.padding(top = 8.dp)) else g.section("one", lang)?.let { Body(it.text, muted = true) }
            texts.forEach { (h, s) -> Column { H2(ui(h)); Body(s.text, Modifier.padding(top = 4.dp)) } }
            lists.forEach { (h, l) -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { H2(ui(h)); l.first.forEach { i -> Bullet(i) } } }
            if (g.sources.isNotEmpty()) Column { H2(ui("g_src")); g.sources.forEach { Small(it) } }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { if (fell) FallbackNotice(); ReviewNote((t == null || Content.termReviewed(id, lang)) && (g == null || Content.guideReviewed(g.id, lang))) }
        if (onTalk != null) ContactRow { onTalk(title) }
    }
}
@Composable private fun Bullet(text: String) = Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Body("–", Modifier.clearAndSetSemantics { }); Body(text, Modifier.weight(1f)) }

@Composable fun BirthStarScreen(settings: Settings, modifier: Modifier = Modifier, nowMillis: Long = nowMillis()) {
    val lang = LocalLang.current; val at = rememberDateInput(); var place by rememberSaveable { mutableStateOf(settings.placeId) }
    var asked by rememberSaveable { mutableStateOf<List<Int>?>(null) }; var bad by rememberSaveable { mutableStateOf(false) }
    Page(modifier) {
        H1(ui("birth_star")); DateFields(at); TimeFields(at); CityPicker(place, { place = it.id; asked = null })
        if (bad) Fault(ui("check_input"))
        AccentButton(ui("go"), { val d = at.date(); val t = at.time(); bad = d == null || t == null; asked = if (bad) null else listOf(d!!.first, d.second, d.third, t!!.first, t.second) })
        asked?.let { a ->
            val b = computed(a, place) { BirthStar.compute(a[0], a[1], a[2], a[3], a[4], Content.city(place).place()) }
            if (b == null) Small(ui("calculating")) else Column {
                Row2({ Term("nakshatra", ui("nakshatra")) }, { Body(Content.nakshatra(b.nakshatra, lang) + " · " + ui("b_pada") + " " + b.pada) })
                Row2({ Term("rashi_${b.rashi + 1}", ui("moon_sign")) }, { Body(Content.rashi(b.rashi, lang)) })
                val today = isoOf(todayIn(Content.city(place).place(), nowMillis))
                Term("vimshottari", ui("b_dasha"), Modifier.padding(top = 16.dp), Type.h2)
                b.periods.forEach { (lord, from, to) -> val live = today >= from && today < to
                    Row2({ Column { Body(Content.lord(lord, lang)); if (live) Small(ui("dasha_now")) } }, { Body(monthYear(from, lang) + " – " + monthYear(to, lang), muted = !live) }) }
            }
        }
        Small(ui("accuracy"))
    }
}
private fun monthYear(iso: String, l: Lang): String { val (y, m, _) = iso.split('-').map { it.toInt() }; return Content.civilMonth(m, l) + " " + y }


/** The first screen a new person sees: language, place, reminders. Nothing to sign up for. The place has to be chosen, because every time in the app hangs on it. */
@Composable fun SetupScreen(lang: Lang, onLang: (Lang) -> Unit, placeId: String?, onPlace: (City) -> Unit, remind: Boolean?, onRemind: (Boolean) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier, title: String = "Panchang") {
    Page(modifier, gap = 20) {
        Toran()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Display(title); Ornament(); Body(ui("welcome_p"), muted = true) }
        Column { Label(ui("language")); LanguageChoice(lang, onLang); if (lang.review.startsWith("native")) Small(ui("fallback_long")) }
        if (placeId == null) CityChooser(onPlace) else CityPicker(placeId, onPlace)
        if (remind != null) SwitchRow(ui("remind_obs"), remind, onRemind)
        AccentButton(ui("begin"), onDone, enabled = placeId != null); Small(ui("no_network"))
    }
}
private val FIRST_CITIES = listOf("indore", "delhi", "mumbai", "kolkata", "bengaluru", "chennai")
/** The search field open at once, with six large cities one tap away. */
@Composable private fun CityChooser(onPlace: (City) -> Unit) { val lang = LocalLang.current; var q by rememberSaveable { mutableStateOf("") }; val shown = computed(q) { if (q.isBlank()) FIRST_CITIES.map { Content.city(it) }.distinct() else Content.findCities(q) } ?: emptyList()
    Column { Field(ui("your_city"), q, { q = it }, Modifier.fillMaxWidth()); shown.forEach { c -> OpenRow(c.label(lang), c.whereIn(lang)) { onPlace(c) } }; if (q.isNotBlank() && shown.isEmpty()) Body(ui("no_results"), Modifier.padding(top = 8.dp)); Small(ui("city_near"), Modifier.padding(top = 8.dp)) } }

/** The one quiet way to reach the astrologer, in the same words everywhere: at the foot of More, a guide page and About. */
@Composable fun ContactRow(detail: String? = null, onContact: () -> Unit) = OpenRow(ui("contact"), listOfNotNull(ui("contact_p").replace("{brand}", Brand.full(LocalLang.current)), detail).joinToString(". "), onContact)
/** Said when nothing on the device could open WhatsApp: the number itself, to copy or to call. */
@Composable fun NoWhatsappDialog(host: Host, onClose: () -> Unit) { val c = Shashwata.colors
    androidx.compose.material3.AlertDialog(onDismissRequest = onClose, containerColor = c.ground, shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp), confirmButton = { QuietButton(ui("copy_number"), { host.copy("+$WHATSAPP_NUMBER"); onClose() }, pad = 12) },
        dismissButton = { Row { if (host.canCall) QuietButton(ui("call"), { host.open(Whatsapp.tel); onClose() }, pad = 12); QuietButton(ui("close"), onClose, pad = 12) } },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Body(ui("no_whatsapp")); Text(Whatsapp.number, style = Type.strong, color = c.text) } }) }

/** What the app is, what it does with a person's data, whose work it stands on, and how to ask. */
@Composable fun AboutScreen(version: String, modifier: Modifier = Modifier, contactDetail: String? = null, onContact: (() -> Unit)? = null) {
    val lang = LocalLang.current; var open by rememberSaveable { mutableStateOf(false) }
    Page(modifier) {
        H1(Brand.full(lang)); Body(ui("brand_role")); Body(ui("accuracy")); Body(ui("no_network")); Small(ui("left_out")); Small(ui("about_disc")); Small(ui("version") + " " + version)
        Column { if (onContact != null) ContactRow(contactDetail, onContact); OpenRow(ui("sources")) { open = !open } }
        if (open) Small(remember { Content.notices() })
    }
}
