package app.shashwata.shared

import app.shashwata.engine.*

/** One local notification to schedule. [atMillis] is a UTC instant; [key] is stable so a reschedule replaces instead of duplicating. */
data class Reminder(val key: String, val atMillis: Long, val title: String, val body: String)

/** Which observances a person is reminded of and when: the evening before at seven, the morning at [hour], or both. */
data class ReminderChoice(val festivals: Boolean, val ekadashi: Boolean, val vrata: Boolean, val other: Boolean, val whenWord: String, val hour: Int, val bells: Map<String, Boolean> = emptyMap()) {
    val eve get() = whenWord != "day"; val day get() = whenWord != "eve"
    /** A bell on one observance's own page counts more than the switch for its kind. */
    fun wants(e: DateEntry): Boolean = bells[bellId(e.id)] ?: when (e.kind) { "festival" -> festivals && !e.minor || ekadashi && e.rule == "ekadashi"; "vrata" -> if (bellId(e.id) == "ekadashi") ekadashi else vrata && !e.minor
        "sankranti" -> other && !e.minor; "eclipse" -> other && e.seen; "pitru" -> other && e.from > 0 && e.label.isNotEmpty(); else -> false }
    companion object {
        fun bellId(id: String) = when (id) { "ekadashi_s", "ekadashi_k", "devuthani" -> "ekadashi"; "pradosh_s", "pradosh_k" -> "pradosh"; else -> id }
        fun from(s: Settings, bells: Bells) = ReminderChoice(s.remindObservances, s.remindEkadashi, s.remindVrata, s.remindOther, s.remindWhen, s.reminderHour, bells.all())
    }
}
/** The bells people set on single observances. */
class Bells(private val store: KeyValueStore) {
    fun all(): Map<String, Boolean> = store.get("bells")?.split(',')?.filter { it.length > 1 }?.associate { it.drop(1) to (it[0] == '+') } ?: emptyMap()
    fun set(id: String, on: Boolean) { val m = all() + (ReminderChoice.bellId(id) to on); store.put("bells", m.entries.joinToString(",") { (if (it.value) "+" else "-") + it.key }) }
}

/**
 * Pure planning of notifications: no clock, no system calls, so it is tested on any machine. The platform layer (Android AlarmManager,
 * iOS notification requests, the desktop's notification area) only has to deliver what this returns.
 */
object Reminders {
    private fun at(place: Place, t: Day, h: Int) = LocalTime.resolve(place.tzId, t.first, t.second, t.third, h, 0).instant.epochMillis
    private const val EVENING = 19

    fun forEntries(entries: List<DateEntry>, place: Place, lang: Lang, c: ReminderChoice, h24: Boolean = true, /** one more sentence for an observance, such as when its fast is broken */ more: (DateEntry) -> String = { "" }): List<Reminder> = entries.filter(c::wants).flatMap { e ->
        val d = dayOf(e.date); val until = if (e.to > 0 && e.rule != "weekday" && e.id != "holi") Content.ui("tithi_until", lang).replace("{n}", localHm(place, AstroTime.fromEpochMillis(e.to), d, lang, h24)) else e.detail; val extra = more(e)
        fun one(suffix: String, ms: Long, word: String) = Reminder("obs/${e.id}/${e.date}/$suffix", ms, Content.ui(word, lang) + ": " + e.label, listOf(Content.fullDate(e.date, lang), until, extra).filter { it.isNotEmpty() }.joinToString(". "))
        listOfNotNull(if (c.eve) one("eve", at(place, plusDays(d, -1), EVENING), "tomorrow") else null, if (c.day) one("day", at(place, d, c.hour), "today") else null) }

    /** Yearly reminders for people, at [home]: the day before and on the day, at [hour]; for a shraddha also its day in Pitru Paksha. */
    fun forPeople(people: List<Person>, home: Place, today: Day, lang: Lang, hour: Int, dates: FamilyDates = FamilyDates()): List<Reminder> = people.filter { it.remind }.flatMap { p ->
        val word = Content.ui(if (p.kind == "death") "death_anniv" else "birthday", lang); val tithi = Content.tithi(dates.lunar(p).second, lang)
        (dates.next(p, plusDays(today, -1), home, 2).map { it to word } + listOfNotNull(dates.pitru(p, plusDays(today, -1), home)?.let { it to Content.ui("in_pitru", lang) })).flatMap { (iso, what) -> val d = dayOf(iso)
            listOf("eve" to plusDays(d, -1), "day" to d).map { (suffix, on) -> Reminder("person/${p.id}/$iso/$suffix", at(home, on, hour), p.name + " · " + what,
                Content.ui(if (suffix == "eve") "reminder_eve" else "reminder_day", lang) + ", " + Content.shortDate(d.second, d.third, lang) + " · " + tithi) } } }.sortedBy { it.atMillis }

    /** Everything due from a day ago (so that a reminder that fell a few hours back is still known) to [days] ahead, soonest first. */
    fun plan(alm: Almanac, people: List<Person>, c: ReminderChoice, today: Day, days: Int, h24: Boolean = true): List<Reminder> { val y = plusDays(today, -1); val end = at(alm.place, plusDays(today, days), 23)
        val obs = if (c.festivals || c.ekadashi || c.vrata || c.other || c.bells.values.any { it }) forEntries(alm.entries(y.first, y.second, y.third, days + 2, withEclipses = c.other, minor = c.bells.values.any { it }), alm.place, alm.lang, c, h24) { e -> if (e.rule == "ekadashi") alm.times(e, h24).lastOrNull()?.let { Content.ui(it.key, alm.lang) + ": " + it.text } ?: "" else "" } else emptyList()
        return (obs + forPeople(people, alm.place, today, alm.lang, c.hour)).filter { it.atMillis <= end }.sortedBy { it.atMillis } }
}

/** Decides which planned reminders are due now and remembers that they were shown, so each is delivered once even if the app restarts. */
class ReminderRunner(private val store: KeyValueStore) {
    /** Reminders whose time has come, no more than [graceMillis] late (a laptop asleep overnight still shows this morning's, not last week's). */
    fun due(plan: List<Reminder>, nowMillis: Long, graceMillis: Long = 6 * 3_600_000L): List<Reminder> {
        val out = plan.filter { it.atMillis <= nowMillis && nowMillis - it.atMillis <= graceMillis && !shown(it.key) }
        out.forEach { mark(it.key, nowMillis) }
        return out
    }
    fun shown(key: String) = fired().any { it.first == key }
    /** Kept in one line of the store and only for ten days, so the file does not grow for ever. */
    fun mark(key: String, nowMillis: Long) { store.put("fired", (fired().filter { nowMillis - it.second < 10 * 86_400_000L && it.first != key } + (key to nowMillis)).joinToString("\n") { it.first + "\t" + it.second }) }
    private fun fired(): List<Pair<String, Long>> = store.get("fired")?.split('\n')?.mapNotNull { l -> val p = l.split('\t'); if (p.size == 2) p[1].toLongOrNull()?.let { p[0] to it } else null } ?: emptyList()
}
