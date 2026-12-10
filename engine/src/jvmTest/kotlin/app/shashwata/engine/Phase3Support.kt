package app.shashwata.engine

import kotlinx.serialization.json.*

/** Builds the fixture charts as engine [Chart]s, with the Swiss longitudes alongside. */
object ChartFixtures {
    private val eph = AstronomyEngineEphemeris()
    val all: List<JsonObject> by lazy { Fixtures.load("charts.json")["charts"]!!.jsonArray.map { it.jsonObject } }
    fun byId(id: String) = all.first { it["id"]!!.jsonPrimitive.content == id }
    fun instant(o: JsonObject) = AstroTime.fromEpochMillis(java.time.Instant.parse(o["utc"]!!.jsonPrimitive.content).toEpochMilli())
    fun place(o: JsonObject): Place { val p = o["place"]!!.jsonObject; return Place(p["name"]!!.jsonPrimitive.content, p["lat"]!!.jsonPrimitive.double, p["lon"]!!.jsonPrimitive.double, p["tz"]!!.jsonPrimitive.content) }
    fun chart(id: String, settings: ChartSettings = ChartSettings()): Chart { val o = byId(id); return Chart(instant(o), place(o), settings, eph) }
    /** Three charts used for worked values on every method page: an Indian birth, a southern-hemisphere birth, a 1900s birth. */
    val worked = listOf("c001", "c025", "c101")
}
