package app.shashwata.engine

import kotlin.math.*

/**
 * Observance dates by tithi rule: festivals, monthly vratas, Sankranti, Pitru Paksha.
 * Port of reference/src/festivals.js. The rule for choosing the civil day when a tithi spans two days is stored per observance
 * (sunrise, udaya3, ekadashi, purvahna, madhyahna, aparahna, pradosh, nishita, arunodaya or moonrise); see docs/methods/festivals.md.
 */
data class DayInfo(
    val y: Int, val m: Int, val d: Int, val rise: AstroTime, val set: AstroTime, val nextRise: AstroTime, val len: Double,
    val purvahna: Window, val madhyahna: Window, val aparahna: Window, val pradosh: Window, val nishita: Window, val arunodaya: Window,
) { val date: String get() = Civil.isoDate(y, m, d) }

data class Observance(val id: String, val date: String, val rule: String, val tithi: Int, val window: Window, val month: String, val amantaIdx: Int, val name: String? = null, val adhik: Boolean = false,
    /** Kept on this later day by those who follow the Vaishnava rule, when it differs (Ekadashi only). */ val alt: String? = null, val minor: Boolean = false)
data class PitruDay(val label: String, val tithi: Int, val window: Window, val date: String?)
data class SankrantiEvent(val rashi: Int, val instant: AstroTime, val date: String, val afterSunset: Boolean)
/** [minor]: kept by some families or regions; listed on request and never reminded of by itself. */
data class Rule(val id: String, val m: Int, val p: Char, val n: Int, val rule: String, val minor: Boolean = false)

class Festivals(val panchang: Panchang = Panchang()) {
    private val sky = panchang.sky
    private fun tithiNo(t: AstroTime) = floor(sky.elongation(t) / 12).toInt() + 1

    fun dayInfo(y: Int, m: Int, d: Int, place: Place): DayInfo {
        val ss = panchang.sunDay(y, m, d, place) ?: error("no sunrise")
        val len = ss.set.ut - ss.rise.ut
        fun w(a: Double, b: Double) = Window(ss.rise.addDays(len * a), ss.rise.addDays(len * b))
        val night = ss.nextRise.ut - ss.set.ut; val mid = ss.set.ut + night / 2
        return DayInfo(y, m, d, ss.rise, ss.set, ss.nextRise, len,
            w(0.0, 0.2), w(0.4, 0.6), w(0.6, 0.8),
            Window(ss.set, ss.set.addDays(144.0 / 1440)),
            Window(AstroTime(mid - 24.0 / 1440), AstroTime(mid + 24.0 / 1440)),
            Window(ss.rise.addDays(-96.0 / 1440), ss.rise))
    }

    /** Minutes the tithi [T] is present inside [a, b], by 24 samples (windows are at most 3 hours). */
    private fun overlapMin(T: Int, a: AstroTime, b: AstroTime): Double {
        val n = 24; var c = 0
        for (i in 0 until n) if (tithiNo(AstroTime(a.ut + (b.ut - a.ut) * (i + 0.5) / n)) == T) c++
        return c * (b.ut - a.ut) / n * 1440
    }
    private fun overlapMin(T: Int, w: Window) = overlapMin(T, w.start, w.end)

    private fun addDays(y: Int, m: Int, d: Int, n: Int): Triple<Int, Int, Int> = Civil.civilFromDays(Civil.daysFromCivil(y, m, d) + n)

    private fun elongCross(target: Double, a: AstroTime, b: AstroTime): AstroTime {
        var lo = a.epochMillis + 60000.0; var hi = b.epochMillis - 60000.0
        var i = 0
        while (i++ < 44 && hi - lo > 500) { val mid = (lo + hi) / 2; if (sky.elongation(AstroTime.fromEpochMillis(mid.toLong())) < target) lo = mid else hi = mid }
        return AstroTime.fromEpochMillis(((lo + hi) / 2).toLong())
    }
    /** Time window of tithi [T] (1..30) inside an amanta lunar month (new moon to new moon). */
    fun tithiWindow(T: Int, month: LunarMonth) =
        Window(if (T == 1) month.start else elongCross((T - 1) * 12.0, month.start, month.end), if (T == 30) month.end else elongCross(T * 12.0, month.start, month.end))

