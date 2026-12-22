package app.shashwata.engine

import kotlin.math.floor

/** Time-quality tools: Choghadiya, Hora table, Tarabala, Chandrabala, Panchaka. */
object Muhurta {
    val CHOGHADIYA = listOf("Udveg", "Chal", "Labh", "Amrit", "Kaal", "Shubh", "Rog")
    val CHOGHADIYA_NATURE = mapOf("Udveg" to "inauspicious", "Chal" to "neutral", "Labh" to "auspicious", "Amrit" to "auspicious", "Kaal" to "inauspicious", "Shubh" to "auspicious", "Rog" to "inauspicious")
    private val DAY_START = intArrayOf(0, 3, 6, 2, 5, 1, 4)           // index into CHOGHADIYA, Sunday first: Udveg, Amrit, Rog, Labh, Shubh, Chal, Kaal
    data class Slot(val name: String, val start: AstroTime, val end: AstroTime, val night: Boolean)

    fun choghadiya(day: DayContext): List<Slot> {
        val out = ArrayList<Slot>()
        val dl = (day.sunset.ut - day.sunrise.ut) / 8; val nl = (day.nextSunrise.ut - day.sunset.ut) / 8
        val s0 = DAY_START[day.weekday]
        for (i in 0 until 8) out += Slot(CHOGHADIYA[(s0 + i) % 7], AstroTime(day.sunrise.ut + dl * i), AstroTime(day.sunrise.ut + dl * (i + 1)), false)
        val n0 = (s0 + 5) % 7
        for (i in 0 until 8) out += Slot(CHOGHADIYA[(n0 + 5 * i) % 7], AstroTime(day.sunset.ut + nl * i), AstroTime(day.sunset.ut + nl * (i + 1)), true)
        return out
    }
    data class HoraSlot(val lord: Graha, val start: AstroTime, val end: AstroTime)
    fun horas(day: DayContext): List<HoraSlot> {
        val dl = (day.sunset.ut - day.sunrise.ut) / 12; val nl = (day.nextSunrise.ut - day.sunset.ut) / 12
        val s = HORA_ORDER.indexOf(day.weekdayLord)
        return (0 until 24).map { i ->
            val a = if (i < 12) day.sunrise.ut + dl * i else day.sunset.ut + nl * (i - 12); val b = if (i < 12) day.sunrise.ut + dl * (i + 1) else day.sunset.ut + nl * (i - 11)
            HoraSlot(HORA_ORDER[(s + i) % 7], AstroTime(a), AstroTime(b))
        }
    }
    /** Tarabala: count from the birth nakshatra to the day's nakshatra, remainder mod 9. Names 1 Janma ... 9 Parama Mitra. */
    val TARA = listOf("Janma", "Sampat", "Vipat", "Kshema", "Pratyak", "Sadhaka", "Naidhana", "Mitra", "Parama Mitra")
    data class Tara(val name: String, val favourable: Boolean)
    fun tarabala(birthNak: Int, dayNak: Int): Tara { val n = ((dayNak - birthNak + 27) % 27) % 9; return Tara(TARA[n], n !in intArrayOf(2, 4, 6)) }
    /** Chandrabala: the transiting Moon is favourable in the 1st, 3rd, 6th, 7th, 10th and 11th signs from the natal Moon. */
    fun chandrabala(natalMoonSign: Int, transitMoonSign: Int): Boolean = (((transitMoonSign - natalMoonSign + 12) % 12) + 1) in intArrayOf(1, 3, 6, 7, 10, 11)
    /** Panchaka: (tithi number + weekday number + nakshatra number + lagna number) mod 9, with Sunday, Ashwini, Mesha and Pratipada each 1 and the tithi counted 1..30. A remainder of 1, 2, 4, 6 or 8 names the Mrityu, Agni, Raja, Chora or Roga panchaka. */
    fun panchaka(tithi30: Int, weekday0: Int, nakshatra0: Int, lagnaSign0: Int): String? =
        when ((tithi30 + weekday0 + 1 + nakshatra0 + 1 + lagnaSign0 + 1) % 9) { 1 -> "Mrityu"; 2 -> "Agni"; 4 -> "Raja"; 6 -> "Chora"; 8 -> "Roga"; else -> null }
    /** The five 'panchaka nakshatras' from the second half of Dhanishta to Revati. */
    fun isPanchakaNakshatra(lon: Double): Boolean = lon >= 293.3333333333 && lon < 360.0 && floor(lon / (360.0 / 27)) >= 22
}
