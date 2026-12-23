package app.shashwata.engine

import kotlinx.serialization.json.*
import kotlin.math.abs
import kotlin.test.*

/** Phase 2 gate: the Kotlin port reproduces the verified JavaScript engine (the files in fixtures/reference). */
class ObservanceFixtureTest {
    private val fest = Festivals(); private val panchang = fest.panchang
    private fun instant(iso: String) = AstroTime.fromEpochMillis(java.time.Instant.parse(iso).toEpochMilli())
    private val indore = Place("Indore", 22.7196, 75.8577, "Asia/Kolkata")
    private val houston = Place("Houston", 29.7604, -95.3698, "America/Chicago")
    private fun minutes(a: AstroTime, b: AstroTime) = abs(a.ut - b.ut) * 1440

    @Test fun pitruPakshaMatchesPrototype16of16() {
        val res = Fixtures.load("reference/pitru_paksha.json")["results"]!!.jsonObject
        var matched = 0; var total = 0; val bad = ArrayList<String>()
        for ((key, arr) in res) {
            val city = key.substringBefore(' '); val year = key.substringAfter(' ').toInt()
            val got = fest.pitruPaksha(year, if (city == "Indore") indore else houston)
            assertEquals(16, got.size, key)
            for ((i, e) in arr.jsonArray.withIndex()) {
                total++
                val expDate = e.jsonObject["date"]!!.jsonPrimitive.contentOrNull      // null: prototype finds no day touching Aparahna (known-differences D-008)
                if (got[i].date == expDate) matched++ else bad += "$key ${got[i].label}: ${got[i].date} expected $expDate"
                assertTrue(minutes(got[i].window.start, instant(e.jsonObject["tithiStart"]!!.jsonPrimitive.content)) < 0.1, "$key start ${got[i].label}")
            }
        }
        println("Pitru Paksha: $matched of $total dates match the prototype (10 place-years x 16)"); if (bad.isNotEmpty()) println(bad)
        assertEquals(total, matched)
    }

    @Test fun festivalsOfEightYearsMatchPrototype() {
        val years = Fixtures.load("reference/observances.json")["festivalsByYear"]!!.jsonObject
        assertEquals(8, years.size)
        for ((y, e) in years) {
            val got = fest.between(instant("$y-01-01T00:00:00Z"), instant("${y.toInt() + 1}-01-01T00:00:00Z"), indore).map { it.id + " " + it.date }
            assertEquals(e.jsonArray.map { it.jsonPrimitive.content }, got, y)
            assertEquals(emptyList(), fest.defs.map { it.id }.filter { d -> got.count { it.startsWith("$d ") } != 1 }, "every festival has one date in $y (D-015)")
        }
    }

    /** Every fortnight's vratas are there, including the months where the tithi never meets the rule's window (D-015). */
    @Test fun noMonthLosesAVrata() {
        val from = instant("2026-06-01T00:00:00Z"); val to = instant("2028-07-01T00:00:00Z")
        val got = fest.monthly(from, to, indore)
        for (f in fest.monthlyDefs) {
            val days = got.filter { it.id == f.id }.map { val (y, m, d) = it.date.split("-").map(String::toInt); Civil.daysFromCivil(y, m, d) }
            assertTrue(days.zipWithNext().all { (a, b) -> b - a in 27..32 }, "${f.id}: ${days.zipWithNext { a, b -> b - a }}")
        }
    }

    @Test fun festivalsMonthlySankrantiMatchPrototype() {
        val o = Fixtures.load("reference/observances.json")
        val from = instant("2026-01-01T00:00:00Z"); val to = instant("2027-01-01T00:00:00Z")
        val f = fest.between(from, to, indore); val ef = o["festivals"]!!.jsonArray
        assertEquals(ef.map { it.jsonObject["id"]!!.jsonPrimitive.content + " " + it.jsonObject["date"]!!.jsonPrimitive.content }, f.map { it.id + " " + it.date })
        val mo = fest.monthly(from, to, indore); val em = o["monthly"]!!.jsonArray
        assertEquals(em.map { it.jsonObject["id"]!!.jsonPrimitive.content + " " + it.jsonObject["date"]!!.jsonPrimitive.content }, mo.map { it.id + " " + it.date })
        assertEquals(em.map { it.jsonObject["name"]?.jsonPrimitive?.contentOrNull }, mo.map { it.name })
        val sk = fest.sankrantis(from, to, indore); val es = o["sankrantis"]!!.jsonArray
        assertEquals(es.map { it.jsonObject["rashi"]!!.jsonPrimitive.int to it.jsonObject["date"]!!.jsonPrimitive.content }, sk.map { it.rashi to it.date })
        for ((i, e) in es.withIndex()) assertTrue(minutes(sk[i].instant, instant(e.jsonObject["instant"]!!.jsonPrimitive.content)) < 0.1)
        println("2026 Indore: ${f.size} festivals, ${mo.size} monthly vratas, ${sk.size} sankrantis match the prototype")
    }