    class Pick(val day: DayInfo, val score: Double, val days: List<DayInfo>)
    fun pickDay(T: Int, win: Window, rule: String, place: Place): Pick? {
        val (y0, m0, d0) = place.civilDate(win.start); val (y1, m1, d1) = place.civilDate(win.end)
        val nDays = (Civil.daysFromCivil(y1, m1, d1) - Civil.daysFromCivil(y0, m0, d0)).toInt()
        val days = ArrayList<DayInfo>()
        for (k in -1..min(nDays + 1, 4)) { val c = addDays(y0, m0, d0, k); days += dayInfo(c.first, c.second, c.third, place) }
        fun score(di: DayInfo): Double = when (rule) {
            "sunrise" -> if (tithiNo(di.rise) == T) 1000.0 else 0.0
            "aparahna" -> overlapMin(T, di.aparahna)
            "madhyahna" -> overlapMin(T, di.madhyahna)
            "purvahna" -> overlapMin(T, di.purvahna)
            "pradosh" -> overlapMin(T, di.pradosh)
            "nishita" -> overlapMin(T, di.nishita)
            "arunodaya" -> overlapMin(T, di.arunodaya)
            "udaya3" -> if (tithiNo(di.rise) == T) (if (tithiNo(di.rise.addDays(di.len * 0.2 - 1.0 / 86400)) == T) 1000.0 else 1.0) else if (tithiNo(di.nextRise) == T) 500.0 else 0.0
            "moonrise" -> { val mr = panchang.moonrise(di.rise, place, 1.2); if (mr != null && tithiNo(mr) == T) 1.0 else 0.0 }
            else -> 0.0
        }
        var best: DayInfo? = null; var bs = 0.0
        for (di in days) { val s = score(di); if (s > bs + 1e-9) { best = di; bs = s } }          // earliest day wins ties
        if (best == null && (rule == "sunrise" || rule == "udaya3")) {                                                     // tithi never touches a sunrise (kshaya): most daytime overlap
            for (di in days) { val s = overlapMin(T, di.rise, di.set); if (s > bs + 1e-9) { best = di; bs = s } }
        }
        return best?.let { Pick(it, bs, days) }
    }

    /**
     * The day an observance falls on. When the tithi never meets the rule's window on any day, it is the day whose sunrise has the tithi, so
     * that no festival or vrata drops out of the year. "pradosh+1" is the day after the pradosh day (Holi follows Holika Dahan).
     */
    fun observedDay(T: Int, win: Window, rule: String, place: Place): Pick? = when (rule) {
        "ekadashi" -> ekadashiDay(T, win, place)
        "pradosh+1" -> observedDay(T, win, "pradosh", place)?.let { k -> val c = addDays(k.day.y, k.day.m, k.day.d, 1); Pick(dayInfo(c.first, c.second, c.third, place), k.score, k.days) }
        else -> pickDay(T, win, rule, place) ?: pickDay(T, win, "sunrise", place)
    }

    /**
     * Ekadashi as most families keep it (Smarta): the day whose sunrise has the tithi; the second when two sunrises have it; and the day before when
     * Dwadashi would then be over by the next sunrise, because the fast is broken within Dwadashi. Compared with published lists in D-016.
     */
    private fun ekadashiDay(T: Int, win: Window, place: Place): Pick? {
        val (y0, m0, d0) = place.civilDate(win.start); val days = (-1..3).map { k -> val c = addDays(y0, m0, d0, k); dayInfo(c.first, c.second, c.third, place) }
        val at = days.indices.filter { tithiNo(days[it].rise) == T }
        val i = when { at.size >= 2 -> at[1]; at.size == 1 -> if (tithiNo(days[at[0]].nextRise) % 30 == (T + 1) % 30) at[0] else at[0] - 1
            else -> days.indexOfFirst { win.start.ut >= it.rise.ut && win.start.ut < it.nextRise.ut } }
        return days.getOrNull(i)?.let { Pick(it, 1.0, days) }
    }
    /** The Vaishnava day for the same Ekadashi, the next one: when Dashami still runs at dawn (96 minutes before sunrise) of [day], or Dwadashi has the next two sunrises. Null when it is the same. */
    private fun vaishnavaDay(T: Int, day: DayInfo, place: Place): String? { val a = addDays(day.y, day.m, day.d, 1); val b = dayInfo(a.first, a.second, a.third, place)
        return if (tithiNo(day.arunodaya.start) == T - 1 || (tithiNo(b.rise) == T + 1 && tithiNo(b.nextRise) == T + 1)) b.date else null }

