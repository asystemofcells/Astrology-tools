@file:OptIn(ExperimentalJsExport::class)
package app.shashwata.engine

import kotlinx.serialization.json.*
import kotlin.math.floor

/**
 * The browser surface of the engine, used by the site's tools and the embeddable widget. Every function takes plain numbers and strings
 * and returns a JSON string, so the page needs no knowledge of Kotlin types. No network access: everything is computed in the page.
 * Times are given as epoch milliseconds (`ms`) and as local text at the place (`local`).
 */
@JsExport
object ShashwataEngine {
    private val panchang by lazy { Panchang() }
    private val festivals by lazy { Festivals(panchang) }

    private fun place(name: String, lat: Double, lon: Double, tz: String) = Place(name, lat, lon, tz)
    private fun at(p: Place, t: AstroTime) = buildJsonObject { put("ms", t.epochMillis); put("local", p.localText(t)) }
    private fun win(p: Place, w: Window) = buildJsonObject { put("start", at(p, w.start)); put("end", at(p, w.end)) }
    private fun millis(y: Int, m: Int, d: Int) = AstroTime.fromEpochMillis(Civil.daysFromCivil(y, m, d) * 86_400_000L)

    fun version(): String = "engine-js 1"

    /** One day's Panchang at a place. */
    fun panchang(y: Int, m: Int, d: Int, lat: Double, lon: Double, tz: String, name: String): String {
        val p = place(name, lat, lon, tz)
        val r = try { panchang.compute(y, m, d, p) } catch (e: Exception) { return buildJsonObject { put("error", e.message ?: "no sunrise") }.toString() }
        return buildJsonObject {
            put("date", Civil.isoDate(y, m, d)); put("weekday", r.weekday); put("vara", r.vara)
            put("sunrise", at(p, r.sunrise)); put("sunset", at(p, r.sunset)); put("nextSunrise", at(p, r.nextSunrise))
            put("tithi", buildJsonObject { put("num", r.tithi.num); put("inPaksha", r.tithi.inPaksha); put("paksha", r.tithi.paksha); put("name", r.tithi.name); put("start", at(p, r.tithi.start)); put("end", at(p, r.tithi.end)) })
            put("nakshatra", buildJsonObject { put("idx", r.nakshatra.idx); put("name", r.nakshatra.name); put("pada", r.nakshatra.pada); put("lord", r.nakshatra.lord); put("end", at(p, r.nakshatra.end)) })
            put("yoga", buildJsonObject { put("idx", r.yoga.idx); put("name", r.yoga.name); put("end", at(p, r.yoga.end)) })
            put("karana", buildJsonObject { put("idx", r.karana.idx); put("name", r.karana.name); put("vishti", r.karana.vishti); put("end", at(p, r.karana.end)) })
            put("moonRashi", r.moonRashi); put("sunRashi", r.sunRashi)
            put("month", buildJsonObject { put("idx", r.month.idx); put("name", r.month.name); put("adhik", r.month.adhik) })
            put("rahuKaal", win(p, r.rahuKaal)); put("yamaganda", win(p, r.yamaganda)); put("gulika", win(p, r.gulika)); put("brahmaMuhurta", win(p, r.brahmaMuhurta))
            r.abhijit?.let { put("abhijit", win(p, it)) }
        }.toString()
    }

    /** Festivals, monthly vratas and sankrantis between two civil dates. */
    fun observances(y0: Int, m0: Int, d0: Int, y1: Int, m1: Int, d1: Int, lat: Double, lon: Double, tz: String, name: String): String {
        val p = place(name, lat, lon, tz); val a = millis(y0, m0, d0); val b = millis(y1, m1, d1)
        fun o(x: Observance) = buildJsonObject { put("id", x.id); put("date", x.date); put("rule", x.rule); put("tithi", x.tithi); put("month", x.month); x.name?.let { put("name", it) }; x.alt?.let { put("alt", it) }; if (x.minor) put("minor", true); put("window", win(p, x.window)) }
        return buildJsonObject {
            put("festivals", JsonArray(festivals.between(a, b, p).map(::o)))
            put("monthly", JsonArray(festivals.monthly(a, b, p).map(::o)))
            put("sankrantis", JsonArray(festivals.sankrantis(a, b, p).map { buildJsonObject { put("rashi", it.rashi); put("date", it.date); put("afterSunset", it.afterSunset); put("instant", at(p, it.instant)) } }))
        }.toString()
    }