    @Test fun lunarMonthsAndAdhik() {
        var worst = 0.0
        for (e in Fixtures.load("reference/observances.json")["lunarMonths"]!!.jsonArray) {
            val o = e.jsonObject; val m = panchang.lunarMonth(instant(o["at"]!!.jsonPrimitive.content + "T06:00:00Z"))
            assertEquals(o["name"]!!.jsonPrimitive.content, m.name, o["at"]!!.jsonPrimitive.content)
            assertEquals(o["adhik"]!!.jsonPrimitive.boolean, m.adhik, o["at"]!!.jsonPrimitive.content)
            worst = maxOf(worst, minutes(m.start, instant(o["start"]!!.jsonPrimitive.content)), minutes(m.end, instant(o["end"]!!.jsonPrimitive.content)))
        }
        // The prototype finds new moons with a phase search on astrometric longitudes; the port uses the same apparent elongation as the tithi
        println("new moon instants differ from the prototype by at most ${"%.2f".format(worst)} minutes")
        assertTrue(worst < 2.0)
    }

    @Test fun vimshottariMatchesPrototype() {
        val charts = Fixtures.load("charts.json")["charts"]!!.jsonArray
        for (e in Fixtures.load("reference/observances.json")["vimshottari"]!!.jsonArray) {
            val o = e.jsonObject; val id = o["id"]!!.jsonPrimitive.content
            val c = charts.first { it.jsonObject["id"]!!.jsonPrimitive.content == id }.jsonObject
            val t = instant(c["utc"]!!.jsonPrimitive.content); val jm = Vimshottari.janma(panchang.sky.moon(t))
            assertEquals(o["nakshatra"]!!.jsonPrimitive.int, jm.nakshatra, id); assertEquals(o["pada"]!!.jsonPrimitive.int, jm.pada, id)
            assertEquals(o["lord"]!!.jsonPrimitive.content, jm.lord, id)
            assertEquals(o["balanceYears"]!!.jsonPrimitive.double, jm.balanceYears, 1e-4, id)
            val dashas = Vimshottari.mahaDashas(t, jm)
            for ((i, d) in o["mahadashas"]!!.jsonArray.withIndex()) { assertEquals(d.jsonObject["lord"]!!.jsonPrimitive.content, dashas[i].lord); assertTrue(minutes(dashas[i].end, instant(d.jsonObject["end"]!!.jsonPrimitive.content)) < 1.0, "$id dasha $i end") }
        }
    }

    @Test fun eclipsesMatchPrototype() {
        val from = instant("2026-01-01T00:00:00Z"); val to = instant("2028-12-31T00:00:00Z")
        val ec = Eclipses(panchang.sky); val got = (ec.lunar(from, to, indore) + ec.solar(from, to, indore)).sortedBy { it.peak.ut }
        val exp = Fixtures.load("reference/observances.json")["eclipses"]!!.jsonArray
        val lines = ArrayList<String>()
        for (e in exp) lines += e.jsonObject["type"]!!.jsonPrimitive.content + " " + e.jsonObject["kind"]!!.jsonPrimitive.content + " " + e.jsonObject["peak"]!!.jsonPrimitive.content + " vis=" + e.jsonObject["visible"]!!.jsonPrimitive.content
        println("expected:\n" + lines.joinToString("\n")); println("got:\n" + got.joinToString("\n") { (if (it.solar) "solar " else "lunar ") + it.kind + " " + java.time.Instant.ofEpochMilli(it.peak.epochMillis) + " vis=" + it.visible })
        assertEquals(exp.size, got.size)
        for ((i, e) in exp.withIndex()) {
            val o = e.jsonObject
            assertEquals(o["type"]!!.jsonPrimitive.content == "solar", got[i].solar)
            assertEquals(o["kind"]!!.jsonPrimitive.content, got[i].kind.name.lowercase(), "kind #$i")
            assertEquals(o["visible"]!!.jsonPrimitive.boolean, got[i].visible, "visibility #$i")
            assertTrue(minutes(got[i].peak, instant(o["peak"]!!.jsonPrimitive.content)) < 15.0, "peak #$i")
        }
    }
}