    /** Observance definitions: amanta month index (0 = Chaitra), paksha S or K, tithi number within the paksha. */
    val defs = listOf(
        Rule("ugadi", 0, 'S', 1, "sunrise"), Rule("ramnavami", 0, 'S', 9, "madhyahna"), Rule("hanumanjayanti", 0, 'S', 15, "sunrise"),
        Rule("akshayatritiya", 1, 'S', 3, "udaya3"),
        Rule("gurupurnima", 3, 'S', 15, "udaya3"), Rule("nagpanchami", 4, 'S', 5, "udaya3"), Rule("rakshabandhan", 4, 'S', 15, "udaya3"),
        Rule("janmashtami", 4, 'K', 8, "nishita"), Rule("hartalika", 5, 'S', 3, "sunrise"), Rule("ganeshchaturthi", 5, 'S', 4, "madhyahna"),
        Rule("anantchaturdashi", 5, 'S', 14, "sunrise"),
        Rule("navratri", 6, 'S', 1, "sunrise"), Rule("durgaashtami", 6, 'S', 8, "sunrise"),
        Rule("mahanavami", 6, 'S', 9, "aparahna"), Rule("dussehra", 6, 'S', 10, "aparahna"), Rule("sharadpurnima", 6, 'S', 15, "nishita"),
        Rule("karwachauth", 6, 'K', 4, "moonrise"), Rule("dhanteras", 6, 'K', 13, "pradosh"), Rule("narakchaturdashi", 6, 'K', 14, "arunodaya"),
        Rule("diwali", 6, 'K', 15, "pradosh"), Rule("govardhan", 7, 'S', 1, "purvahna"), Rule("bhaidooj", 7, 'S', 2, "aparahna"),
        Rule("chhath", 7, 'S', 6, "pradosh"), Rule("devuthani", 7, 'S', 11, "ekadashi"), Rule("kartikpurnima", 7, 'S', 15, "pradosh"),
        Rule("vasantpanchami", 10, 'S', 5, "purvahna"), Rule("mahashivratri", 10, 'K', 14, "nishita"), Rule("holika", 11, 'S', 15, "pradosh"),
        Rule("holi", 11, 'S', 15, "pradosh+1"), Rule("rangpanchami", 11, 'K', 5, "sunrise"), Rule("buddhapurnima", 1, 'S', 15, "sunrise"),
        // kept by some families or regions
        Rule("sheetalaashtami", 11, 'K', 8, "sunrise", true), Rule("gangaur", 0, 'S', 3, "sunrise", true), Rule("parashurama", 1, 'S', 3, "pradosh", true),
        Rule("vatsavitri", 1, 'K', 15, "sunrise", true), Rule("rathyatra", 3, 'S', 2, "sunrise", true), Rule("hariyaliteej", 4, 'S', 3, "sunrise", true),
        Rule("kajariteej", 4, 'K', 3, "sunrise", true), Rule("rishipanchami", 5, 'S', 5, "madhyahna", true), Rule("radhaashtami", 5, 'S', 8, "sunrise", true),
        Rule("ahoiashtami", 6, 'K', 8, "pradosh", true), Rule("tulsivivah", 7, 'S', 12, "sunrise", true), Rule("kaalbhairav", 7, 'K', 8, "sunrise", true),
        Rule("dattatreya", 8, 'S', 15, "pradosh", true), Rule("rathasaptami", 10, 'S', 7, "sunrise", true),
    )
    class Monthly(val id: String, val T: Int, val rule: String, val minor: Boolean = false)
    val monthlyDefs = listOf(Monthly("ekadashi_s", 11, "ekadashi"), Monthly("ekadashi_k", 26, "ekadashi"), Monthly("purnima", 15, "sunrise"), Monthly("amavasya", 30, "sunrise"),
        Monthly("pradosh_s", 13, "pradosh"), Monthly("pradosh_k", 28, "pradosh"), Monthly("sankashti", 19, "moonrise"), Monthly("shivaratri", 29, "nishita"),
        Monthly("vinayaka", 4, "madhyahna", true), Monthly("durgashtami", 8, "sunrise", true))
    private val ekadashiS = listOf("Kamada", "Mohini", "Nirjala", "Devshayani", "Putrada", "Parsva", "Papankusha", "Prabodhini (Dev Uthani)", "Mokshada", "Pausha Putrada", "Jaya", "Amalaki")
    private val ekadashiK = listOf("Papmochani", "Varuthini", "Apara", "Yogini", "Kamika", "Aja", "Indira", "Rama", "Utpanna", "Saphala", "Shattila", "Vijaya")

    fun findMonth(idx: Int, from: AstroTime): LunarMonth? {
        var t = from
        for (i in 0 until 18) { val m = panchang.lunarMonth(t); if (m.idx == idx && !m.adhik) return m; t = m.end.addDays(3.0) }
        return null
    }
    fun monthsBetween(from: AstroTime, to: AstroTime): List<LunarMonth> {
        val res = ArrayList<LunarMonth>(); var t = from.addDays(-35.0)
        for (i in 0 until 60) { val m = panchang.lunarMonth(t); res += m; if (m.end.ut > to.ut) break; t = m.end.addDays(3.0) }
        return res
    }
    private fun inRange(di: DayInfo, from: AstroTime, to: AstroTime) = di.rise.ut >= from.ut - 1 && di.rise.ut <= to.ut + 1

