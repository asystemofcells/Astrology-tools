package app.shashwata.engine

import kotlinx.serialization.json.*
import kotlin.math.abs
import kotlin.test.*

/** Vargas, dashas and KP lords against fixtures/derived.json (independent Python encoding, see tools/fixtures/gen_derived.py). */
class DerivedFixtureTest {
    private val derived = Fixtures.load("derived.json")["charts"]!!.jsonArray.map { it.jsonObject }
    private fun inst(iso: String) = AstroTime.fromEpochMillis(java.time.Instant.parse(iso).toEpochMilli())
    private val keyToGraha = mapOf("Sun" to Graha.Sun, "Moon" to Graha.Moon, "Mars" to Graha.Mars, "Mercury" to Graha.Mercury, "Jupiter" to Graha.Jupiter, "Venus" to Graha.Venus, "Saturn" to Graha.Saturn, "RahuMean" to Graha.Rahu, "KetuMean" to Graha.Ketu)

    /** Uses the Swiss longitudes of the fixture directly, so the tests isolate the rules from the ephemeris. */
    private fun swissLon(id: String, key: String): Double {
        val c = ChartFixtures.byId(id)
        return if (key == "Lagna") c["lagna"]!!.jsonPrimitive.double else c["planets"]!!.jsonObject[key]!!.jsonObject["lon"]!!.jsonPrimitive.double
    }

    @Test fun vargasMatchIndependentEncoding() {
        var n = 0
        for (c in derived) {
            val id = c["id"]!!.jsonPrimitive.content
            for ((key, v) in c["vargas"]!!.jsonObject) for ((d, exp) in v.jsonObject) {
                val lon = swissLon(id, key)
                assertEquals(exp.jsonPrimitive.int, Vargas.sign(lon, d.toInt()), "$id $key D$d at $lon"); n++
            }
        }
        println("vargas: $n values (10 charts x 10 points x 16 vargas) match")
    }

    private fun checkTree(label: String, exp: JsonArray, got: List<DashaPeriod>, depth: Int, maxDepth: Int) {
        assertEquals(exp.size, got.size, "$label count at depth $depth")
        for ((i, e) in exp.withIndex()) {
            val o = e.jsonObject
            assertEquals(o["lord"]!!.jsonPrimitive.content, got[i].lord, "$label lord #$i depth $depth")
            assertTrue(abs(got[i].start.ut - inst(o["start"]!!.jsonPrimitive.content).ut) * 86400 < 2.0, "$label start #$i depth $depth: ${got[i].start} vs ${o["start"]}")
            assertTrue(abs(got[i].end.ut - inst(o["end"]!!.jsonPrimitive.content).ut) * 86400 < 2.0, "$label end #$i depth $depth")
            if (depth < maxDepth) checkTree(label, o["sub"]!!.jsonArray, got[i].sub, depth + 1, maxDepth)
        }
    }

    @Test fun dashasMatchIndependentEncoding() {
        for (c in derived) {
            val id = c["id"]!!.jsonPrimitive.content; val o = ChartFixtures.byId(id); val birth = ChartFixtures.instant(o); val moon = swissLon(id, "Moon")
            checkTree("$id vimshottari", c["vimshottari"]!!.jsonArray, Dashas.vimshottari(birth, moon, 2), 1, 2)
            checkTree("$id yogini", c["yogini"]!!.jsonArray, Dashas.yogini(birth, moon, 2), 1, 2)
            checkTree("$id ashtottari", c["ashtottari"]!!.jsonArray, Dashas.ashtottari(birth, moon, 2), 1, 2)
            val tree5 = Dashas.vimshottari(birth, moon, 5)
            for (p in c["vimshottari_probes"]!!.jsonArray) {
                val running = Dashas.running(tree5, inst(p.jsonObject["time"]!!.jsonPrimitive.content)).map { it.lord }
                assertEquals(p.jsonObject["running"]!!.jsonArray.map { it.jsonPrimitive.content }, running, "$id probe ${p.jsonObject["time"]}")
            }
        }
    }

    @Test fun kpLordsMatchIndependentTable() {
        var n = 0
        for (c in derived) {
            val id = c["id"]!!.jsonPrimitive.content
            for ((key, v) in c["kp"]!!.jsonObject) {
                val k = Kp.lords(swissLon(id, key)); val e = v.jsonObject
                assertEquals(listOf(e["star"], e["sub"], e["subsub"]).map { it!!.jsonPrimitive.content }, listOf(k.star, k.sub, k.subSub).map { it.name }, "$id $key"); n++
            }
        }
        println("KP: $n lords triples match")
    }

    @Test fun ashtakavargaTotalsFromTheText() {
        assertEquals(Ashtakavarga.expectedTotals, Ashtakavarga.totals())
        assertEquals(337, Ashtakavarga.totals().values.sum())
        for (id in ChartFixtures.worked + listOf("c050", "c075", "c121")) {
            val r = Ashtakavarga.compute(ChartFixtures.chart(id))
            for ((g, pts) in r.bhinna) assertEquals(Ashtakavarga.expectedTotals.getValue(g), pts.sum(), "$id $g")
            assertEquals(337, r.sarva.sum(), id)
            for (s in 0 until 12) assertEquals(r.bhinna.values.sumOf { it[s] }, r.sarva[s])
            val tri = Ashtakavarga.trikonaShodhana(r.sarva)
            for (a in 0 until 4) assertEquals(0, intArrayOf(tri[a], tri[a + 4], tri[a + 8]).min(), "$id trine $a has a zero after reduction")
            assertTrue(tri.sum() <= r.sarva.sum())
            val fin = Ashtakavarga.reduced(ChartFixtures.chart(id), r.sarva)
            assertTrue(fin.sum() <= tri.sum()); assertTrue(fin.all { it >= 0 })
        }
    }
}
