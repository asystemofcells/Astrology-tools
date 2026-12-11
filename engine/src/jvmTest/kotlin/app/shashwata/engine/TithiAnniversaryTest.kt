package app.shashwata.engine

import kotlin.test.*

class TithiAnniversaryTest {
    private val festivals = Festivals()
    private val indore = Place("Indore", 22.7196, 75.8577, "Asia/Kolkata")
    private val houston = Place("Houston", 29.7604, -95.3698, "America/Chicago")

    /** A shraddha anniversary of a death that fell on a Pitru Paksha tithi must land on the Pitru Paksha day the festival engine (checked against Drik Panchang for 160 days) gives for the next year. */
    @Test fun shraddhaAnniversaryEqualsPitruPakshaDay() {
        val ta = TithiAnniversaries(festivals); var checked = 0
        for (place in listOf(indore, houston)) for (year in 2024..2027) {
            val prev = festivals.pitruPaksha(year, place); val next = festivals.pitruPaksha(year + 1, place)
            for (i in prev.indices) {
                val p = prev[i]; val n = next[i]; val date = p.date ?: continue; val nDate = n.date ?: continue
                val (yy, mm, dd) = date.split('-').map { it.toInt() }
                // use a time inside the tithi window, in the afternoon of the chosen day, to be unambiguous
                val res = ta.find(yy, mm, dd, 15, 0, place, year + 1, "aparahna")
                if (res.tithi != p.tithi) continue      // the afternoon of that day can fall in the next tithi at a boundary: skip, do not loosen
                assertTrue(res.dates.any { it.date == nDate }, "${place.name} $date tithi ${p.tithi}: got ${res.dates.map { it.date }}, Pitru Paksha ${year + 1} says $nDate")
                checked++
            }
        }
        assertTrue(checked >= 100, "only $checked comparisons")
        println("tithi anniversary vs Pitru Paksha: $checked comparisons agree")
    }

    @Test fun birthdayRuleAndGapStatus() {
        val ta = TithiAnniversaries(festivals)
        val r = ta.find(1990, 3, 5, 10, 0, indore, 2026, "sunrise")
        assertEquals("Shukla", r.paksha); assertEquals(LocalTimeStatus.Normal, r.status)
        assertTrue(r.dates.size <= 2)
        // a clock time that does not exist (US spring forward) is reported
        val g = ta.find(2021, 3, 14, 2, 30, houston, 2026, "sunrise"); assertEquals(LocalTimeStatus.Gap, g.status)
    }
}