    /**
     * The times that matter on the day of one observance, asked for when a visitor opens it: the time of worship its rule goes by, moonrise, Bhadra,
     * and for an Ekadashi the time in which the fast is broken. [fromMs] and [toMs] are its window as [observances] gave it. The same rules as
     * `Almanac.times` in the apps; `flags` names what is unusual this year.
     */
    fun observanceTimes(y: Int, m: Int, d: Int, id: String, rule: String, fromMs: Double, toMs: Double, lat: Double, lon: Double, tz: String, name: String): String {
        val p = place(name, lat, lon, tz); val day = festivals.dayInfo(y, m, d, p); val from = AstroTime.fromEpochMillis(fromMs.toLong()); val to = AstroTime.fromEpochMillis(toMs.toLong())
        val lines = ArrayList<JsonObject>(); val flags = ArrayList<String>()
        fun line(key: String, start: AstroTime, end: AstroTime? = null) { lines += buildJsonObject { put("key", key); put("start", at(p, start)); end?.let { put("end", at(p, it)) } } }
        fun meet(w: Window): Window { val a = if (w.start.ut > from.ut) w.start else from; val b = if (w.end.ut < to.ut) w.end else to; return if (b.ut - a.ut > 5.0 / 1440) Window(a, b) else w }
        when (rule) {
            "pradosh" -> meet(day.pradosh).let { line("pradosh", it.start, it.end) }
            "nishita" -> line("nishita", day.nishita.start, day.nishita.end)
            "madhyahna" -> meet(day.madhyahna).let { line("madhyahna", it.start, it.end) }
            "aparahna" -> meet(day.aparahna).let { line("aparahna", it.start, it.end) }
            "purvahna" -> meet(day.purvahna).let { line("purvahna", it.start, it.end) }
            "moonrise" -> panchang.moonrise(day.rise, p)?.let { line("moonrise", it) }
            "ekadashi" -> {
                val end = panchang.tithiAt(to.addDays(0.01)).end; val hari = to.addDays((end.ut - to.ut) / 4); val a = if (hari.ut > day.nextRise.ut) hari else day.nextRise
                if (end.ut - a.ut > 5.0 / 1440) line("parana", a, end) else line("parana_after", day.nextRise)
                if (hari.ut > day.nextRise.ut) line("hari_vasara", hari)
                if (from.ut > day.rise.ut) flags += if (to.ut > day.nextRise.ut) "early" else "short"
            }
        }
        if (id == "chhath") { line("sunset", day.set); line("next_sunrise", day.nextRise) }
        if (id == "rakshabandhan" || id == "holika") {
            val b = panchang.limbs(panchang.compute(y, m, d, p)).bhadra; b.forEach { line("bhadra", it.start, it.end) }
            if (id == "holika" && b.any { it.start.ut <= day.pradosh.start.ut + 5.0 / 1440 && it.end.ut >= day.pradosh.end.ut - 5.0 / 1440 }) flags += "bhadra_all"
        }
        return buildJsonObject { put("lines", JsonArray(lines)); put("flags", JsonArray(flags.map { JsonPrimitive(it) })) }.toString()
    }

    fun pitruPaksha(year: Int, lat: Double, lon: Double, tz: String, name: String): String {
        val p = place(name, lat, lon, tz)
        return JsonArray(festivals.pitruPaksha(year, p).map { buildJsonObject { put("label", it.label); put("tithi", it.tithi); it.date?.let { d -> put("date", d) }; put("window", win(p, it.window)) } }).toString()
    }

