package app.shashwata.engine

import kotlinx.serialization.json.*
import kotlin.math.abs
import kotlin.test.*

class EphemerisTest {
    private val sky = Sky()
    private fun instant(iso: String) = AstroTime.fromEpochMillis(java.time.Instant.parse(iso).toEpochMilli())
    private fun dd(a: Double, b: Double) = abs(Solve.wrap180(a - b))

    @Test fun longitudesMatchPrototypeAndSwiss() {
        val sw = Fixtures.load("charts.json")["charts"]!!.jsonArray
        val rf = Fixtures.load("reference/charts.json")["charts"]!!.jsonArray
        val bodies = mapOf("Sun" to Body.Sun, "Moon" to Body.Moon, "Mars" to Body.Mars, "Mercury" to Body.Mercury, "Jupiter" to Body.Jupiter,
            "Venus" to Body.Venus, "Saturn" to Body.Saturn, "RahuMean" to Body.MeanRahu, "RahuTrue" to Body.TrueRahu)
        val worstSwiss = HashMap<String, Double>(); val worstProto = HashMap<String, Double>()
        for ((i, c) in sw.withIndex()) {
            val t = instant(c.jsonObject["utc"]!!.jsonPrimitive.content)
            val swp = c.jsonObject["planets"]!!.jsonObject; val rfp = rf[i].jsonObject["planets"]!!.jsonObject
            for ((name, body) in bodies) {
                val lon = sky.sidereal(body, t)
                val es = dd(lon, swp[name]!!.jsonObject["lon"]!!.jsonPrimitive.double) * 60
                worstSwiss[name] = maxOf(worstSwiss[name] ?: 0.0, es)
                rfp[name]?.let { worstProto[name] = maxOf(worstProto[name] ?: 0.0, dd(lon, it.jsonObject["lon"]!!.jsonPrimitive.double) * 60) }
            }
        }
        println("worst vs Swiss (arcmin): $worstSwiss")
        println("worst vs prototype (arcmin): $worstProto")
        for ((n, v) in worstProto) assertTrue(v < 0.001, "$n differs from the JavaScript engine it is ported from by $v arcmin")
        for ((n, v) in worstSwiss) assertTrue(v <= 1.0, "$n differs from Swiss by $v arcmin")
    }
}
