package app.shashwata.engine

import kotlinx.serialization.json.*
import kotlin.math.abs
import kotlin.test.*

class PanchangFixtureTest {
    private val panchang = Panchang()
    private fun instant(iso: String) = AstroTime.fromEpochMillis(java.time.Instant.parse(iso).toEpochMilli())
    private fun minutes(a: AstroTime, b: AstroTime) = abs(a.ut - b.ut) * 1440

    @Test fun panchangMatchesSwiss() {
        val recs = Fixtures.load("panchang.json")["records"]!!.jsonArray
        val worst = HashMap<String, Double>(); val bad = ArrayList<String>()
        fun note(k: String, v: Double, tol: Double, id: String) { worst[k] = maxOf(worst[k] ?: 0.0, v); if (v > tol) bad += "$id $k ${"%.2f".format(v)} min" }
        for (r in recs) {
            val o = r.jsonObject; val date = o["date"]!!.jsonPrimitive.content.split('-').map { it.toInt() }
            val id = o["city"]!!.jsonPrimitive.content + " " + o["date"]!!.jsonPrimitive.content
            val place = Place(o["city"]!!.jsonPrimitive.content, o["lat"]!!.jsonPrimitive.double, o["lon"]!!.jsonPrimitive.double, o["tz"]!!.jsonPrimitive.content)
            val p = panchang.compute(date[0], date[1], date[2], place)
            note("sunrise", minutes(p.sunrise, instant(o["sunrise"]!!.jsonPrimitive.content)), 1.0, id)
            note("sunset", minutes(p.sunset, instant(o["sunset"]!!.jsonPrimitive.content)), 1.0, id)
            assertEquals(o["weekday"]!!.jsonPrimitive.int, p.weekday, "weekday $id")
            fun limb(name: String, idx: Int, end: AstroTime, key: String) {
                val e = o[name]!!.jsonObject; val expIdx = e[key]!!.jsonPrimitive.int; val expEnd = instant(e["end"]!!.jsonPrimitive.content)
                if (idx == expIdx) note("$name end", minutes(end, expEnd), 2.0, id)
                else if (minutes(p.sunrise, expEnd) > 2.0 && minutes(p.sunrise, end) > 2.0) bad += "$id $name index $idx expected $expIdx"
            }
            limb("tithi", p.tithi.num, p.tithi.end, "num"); limb("nakshatra", p.nakshatra.idx, p.nakshatra.end, "idx")
            limb("yoga", p.yoga.idx, p.yoga.end, "idx"); limb("karana", p.karana.idx, p.karana.end, "idx")
        }
        println("panchang worst (minutes): $worst"); if (bad.isNotEmpty()) println("OUTSIDE (${bad.size}): ${bad.take(12)}")
        assertTrue(bad.isEmpty())
    }

    @Test fun ingressesMatchSwiss() {
        val ev = Fixtures.load("ingress.json")["events"]!!.jsonObject
        val tr = Transits(); val tol = mapOf("Saturn" to 3.0, "Jupiter" to 2.0, "Rahu" to 1.0 / 6)
        val bodies = mapOf("Saturn" to Body.Saturn, "Jupiter" to Body.Jupiter, "Rahu" to Body.MeanRahu)
        val from = instant("1900-01-01T00:00:00Z"); val to = instant("2100-12-31T00:00:00Z")
        val summary = ArrayList<String>(); val failures = ArrayList<String>()
        for ((name, body) in bodies) {
            val exp = ev[name]!!.jsonArray; val got = tr.ingresses(body, from, to)
            assertEquals(exp.size, got.size, "$name event count")
            var max = 0.0; var known = 0
            for ((i, e) in exp.withIndex()) {
                val o = e.jsonObject; assertEquals(o["from"]!!.jsonPrimitive.int, got[i].from); assertEquals(o["to"]!!.jsonPrimitive.int, got[i].to)
                val h = abs(got[i].time.ut - instant(o["time"]!!.jsonPrimitive.content).ut) * 24; max = maxOf(max, h)
                if (h > tol.getValue(name)) {
                    // permitted only if the implied position error is inside the 1 arcminute longitude tolerance (tolerances.md)
                    val implied = h / 24 * abs(o["speed"]!!.jsonPrimitive.double) * 60
                    if (implied <= 1.0) known++ else failures += "$name ${o["time"]!!.jsonPrimitive.content}: ${"%.2f".format(h)} h, implied ${"%.2f".format(implied)}'"
                }
            }
            summary += "$name n=${exp.size} max=${"%.3f".format(max)}h known-differences=$known"
        }
        println("ingress: $summary"); if (failures.isNotEmpty()) println("FAILURES: $failures")
        assertTrue(failures.isEmpty())
    }
}