    fun between(from: AstroTime, to: AstroTime, place: Place, only: List<Rule> = defs): List<Observance> {
        val out = ArrayList<Observance>()
        for (mon in monthsBetween(from, to)) {
            if (mon.adhik) continue
            for (f in only) {
                if (f.m != mon.idx) continue
                val T = if (f.p == 'S') f.n else 15 + f.n
                val win = tithiWindow(T, mon); val pk = observedDay(T, win, f.rule, place) ?: continue
                if (!inRange(pk.day, from, to)) continue
                out += Observance(f.id, pk.day.date, f.rule, T, win, mon.name, mon.idx, alt = if (f.rule == "ekadashi") vaishnavaDay(T, pk.day, place) else null, minor = f.minor)
            }
        }
        return out.sortedBy { it.date }
    }

    /** The Mondays of Shravana as the north counts it: from the day after the full moon of Ashadha to the full moon of Shravana. */
    fun shravanaMondays(from: AstroTime, to: AstroTime, place: Place): List<Observance> {
        val out = ArrayList<Observance>()
        for (mon in monthsBetween(from, to)) { if (mon.idx != 4 || mon.adhik) continue
            val before = panchang.lunarMonth(mon.start.addDays(-3.0)); val start = tithiWindow(15, before).end; val end = tithiWindow(15, mon).end; val win = Window(start, end)
            val (y, m, d) = place.civilDate(start); for (k in 0..32) { val c = addDays(y, m, d, k); if (Civil.weekday(Civil.daysFromCivil(c.first, c.second, c.third)) != 1) continue
                val di = dayInfo(c.first, c.second, c.third, place); if (di.rise.ut >= start.ut && di.rise.ut < end.ut && inRange(di, from, to)) out += Observance("shravansomvar", di.date, "weekday", 0, win, mon.name, mon.idx, minor = true) } }
        return out
    }

    fun monthly(from: AstroTime, to: AstroTime, place: Place): List<Observance> {
        val out = ArrayList<Observance>()
        for (mon in monthsBetween(from, to)) for (f in monthlyDefs) {
            val win = tithiWindow(f.T, mon); val pk = observedDay(f.T, win, f.rule, place) ?: continue
            if (!inRange(pk.day, from, to)) continue
            val pm = (mon.idx + 1) % 12           // purnimanta month, used to name Krishna paksha ekadashis
            // the two ekadashis of an Adhik month have names of their own, whichever month it doubles
            val name = when (f.id) { "ekadashi_s" -> if (mon.adhik) "Padmini" else ekadashiS[mon.idx]; "ekadashi_k" -> if (mon.adhik) "Parama" else ekadashiK[pm]; else -> null }
            out += Observance(f.id, pk.day.date, f.rule, f.T, win, mon.name, mon.idx, name, mon.adhik, if (f.rule == "ekadashi") vaishnavaDay(f.T, pk.day, place) else null, f.minor)
        }
        return out.sortedBy { it.date }
    }

    /** Sankranti observed on the civil date of the instant, or the next day if the Sun enters after sunset. */
    fun sankrantis(from: AstroTime, to: AstroTime, place: Place): List<SankrantiEvent> {
        val out = ArrayList<SankrantiEvent>(); var t = from.addDays(-2.0)
        for (k in 0 until 16) {
            val cur = floor(sky.sun(t) / 30).toInt(); val nxt = (cur + 1) % 12
            val inst = Solve.crossing(sky::sun, nxt * 30.0, t, t.addDays(33.0))
            if (inst.ut > to.ut + 2) break
            val (y, m, d) = place.civilDate(inst); val di = dayInfo(y, m, d, place)
            val after = inst.ut > di.set.ut
            val o = if (after) addDays(y, m, d, 1) else Triple(y, m, d)
            out += SankrantiEvent(nxt, inst, Civil.isoDate(o.first, o.second, o.third), after)
            t = inst.addDays(2.0)
        }
        return out.filter { it.instant.ut >= from.ut - 1 }
    }

    /** Pitru Paksha: Shukla Purnima of Bhadrapada (amanta) and Krishna 1 to 15, Shraddha day chosen by Aparahna. */
    fun pitruPaksha(year: Int, place: Place): List<PitruDay> {
        val from = AstroTime.fromEpochMillis(Civil.daysFromCivil(year, 8, 1) * 86_400_000L)
        val mon = findMonth(5, from) ?: return emptyList()
        val out = ArrayList<PitruDay>()
        for (n in 0..15) {
            val T = if (n == 0) 15 else 15 + n
            val win = tithiWindow(T, mon); val pk = pickDay(T, win, "aparahna", place)
            out += PitruDay(if (n == 0) "Purnima" else if (n == 15) "Amavasya" else n.toString(), T, win, pk?.day?.date)
        }
        return out
    }
}
