package app.shashwata.engine

import kotlin.math.floor

data class AnniversaryDate(val date: String, val monthName: String, val window: Window)
data class AnniversaryResult(val tithi: Int, val monthIdx: Int, val monthName: String, val adhik: Boolean, val status: LocalTimeStatus, val dates: List<AnniversaryDate>) {
    val paksha get() = if (tithi <= 15) "Shukla" else "Krishna"
    val tithiInPaksha get() = if (tithi <= 15) tithi else tithi - 15
}

/**
 * Maps a past event (birth or death) to the civil date in another year on which the same tithi of the same lunar month falls.
 * The day is chosen by [rule] exactly as for festivals (sunrise for a birthday, aparahna for shraddha): see docs/methods/festivals.md.
 * Method page: docs/methods/tithi-anniversary.md.
 */
class TithiAnniversaries(private val festivals: Festivals = Festivals()) {
    private val panchang get() = festivals.panchang
    fun find(y: Int, m: Int, d: Int, hh: Int, mm: Int, place: Place, targetYear: Int, rule: String): AnniversaryResult {
        val r = LocalTime.resolve(place.tzId, y, m, d, hh, mm)
        val tithi = floor(panchang.sky.elongation(r.instant) / 12).toInt() + 1
        val mon = panchang.lunarMonth(r.instant)
        val out = ArrayList<AnniversaryDate>()
        var from = AstroTime.fromEpochMillis(Civil.daysFromCivil(targetYear - 1, 12, 1) * 86_400_000L)
        val limit = AstroTime.fromEpochMillis(Civil.daysFromCivil(targetYear + 1, 3, 1) * 86_400_000L)
        for (k in 0 until 3) {
            val target = festivals.findMonth(mon.idx, from) ?: break
            val win = festivals.tithiWindow(tithi, target)
            val pk = festivals.pickDay(tithi, win, rule, place)
            if (pk != null && pk.day.y == targetYear && out.none { it.date == pk.day.date }) out += AnniversaryDate(pk.day.date, target.name, win)
            from = target.end.addDays(20.0)
            if (target.start.ut > limit.ut) break
        }
        return AnniversaryResult(tithi, mon.idx, mon.name, mon.adhik, r.status, out)
    }
}
