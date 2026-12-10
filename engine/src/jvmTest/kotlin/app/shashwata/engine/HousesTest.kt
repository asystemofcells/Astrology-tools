package app.shashwata.engine

import kotlinx.serialization.json.*
import kotlin.math.abs
import kotlin.test.*

class HousesTest {
    private val sky = Sky()
    private fun instant(iso: String) = AstroTime.fromEpochMillis(java.time.Instant.parse(iso).toEpochMilli())
    private fun dd(a: Double, b: Double) = abs(Solve.wrap180(a - b))

    @Test fun lagnaAndCuspsMatchSwiss() {
        val worst = HashMap<String, Double>(); val bad = ArrayList<String>()
        for (c in Fixtures.load("charts.json")["charts"]!!.jsonArray) {
            val o = c.jsonObject; val id = o["id"]!!.jsonPrimitive.content
            val t = instant(o["utc"]!!.jsonPrimitive.content); val pl = o["place"]!!.jsonObject
            val lat = pl["lat"]!!.jsonPrimitive.double; val lon = pl["lon"]!!.jsonPrimitive.double
            val ay = sky.ayanamsa.degrees(t)
            val expectedAsc = o["lagna"]!!.jsonPrimitive.double
            val g = Houses.geometry(HouseSystem.Equal, t, lat, lon)
            val e = dd((g.ascendant - ay).mod360(), expectedAsc) * 60
            worst["lagna"] = maxOf(worst["lagna"] ?: 0.0, e); if (e > 1.0) bad += "$id lagna ${"%.3f".format(e)}'"
            val mcErr = dd((g.midheaven - ay).mod360(), o["mc"]!!.jsonPrimitive.double) * 60
            worst["mc"] = maxOf(worst["mc"] ?: 0.0, mcErr); if (mcErr > 1.0) bad += "$id mc ${"%.3f".format(mcErr)}'"
            val hs = o["houses"]!!.jsonObject
            for ((sys, key) in listOf(HouseSystem.Equal to "equal", HouseSystem.Sripati to "porphyry", HouseSystem.Placidus to "placidus", HouseSystem.WholeSign to "whole_sign")) {
                // Placidus is not defined at the polar circle; the fixtures stop at 66 N where Swiss still returns Placidus
                val cusps = Houses.sidereal(sys, t, lat, lon, sky.ayanamsa).cusps; val exp = hs[key]!!.jsonArray
                for (i in 0 until 12) {
                    val err = dd(cusps[i], exp[i].jsonPrimitive.double) * 60
                    worst[key] = maxOf(worst[key] ?: 0.0, err)
                    if (err > 1.0) bad += "$id $key cusp ${i + 1}: ${"%.3f".format(err)}'"
                }
            }
        }
        println("worst arcmin: $worst"); if (bad.isNotEmpty()) println("OUTSIDE TOLERANCE (${bad.size}): ${bad.take(15)}")
        assertTrue(bad.isEmpty(), "${bad.size} house values outside 1 arcminute")
    }
}