    /** Eclipses between two years, with the part that can be seen from the place (`seen`), if any. `visible` only asks about the middle. */
    fun eclipses(fromYear: Int, toYear: Int, lat: Double, lon: Double, tz: String, name: String): String {
        val p = place(name, lat, lon, tz); val e = Eclipses(); val a = millis(fromYear, 1, 1); val b = millis(toYear + 1, 1, 1)
        val all = (e.lunar(a, b, p) + e.solar(a, b, p)).sortedBy { it.peak.ut }
        return JsonArray(all.map { buildJsonObject { put("solar", it.solar); put("kind", it.kind.name); put("visible", it.visible); put("magnitude", it.magnitude); put("obscuration", it.obscuration); put("peak", at(p, it.greatest)); it.contact?.let { w -> put("contact", win(p, w)) }; it.seen?.let { w -> put("seen", win(p, w)) }; it.sutak?.let { w -> put("sutak", at(p, w.start)) } } }).toString()
    }

    /** Where a past tithi falls in [targetYear]: pass the original date and place; [rule] is sunrise, aparahna (shraddha) or pradosh. */
    fun tithiAnniversary(y: Int, m: Int, d: Int, hh: Int, mm: Int, lat: Double, lon: Double, tz: String, name: String, targetYear: Int, rule: String): String {
        val p = place(name, lat, lon, tz)
        val r = TithiAnniversaries(festivals).find(y, m, d, hh, mm, p, targetYear, rule)
        return buildJsonObject {
            put("originalTithi", r.tithi); put("originalMonth", r.monthName); put("originalAdhik", r.adhik); put("timeStatus", r.status.name)
            put("paksha", r.paksha); put("tithiInPaksha", r.tithiInPaksha)
            put("dates", JsonArray(r.dates.map { buildJsonObject { put("date", it.date); put("month", it.monthName); put("window", win(p, it.window)) } }))
        }.toString()
    }

    private fun grahaJson(c: Chart, g: Graha) = buildJsonObject {
        val p = c[g]
        put("graha", g.name); put("lon", p.lon); put("sign", p.sign); put("deg", p.degreeInSign); put("house", c.houseOf(g)); put("nakshatra", p.nakshatra); put("pada", p.pada)
        put("retrograde", p.retrograde); put("speed", p.speed); put("dignity", c.dignity(g).name); put("d9", Vargas.sign(p.lon, 9)); put("d10", Vargas.sign(p.lon, 10))
        val kp = Kp.lords(p.lon); put("kp", buildJsonArray { add(kp.star.name); add(kp.sub.name); add(kp.subSub.name) })
    }

    /** A birth chart: planets, lagna, Navamsa, Vimshottari maha and antar dashas, yogas present, Mangal dosha. [ayanamsa] is lahiri, raman, krishnamurti or true_chitrapaksha. */
    fun kundali(y: Int, m: Int, d: Int, hh: Int, mm: Int, lat: Double, lon: Double, tz: String, name: String, ayanamsa: String, trueNode: Boolean, houseSystem: String): String {
        val p = place(name, lat, lon, tz); val r = LocalTime.resolve(tz, y, m, d, hh, mm)
        val ay = when (ayanamsa) { "raman" -> Ayanamsa.Raman; "krishnamurti" -> Ayanamsa.Krishnamurti; "true_chitrapaksha" -> Ayanamsa.TrueChitrapaksha; else -> Ayanamsa.Lahiri }
        val hs = when (houseSystem) { "equal" -> HouseSystem.Equal; "sripati", "porphyry" -> HouseSystem.Sripati; "placidus" -> HouseSystem.Placidus; else -> HouseSystem.WholeSign }
        val c = Chart(r.instant, p, ChartSettings(ay, trueNode, hs))
        val moon = c[Graha.Moon]; val jm = Vimshottari.janma(moon.lon)
        val tree = Dashas.vimshottari.tree(r.instant, Names.NAKSHATRA_LORD.indexOf(jm.lord), 1 - jm.balanceYears / Names.DASHA_YEARS.getValue(jm.lord), 2)
        fun dp(x: DashaPeriod): JsonObject = buildJsonObject { put("lord", x.lord); put("start", at(p, x.start)); put("end", at(p, x.end)); if (x.sub.isNotEmpty()) put("sub", JsonArray(x.sub.map(::dp))) }
        val dasha = Dashas.running(tree, AstroTime.fromEpochMillis(kotlin.js.Date.now().toLong()))
        val md = Matching.mangalDosha(c)
        return buildJsonObject {
            put("utcMs", r.instant.epochMillis); put("timeStatus", r.status.name); put("offsetMinutes", r.offsetMinutes)
            put("ayanamsa", c.ayanamsaValue); put("lagna", c.lagna); put("lagnaSign", c.lagnaSign); put("lagnaD9", Vargas.sign(c.lagna, 9))
            put("grahas", JsonArray(Graha.entries.map { grahaJson(c, it) }))
            put("moon", buildJsonObject { put("nakshatra", jm.nakshatra); put("pada", jm.pada); put("rashi", jm.rashi); put("dashaLord", jm.lord); put("balanceYears", jm.balanceYears) })
            put("vimshottari", JsonArray(tree.map(::dp)))
            put("running", JsonArray(dasha.map { buildJsonObject { put("level", it.level); put("lord", it.lord) } }))
            put("yogas", JsonArray(Yogas.present(c).map { JsonPrimitive(it.def.id) }))
            put("mangalDosha", buildJsonObject { put("fromLagna", md.fromLagna); put("fromMoon", md.fromMoon); put("fromVenus", md.fromVenus); put("cancellations", JsonArray(md.cancellations.map { JsonPrimitive(it) })); put("effective", md.effective) })
        }.toString()
    }

