package app.shashwata.shared

import app.shashwata.engine.*

/** One local notification to schedule. [atMillis] is a UTC instant; [key] is stable so a reschedule replaces instead of duplicating. */
data class Reminder(val key: String, val atMillis: Long, val title: String, val body: String)

/**
 * Pure planning of notifications: no clock, no system calls, so it is tested on any machine. The platform layer (Android AlarmManager,
 * desktop system tray) only has to deliver what this returns.
 */
object Reminders {
    private val mapper = TithiAnniversaries()
    /** Reminder for each observance at [hour]:00 local time on the morning of its date. */
    fun forObservances(obs: List<Observance>, place: Place, lang: Lang, hour: Int, nowMillis: Long): List<Reminder> = obs.mapNotNull { o ->
        val (y, m, d) = o.date.split('-').map { it.toInt() }
        val at = LocalTime.resolve(place.tzId, y, m, d, hour, 0).instant.epochMillis
        if (at <= nowMillis) null else Reminder("obs/${o.id}/${o.date}", at, Content.observance(o.id, lang), Content.fullDate(o.date, lang))
    }
    /** Yearly reminders for people: the day before and on the day, at [hour]. */
    fun forPeople(people: List<Person>, cities: Map<String, City>, year: Int, lang: Lang, hour: Int, nowMillis: Long): List<Reminder> {
        val out = ArrayList<Reminder>()
        for (p in people.filter { it.remind }) {
            val place = (cities[p.placeId] ?: continue).place()
            val rule = if (p.kind == "death") "aparahna" else "sunrise"
            val r = mapper.find(p.y, p.m, p.d, p.hh, p.mm, place, year, rule)
            for (a in r.dates) {
                val (y, m, d) = a.date.split('-').map { it.toInt() }
                val day = LocalTime.resolve(place.tzId, y, m, d, hour, 0).instant.epochMillis
                val eve = day - 86_400_000L
                val label = Content.tithi(r.tithi, lang)
                for ((suffix, at) in listOf("eve" to eve, "day" to day)) if (at > nowMillis)
                    out += Reminder("person/${p.id}/${a.date}/$suffix", at, p.name + " · " + Content.ui(if (p.kind == "death") "death_anniv" else "birthday", lang),
                        Content.ui(if (suffix == "eve") "reminder_eve" else "reminder_day", lang) + ", " + Content.shortDate(m, d, lang) + " · " + label)
            }
        }
        return out.sortedBy { it.atMillis }
    }
}

/** Decides which planned reminders are due now and remembers that they were shown, so each is delivered once even if the app restarts. */
class ReminderRunner(private val store: KeyValueStore) {
    /** Reminders whose time has come, no more than [graceMillis] late (a laptop asleep overnight still shows this morning's, not last week's). */
    fun due(plan: List<Reminder>, nowMillis: Long, graceMillis: Long = 6 * 3_600_000L): List<Reminder> {
        val out = plan.filter { it.atMillis <= nowMillis && nowMillis - it.atMillis <= graceMillis && store.get("fired/${it.key}") == null }
        out.forEach { store.put("fired/${it.key}", nowMillis.toString()) }
        return out
    }
    /** Plan for the next [days] days: festivals and vratas at the place, plus the yearly reminders of saved people. */
    fun plan(alm: Almanac, people: List<Person>, lang: Lang, hour: Int, today: Triple<Int, Int, Int>, nowMillis: Long, days: Int = 3, observances: Boolean = true): List<Reminder> {
        val cities = Content.cities.associateBy { it.id }
        // include the day before so a reminder that fell a few hours ago is still in the plan
        val (y, m, d) = Civil.civilFromDays(Civil.daysFromCivil(today.first, today.second, today.third) - 1)
        val obs = if (!observances) emptyList() else Reminders.forObservances(alm.observances(y, m, d, days + 1), alm.place, lang, hour, Long.MIN_VALUE)
        val ppl = Reminders.forPeople(people, cities, today.first, lang, hour, Long.MIN_VALUE) + if (today.second == 12) Reminders.forPeople(people, cities, today.first + 1, lang, hour, Long.MIN_VALUE) else emptyList()
        return (obs + ppl).sortedBy { it.atMillis }
    }
}
