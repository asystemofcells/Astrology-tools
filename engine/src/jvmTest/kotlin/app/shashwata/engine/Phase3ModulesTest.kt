package app.shashwata.engine

import kotlin.test.*

class Phase3ModulesTest {
    @Test fun yoniMatrixIsSymmetricWithFullDiagonal() {
        val m = Matching.YONI_MATRIX
        for (i in 0 until 14) { assertEquals(4, m[i][i]); for (j in 0 until 14) assertEquals(m[i][j], m[j][i], "yoni ${Matching.YONI_NAMES[i]}/${Matching.YONI_NAMES[j]}") }
        // each animal is the yoni of two nakshatras except the one that has one extra pair; 27 stars in total
        assertEquals(27, Matching.YONI_OF_NAKSHATRA.size)
    }

    @Test fun ashtakootProperties() {
        val ids = ChartFixtures.all.map { it["id"]!!.toString().trim('"') }.take(40)
        val moons = ids.map { Matching.Person(ChartFixtures.chart(it)[Graha.Moon].lon) }
        for (a in moons) {
            val self = Matching.ashtakoot(a, a)
            // same person with self: nadi and bhakoot fail only through nadi; yoni, gana, maitri, varna full
            assertEquals(0.0, self.koota.first { it.name == "Nadi" }.score)
            assertEquals(4.0, self.koota.first { it.name == "Yoni" }.score)
            assertEquals(6.0, self.koota.first { it.name == "Gana" }.score)
            assertEquals(5.0, self.koota.first { it.name == "Graha Maitri" }.score)
            for (b in moons) {
                val r = Matching.ashtakoot(a, b)
                assertTrue(r.total in 0.0..36.0); assertEquals(36.0, r.max)
                r.koota.forEach { assertTrue(it.score in 0.0..it.max, it.name) }
                assertEquals(10, Matching.dashakoot(a, b).size)
            }
        }
        // nadi pattern: three groups of nine
        assertEquals(listOf(9, 9, 9), (0..2).map { n -> (0 until 27).count { Matching.nadi(it) == n } })
        assertEquals(listOf(9, 9, 9), (0..2).map { n -> Matching.GANA.count { it == n } })
    }

    @Test fun mangalDoshaCancellationSeparateFromPresence() {
        var present = 0; var cancelled = 0
        for (o in ChartFixtures.all.take(100)) {
            val d = Matching.mangalDosha(ChartFixtures.chart(o["id"]!!.toString().trim('"')))
            if (d.fromLagna) present++; if (d.present && d.cancellations.isNotEmpty()) cancelled++
            assertEquals(d.present && d.cancellations.isEmpty(), d.effective)
        }
        // six of twelve houses count, so about half of charts have it from the lagna alone
        assertTrue(present in 35..65, "from-lagna count $present of 100 looks wrong")
    }

    @Test fun vimshopakaBoundedAndOrdered() {
        for (id in ChartFixtures.worked) {
            val c = ChartFixtures.chart(id)
            for (w in listOf(Vimshopaka.SHADVARGA, Vimshopaka.SAPTAVARGA, Vimshopaka.DASHAVARGA)) {
                assertEquals(20.0, w.values.sum(), 1e-9)
                Vimshopaka.compute(c, w).forEach { (g, v) -> assertTrue(v in 5.0..20.0, "$id $g $v") }
            }
        }
    }