    /** Ashtakoot and Dashakoot from the two Moon longitudes (sidereal degrees). */
    fun matching(boyMoon: Double, girlMoon: Double): String {
        val b = Matching.Person(boyMoon); val g = Matching.Person(girlMoon)
        val a = Matching.ashtakoot(b, g)
        return buildJsonObject {
            put("total", a.total); put("max", a.max)
            put("koota", JsonArray(a.koota.map { buildJsonObject { put("name", it.name); put("score", it.score); put("max", it.max); put("note", it.note) } }))
            put("dashakoot", JsonArray(Matching.dashakoot(b, g).map { buildJsonObject { put("name", it.name); put("ok", it.ok); put("note", it.note) } }))
        }.toString()
    }

    /** Sade Sati and dhaiya windows for a Moon sign (0 = Mesha) between two years. */
    fun sadeSati(moonSign: Int, fromYear: Int, toYear: Int, lat: Double, lon: Double, tz: String): String {
        val p = place("", lat, lon, tz)
        return JsonArray(SadeSati.windows(moonSign, millis(fromYear, 1, 1), millis(toYear + 1, 1, 1)).map { buildJsonObject { put("phase", it.phase.name); put("sign", it.sign); put("from", at(p, it.from)); put("to", at(p, it.to)) } }).toString()
    }

    /** Choghadiya and hora for the Hindu day that contains local noon of a civil date. */
    fun muhurta(y: Int, m: Int, d: Int, lat: Double, lon: Double, tz: String, name: String): String {
        val p = place(name, lat, lon, tz); val noon = LocalTime.resolve(tz, y, m, d, 12, 0).instant
        val day = DayContext(noon, p, panchang)
        return buildJsonObject {
            put("weekday", day.weekday)
            put("choghadiya", JsonArray(Muhurta.choghadiya(day).map { buildJsonObject { put("name", it.name); put("night", it.night); put("nature", Muhurta.CHOGHADIYA_NATURE.getValue(it.name)); put("start", at(p, it.start)); put("end", at(p, it.end)) } }))
            put("hora", JsonArray(Muhurta.horas(day).map { buildJsonObject { put("lord", it.lord.name); put("start", at(p, it.start)); put("end", at(p, it.end)) } }))
        }.toString()
    }

    /** Tarabala and Chandrabala for a birth Moon longitude on a date. */
    fun dayStrength(birthMoon: Double, y: Int, m: Int, d: Int, lat: Double, lon: Double, tz: String): String {
        val r = panchang.compute(y, m, d, place("", lat, lon, tz)); val bm = Matching.Person(birthMoon)
        val t = Muhurta.tarabala(bm.nakshatra, r.nakshatra.idx)
        return buildJsonObject { put("tara", t.name); put("taraFavourable", t.favourable); put("chandrabala", Muhurta.chandrabala(bm.rashi, r.moonRashi)); put("moonRashi", r.moonRashi); put("nakshatra", r.nakshatra.idx) }.toString()
    }
}
