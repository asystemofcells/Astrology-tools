// The iPhone build has a newer kotlinx-datetime, whose instants are kotlin.time's: nothing here may compare or name the type of an instant it did not make.
@file:OptIn(kotlin.time.ExperimentalTime::class)
package app.shashwata.engine

import kotlinx.datetime.*

/** A place on Earth. [tzId] is an IANA zone id such as "Asia/Kolkata". Elevation is accepted but not used (sea level, as Drik Panchang). */
data class Place(val name: String, val lat: Double, val lon: Double, val tzId: String, val elevationM: Double = 0.0) {
    val zone: TimeZone get() = TimeZone.of(tzId)
    /** Instant of local midnight at the start of a civil date. */
    fun midnight(y: Int, m: Int, d: Int): AstroTime = AstroTime.fromEpochMillis(LocalDate(y, m, d).atStartOfDayIn(zone).toEpochMilliseconds())
    /** Civil date (y, m, d) at this place for an instant. */
    fun civilDate(t: AstroTime): Triple<Int, Int, Int> {
        val l = Instant.fromEpochMilliseconds(t.epochMillis).toLocalDateTime(zone)
        return Triple(l.year, l.monthNumber, l.dayOfMonth)
    }
    /** UTC offset in minutes in force at the instant. */
    fun offsetMinutes(t: AstroTime): Int = zone.offsetAt(Instant.fromEpochMilliseconds(t.epochMillis)).totalSeconds / 60
    /** Local wall-clock text "YYYY-MM-DD HH:MM" for an instant. */
    fun localText(t: AstroTime): String {
        val l = Instant.fromEpochMilliseconds(t.epochMillis).toLocalDateTime(zone)
        return "${Civil.isoDate(l.year, l.monthNumber, l.dayOfMonth)} ${l.hour.toString().padStart(2, '0')}:${l.minute.toString().padStart(2, '0')}"
    }
}

/** How a local wall time maps to an instant, so apps can warn the user about nonexistent or repeated times. */
enum class LocalTimeStatus { Normal, Gap, Ambiguous }
data class ResolvedLocalTime(val instant: AstroTime, val offsetMinutes: Int, val status: LocalTimeStatus)

object LocalTime {
    /**
     * Resolve a local wall time at a zone. Gap (clock jumps forward over the time): the offset before the transition is used.
     * Overlap (clock repeats): the first occurrence is used. Matches fixtures/charts.json `local_status`.
     */
    fun resolve(zoneId: String, y: Int, m: Int, d: Int, hh: Int, mm: Int, ss: Int = 0): ResolvedLocalTime {
        val tz = TimeZone.of(zoneId); val ldt = LocalDateTime(y, m, d, hh, mm, ss)
        val inst = ldt.toInstant(tz)
        val back = inst.toLocalDateTime(tz)
        // find the offsets just before and after to classify
        val offsetNow = tz.offsetAt(inst).totalSeconds
        val before = tz.offsetAt(Instant.fromEpochMilliseconds(inst.toEpochMilliseconds() - 86_400_000L * 1)).totalSeconds
        val after = tz.offsetAt(Instant.fromEpochMilliseconds(inst.toEpochMilliseconds() + 86_400_000L * 1)).totalSeconds
        var status = LocalTimeStatus.Normal
        if (back != ldt) status = LocalTimeStatus.Gap
        else {
            // ambiguous if the same wall time also exists with the other offset (check the instant one offset-change away)
            for (alt in setOf(before, after)) if (alt != offsetNow) {
                val cand = Instant.fromEpochMilliseconds(ldt.toInstant(UtcOffset.ZERO).toEpochMilliseconds() - alt * 1000L)
                if (cand.toEpochMilliseconds() != inst.toEpochMilliseconds() && cand.toLocalDateTime(tz) == ldt) status = LocalTimeStatus.Ambiguous
            }
        }
        if (status == LocalTimeStatus.Gap) {
            // kotlinx-datetime moves a gap time forward; the fixtures keep the pre-transition offset instead
            val pre = tz.offsetAt(Instant.fromEpochMilliseconds(inst.toEpochMilliseconds() - 86_400_000L)).totalSeconds
            val corrected = Instant.fromEpochMilliseconds(ldt.toInstant(UtcOffset.ZERO).toEpochMilliseconds() - pre * 1000L)
            return ResolvedLocalTime(AstroTime.fromEpochMillis(corrected.toEpochMilliseconds()), pre / 60, status)
        }
        return ResolvedLocalTime(AstroTime.fromEpochMillis(inst.toEpochMilliseconds()), offsetNow / 60, status)
    }
}
