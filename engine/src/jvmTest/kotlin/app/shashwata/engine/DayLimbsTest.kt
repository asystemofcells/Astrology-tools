package app.shashwata.engine

import kotlin.test.*

/** The lists of a day against the single values the fixtures already prove, and against the rules themselves; nothing here is typed from another program. */
class DayLimbsTest {
    private val p = Panchang(); private val indore = Place("Indore", 22.7196, 75.8577, "Asia/Kolkata")
    private fun days() = (0 until 400).map { val (y, m, d) = Civil.civilFromDays(Civil.daysFromCivil(2026, 6, 1) + it); p.compute(y, m, d, indore) }

    @Test fun theFirstOfEachListIsTheLimbAtSunriseAndTheyFollowOnWithoutGaps() {
        for (r in days().filterIndexed { i, _ -> i % 5 == 0 }) { val l = p.limbs(r)
            assertEquals(r.tithi.num, l.tithis[0].idx); assertEquals(r.nakshatra.idx, l.nakshatras[0].idx); assertEquals(r.yoga.idx, l.yogas[0].idx); assertEquals(r.karana.idx, l.karanas[0].idx); assertEquals(r.moonRashi, l.moonSigns[0].idx)
            assertEquals(r.tithi.end.ut, l.tithis[0].end.ut, 2.0 / 86400); assertEquals(r.tithi.start.ut, l.tithis[0].start.ut, 2.0 / 86400); assertEquals(r.karana.end.ut, l.karanas[0].end.ut, 2.0 / 86400)
            for ((list, n) in listOf(l.tithis to 30, l.nakshatras to 27, l.yogas to 27, l.karanas to 60, l.moonSigns to 12)) {
                assertTrue(list.last().end.ut >= r.nextSunrise.ut)
                list.zipWithNext { a, b -> assertEquals(a.end.ut, b.start.ut, 1e-9); assertEquals((a.idx - (if (n == 30) 1 else 0) + 1) % n, b.idx - (if (n == 30) 1 else 0), "${r.y}-${r.m}-${r.d}") } }
            l.bhadra.forEach { val mid = AstroTime((it.start.ut + it.end.ut) / 2); assertTrue(p.karanaAt(mid).vishti) }
        } }
    @Test fun aNewYearBeginsWithChaitraAndTheNorthernMonthRunsAheadInTheDarkHalf() {
        var year = 0; for (r in days()) { val n = lunarNames(r.month, r.tithi.num); assertEquals(n.vikram - 135, n.shaka)
            if (year != 0 && n.vikram != year) { assertEquals(year + 1, n.vikram); assertEquals(0, r.month.idx); assertTrue(r.tithi.num <= 2, "tithi ${r.tithi.num}") }; year = n.vikram
            assertEquals(if (r.tithi.num <= 15 || n.adhik) n.amanta else (n.amanta + 1) % 12, n.purnimanta) } }
    @Test fun anEclipseIsSeenOnlyBetweenItsContactsAndWithTheBodyUp() {
        val e = Eclipses(p.sky); val a = AstroTime.fromEpochMillis(Civil.daysFromCivil(2026, 1, 1) * 86_400_000L); val b = a.addDays(1200.0)
        for (x in e.lunar(a, b, indore) + e.solar(a, b, indore)) { println("${if (x.solar) "solar" else "lunar"} ${x.kind} ${indore.localText(x.peak)} visible=${x.visible} seen=${x.seen?.let { indore.localText(it.start) + " to " + indore.localText(it.end) }}")
            if (x.visible) assertNotNull(x.seen); x.contact?.let { c -> assertTrue(x.greatest.ut > c.start.ut && x.greatest.ut < c.end.ut, "the middle lies between the contacts") }; if (x.solar && x.seen == null) assertNull(x.contact); x.seen?.let { assertTrue(it.start.ut >= x.contact!!.start.ut - 1e-6 && it.end.ut <= x.contact!!.end.ut + 1e-6) } } }
    /** A vrata day is within a day of the sunrise that has the tithi, and the Vaishnava day, when there is one, is the next. */
    @Test fun ekadashiDays() {
        val f = Festivals(p); val a = AstroTime.fromEpochMillis(Civil.daysFromCivil(2025, 1, 1) * 86_400_000L)
        val l = f.monthly(a, a.addDays(1095.0), indore).filter { it.id.startsWith("ekadashi") }; assertEquals(emptyList(), l.filter { it.name == null }); var two = 0
        for (o in l) { val (y, m, d) = o.date.split("-").map(String::toInt); val r = p.compute(y, m, d, indore); val t = o.tithi; assertTrue(r.tithi.num in listOf(t - 1, t), o.date)
            o.alt?.let { two++; val (y2, m2, d2) = it.split("-").map(String::toInt); assertEquals(1, Civil.daysFromCivil(y2, m2, d2) - Civil.daysFromCivil(y, m, d)) } }
        println("${l.size} Ekadashis in three years, $two with a second day") }
    @Test fun mondaysOfShravana() { val f = Festivals(p); val a = AstroTime.fromEpochMillis(Civil.daysFromCivil(2026, 1, 1) * 86_400_000L); val l = f.shravanaMondays(a, a.addDays(730.0), indore); println(l.map { it.date }); assertTrue(l.groupBy { it.date.take(4) }.values.all { it.size in 4..5 }) }
}
