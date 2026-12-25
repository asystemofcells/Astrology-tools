package app.shashwata.ui

import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import app.shashwata.shared.*
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.*

/** Draws every greeting card. The pictures go to build/greetings for a person to look at. */
class GreetingTest {
    private val out = File("build/greetings").apply { mkdirs() }; private val m = TextMeasurer(createFontFamilyResolver(), Density(1f), LayoutDirection.Ltr); private val faces = DesktopFaces.faces.forCards()
    private val someone = Sender("Meera Joshi", "Jyotishi, Pune", "+91 90000 00000")
    private fun card(id: String, l: Lang, shape: CardShape = CardShape.Post, from: Sender = someone, art: String? = null, tone: String? = null, dear: String = "", date: String = "") = Greetings.card(id)!!.let { GreetingCard(art ?: it.art, GreetingTone.of(tone ?: it.tone), shape, it.title(l), it.under(l), if (l == Lang.En) "" else it.title(Lang.En), dear, it.texts(l).first(), date, from) }
    private fun save(name: String, c: GreetingCard, w: Int = 540): org.jetbrains.skia.Bitmap { val b = layoutCard(c, m, faces).render(w).asSkiaBitmap(); File(out, "$name.png").writeBytes(Image.makeFromBitmap(b).encodeToData(EncodedImageFormat.PNG)!!.bytes); return b }

    @Test fun everyDayHasACardInFourLanguages() {
        for (id in Content.observanceNames.keys) assertTrue(id in Greetings.NONE != (Greetings.card(id) != null), id)
        for (id in Content.observanceNames.keys - Greetings.NONE.toSet() + Greetings.own.map { it.id }) for (l in Lang.entries) { val g = Greetings.card(id)!!; assertTrue(g.title(l).isNotBlank() && g.texts(l).isNotEmpty() && g.art in GREETING_ART && GreetingTone.entries.any { it.id == g.tone }, "$id $l") }
    }
    @Test fun theComingDaysHoldFestivalsAndCivilDaysInOrder() { val u = Greetings.upcoming(Almanac(Content.city("indore").place(), Lang.En), Triple(2026, 12, 20), 40); assertEquals(u.map { it.date }.sorted(), u.map { it.date }); for ((id, on) in listOf("christmas" to "2026-12-25", "newyear" to "2027-01-01", "republicday" to "2027-01-26")) assertEquals(on, u.single { it.id == id }.date); assertTrue(u.none { it.kind == "eclipse" || it.id in Greetings.NONE }) }
    /** Three lamps to the same family group in three days look like one card. */
    @Test fun neighbouringFestivalsLookDifferent() { val all = Greetings.upcoming(Almanac(Content.city("indore").place(), Lang.En), Triple(2026, 1, 1), 1000).filter { it.kind == "festival" }; val bad = LinkedHashSet<String>()
        for (a in all) for (b in all) if (a.id < b.id && kotlin.math.abs(java.time.LocalDate.parse(a.date).toEpochDay() - java.time.LocalDate.parse(b.date).toEpochDay()) <= 7) { val x = Greetings.card(a.id)!!; val y = Greetings.card(b.id)!!; if (x.art == y.art && x.tone == y.tone) bad += "${a.id} and ${b.id}: ${x.art} ${x.tone}" }; assertEquals(emptySet(), bad) }
    @Test fun aGreetingForetellsNothingAndCarriesNobodysName() { val all = Bundled.text("content/greetings.json")!!.lowercase()
        for (w in listOf("shashwata", "शाश्वता", WHATSAPP_NUMBER, "death", "illness", "मृत्यु", "रोग", "guarantee", "will bring")) assertFalse(w in all, w); assertEquals(Sender(), GreetingBook(MemoryStore()).sender) }
    @Test fun wordsStayOnTheCardAndClearOfThePicture() {
        val long = Sender("Pandit Raghavendra Narasimhachar Upadhyaya", "Vedic astrologer, vastu and muhurta consultant since 1987", "+91 90000 00000", "14, Temple Street, near the old bus stand, Mysuru 570001")
        for (s in CardShape.entries) for (l in Lang.entries) for (id in listOf("griha", "hartalika", "sankashti", "diwali")) { val c = card(id, l, s, long, dear = Greetings.dear("Shri Venkatasubramaniam Iyer and family", l), date = "Sunday, 8 November 2026").copy(text = Greetings.card(id)!!.texts(l).joinToString(" ").repeat(2)); val lay = layoutCard(c, m, faces)
            assertTrue(lay.art.height >= s.h * .24f, "$s $l $id picture ${lay.art}"); assertTrue(lay.top >= lay.art.bottom - 1 && lay.bottom <= s.h - 30, "$s $l $id words ${lay.top}..${lay.bottom}") }
        save("long-square", card("griha", Lang.En, CardShape.Square, long)); save("long-hi", card("sankashti", Lang.Hi, from = long, dear = Greetings.dear("मीना", Lang.Hi), date = "रविवार, 8 नवंबर 2026\nलक्ष्मी पूजा: 5:41 PM से 7:38 PM, इंदौर"))
    }
    @Test fun designs() {
        for (a in GREETING_ART) for (t in GreetingTone.entries) save("art-$a-${t.id}", card("any", Lang.Hi, art = a, tone = t.id), 270)
        val ids = kotlinx.serialization.json.Json.parseToJsonElement(Bundled.text("content/greetings.json")!!).let { (it as kotlinx.serialization.json.JsonObject)["greetings"] as kotlinx.serialization.json.JsonObject }.keys
        for (id in ids) save("day-$id", card(id, if (id.length % 2 == 0) Lang.Hi else Lang.En), 360)
        for (l in Lang.entries) save("diwali-${l.code}", card("diwali", l, if (l == Lang.Or) CardShape.Story else if (l == Lang.Bn) CardShape.Square else CardShape.Post), 720)
    }
}
