package app.shashwata.engine

import kotlin.math.floor

data class GrahaPosition(val graha: Graha, val lon: Double, val speed: Double, val retrograde: Boolean) {
    val sign: Int get() = floor(lon / 30).toInt()
    val degreeInSign: Double get() = lon - sign * 30
    val nakshatra: Int get() = floor(lon / (360.0 / 27)).toInt()
    val pada: Int get() = floor((lon % (360.0 / 27)) / (360.0 / 108)).toInt() + 1
}

/** Choices that change results. Every one is named on the method pages. Defaults follow Drik Panchang and Jagannatha Hora. */
data class ChartSettings(
    val ayanamsa: Ayanamsa = Ayanamsa.Lahiri,
    val trueNode: Boolean = false,                       // false = mean node (Drik default)
    val houseSystem: HouseSystem = HouseSystem.WholeSign,
)

/** A natal chart: sidereal positions of the nine grahas, the lagna and houses. Immutable once built. */
class Chart(val instant: AstroTime, val place: Place, val settings: ChartSettings = ChartSettings(), eph: Ephemeris = AstronomyEngineEphemeris()) {
    val sky = Sky(eph, settings.ayanamsa)
    val positions: Map<Graha, GrahaPosition>
    val lagna: Double
    val houses: HouseGeometry
    val ayanamsaValue: Double = settings.ayanamsa.degrees(instant)

    init {
        val m = LinkedHashMap<Graha, GrahaPosition>()
        for (g in Graha.seven) m[g] = GrahaPosition(g, sky.sidereal(g.body!!, instant), sky.speed(g.body, instant), sky.isRetrograde(g.body, instant))
        val nodeBody = if (settings.trueNode) Body.TrueRahu else Body.MeanRahu
        val rahu = sky.sidereal(nodeBody, instant); val sp = sky.speed(nodeBody, instant)
        m[Graha.Rahu] = GrahaPosition(Graha.Rahu, rahu, sp, true)
        m[Graha.Ketu] = GrahaPosition(Graha.Ketu, sky.ketu(rahu), sp, true)
        positions = m
        houses = Houses.sidereal(settings.houseSystem, instant, place.lat, place.lon, settings.ayanamsa)
        lagna = Houses.sidereal(HouseSystem.Equal, instant, place.lat, place.lon, settings.ayanamsa).ascendant
    }
    val lagnaSign: Int get() = floor(lagna / 30).toInt()
    operator fun get(g: Graha) = positions.getValue(g)
    /** House (1..12) of a sidereal longitude by whole signs from the lagna. */
    fun wholeSignHouse(lon: Double) = ((floor(lon / 30).toInt() - lagnaSign + 12) % 12) + 1
    fun houseOf(g: Graha) = wholeSignHouse(this[g].lon)
    fun dignity(g: Graha) = Rules.dignity(g, this[g].lon) { x -> this[x].sign }
    /** Signs occupied by each graha, used by many rules. */
    fun signOf(g: Graha) = this[g].sign
}