    @Test fun sadeSatiWindowsFollowSaturnSigns() {
        val start = AstroTime.fromEpochMillis(java.time.Instant.parse("2020-01-01T00:00:00Z").toEpochMilli())
        val end = AstroTime.fromEpochMillis(java.time.Instant.parse("2035-01-01T00:00:00Z").toEpochMilli())
        val sky = Sky()
        for (moon in listOf(0, 4, 10)) {
            val ws = SadeSati.windows(moon, start, end)
            assertTrue(ws.isNotEmpty())
            for (w in ws) {
                val mid = AstroTime((w.from.ut + w.to.ut) / 2)
                val s = kotlin.math.floor(sky.sidereal(Body.Saturn, mid) / 30).toInt()
                assertEquals(SadeSati.phaseOf(moon, s), w.phase)
            }
            // windows are contiguous and ordered
            ws.zipWithNext().forEach { (a, b) -> assertTrue(a.to.ut <= b.from.ut + 1e-9) }
        }
        // Saturn entered Meena (sidereal) in 2025 and Mesha in 2028, so a Meena-Moon person has Sade Sati peak in 2025
        val meena = SadeSati.windows(11, start, end)
        assertTrue(meena.any { it.phase == SadeSati.Phase.Peak && it.from.ut > AstroTime.fromEpochMillis(java.time.Instant.parse("2025-01-01T00:00:00Z").toEpochMilli()).ut - 400 })
    }

    @Test fun choghadiyaAndHoraAreConsistent() {
        val place = Place("Indore", 22.7196, 75.8577, "Asia/Kolkata")
        val t = AstroTime.fromEpochMillis(java.time.Instant.parse("2026-03-15T06:00:00Z").toEpochMilli())
        val day = DayContext(t, place, Panchang())
        val slots = Muhurta.choghadiya(day)
        assertEquals(16, slots.size)
        assertEquals(day.sunrise.ut, slots[0].start.ut, 1e-9); assertEquals(day.sunset.ut, slots[8].start.ut, 1e-9); assertEquals(day.nextSunrise.ut, slots[15].end.ut, 1e-9)
        // Every name occurs exactly once among the first seven day slots and the first seven night slots
        assertEquals(7, slots.take(7).map { it.name }.toSet().size); assertEquals(7, slots.drop(8).take(7).map { it.name }.toSet().size)
        // Day slot 1 of Monday is Amrit, Sunday Udveg, Saturday Kaal (traditional first slot)
        val first = listOf("Udveg", "Amrit", "Rog", "Labh", "Shubh", "Chal", "Kaal")
        assertEquals(first[day.weekday], slots[0].name)
        val hs = Muhurta.horas(day)
        assertEquals(24, hs.size); assertEquals(day.weekdayLord, hs[0].lord)
        assertEquals(day.horaLord, hs.first { day.instant.ut >= it.start.ut && day.instant.ut < it.end.ut }.lord)
        // 25th hora lord is the next weekday's lord
        assertEquals(WEEKDAY_LORD[(day.weekday + 1) % 7], HORA_ORDER[(HORA_ORDER.indexOf(day.weekdayLord) + 24) % 7])
    }

    @Test fun tarabalaChandrabalaPanchaka() {
        assertEquals("Janma", Muhurta.tarabala(5, 5).name)
        assertFalse(Muhurta.tarabala(0, 2).favourable)   // Vipat
        assertTrue(Muhurta.tarabala(0, 3).favourable)    // Kshema
        assertTrue(Muhurta.chandrabala(0, 0)); assertFalse(Muhurta.chandrabala(0, 7)); assertTrue(Muhurta.chandrabala(0, 9))
        // Panchaka values cycle through all remainders
        val seen = (1..9).map { Muhurta.panchaka(it, 0, 0, 0) }.toSet()
        assertTrue(setOf("Mrityu", "Agni", "Raja", "Chora", "Roga").all { it in seen })
    }

    @Test fun lalKitabLayout() {
        val c = ChartFixtures.chart("c001")
        val lay = LalKitab.layout(c)
        assertEquals(9, lay.values.sumOf { it.size })
        for (g in Graha.entries) assertEquals(c.wholeSignHouse(c[g].lon), LalKitab.houseOf(c, g))
        assertTrue(LalKitab.reading(Graha.Sun, 4, "en").isNotBlank() && LalKitab.reading(Graha.Sun, 4, "hi").isNotBlank())
        assertFalse(LalKitab.VARSHFAL_ENABLED)
    }
}
