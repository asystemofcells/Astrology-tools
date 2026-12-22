package app.shashwata.engine

import kotlin.math.floor

/** Weekday lords, Sunday first. */
val WEEKDAY_LORD = listOf(Graha.Sun, Graha.Moon, Graha.Mars, Graha.Mercury, Graha.Jupiter, Graha.Venus, Graha.Saturn)
/** Order of hora lords after the weekday lord (descending speed, the Chaldean order). */
val HORA_ORDER = listOf(Graha.Sun, Graha.Venus, Graha.Mercury, Graha.Moon, Graha.Saturn, Graha.Jupiter, Graha.Mars)

/**
 * The Hindu day that contains an instant: it runs from one sunrise to the next, so a birth before sunrise belongs to the
 * previous weekday. [weekday] is 0 = Sunday.
 */
class DayContext(val instant: AstroTime, val place: Place, panchang: Panchang) {
    val sunrise: AstroTime; val sunset: AstroTime; val nextSunrise: AstroTime; val weekday: Int
    val isDay: Boolean

    init {
        val (y, m, d) = place.civilDate(instant)
        var sd = panchang.sunDay(y, m, d, place) ?: error("Sun does not rise at ${place.name} on $y-$m-$d")
        var days = Civil.daysFromCivil(y, m, d)
        if (instant.ut < sd.rise.ut) {
            days -= 1; val (py, pm, pd) = Civil.civilFromDays(days); sd = panchang.sunDay(py, pm, pd, place) ?: error("no sunrise")
        }
        sunrise = sd.rise; sunset = sd.set; nextSunrise = sd.nextRise; weekday = Civil.weekday(days)
        isDay = instant.ut < sunset.ut
    }
    val weekdayLord: Graha get() = WEEKDAY_LORD[weekday]
    /** Planetary hour (hora) lord: the day from sunrise to sunset in twelve parts, the night from sunset to sunrise in twelve parts. */
    val horaIndex: Int get() = if (isDay) floor((instant.ut - sunrise.ut) / (sunset.ut - sunrise.ut) * 12).toInt().coerceIn(0, 11)
                                else 12 + floor((instant.ut - sunset.ut) / (nextSunrise.ut - sunset.ut) * 12).toInt().coerceIn(0, 11)
    val horaLord: Graha get() = HORA_ORDER[(HORA_ORDER.indexOf(weekdayLord) + horaIndex) % 7]
    /** Which third of the day or night: 0, 1 or 2. */
    val tribhagaPart: Int get() = if (isDay) floor((instant.ut - sunrise.ut) / (sunset.ut - sunrise.ut) * 3).toInt().coerceIn(0, 2)
                                  else floor((instant.ut - sunset.ut) / (nextSunrise.ut - sunset.ut) * 3).toInt().coerceIn(0, 2)
}
