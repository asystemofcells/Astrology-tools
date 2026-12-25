package app.shashwata.shared

import kotlinx.serialization.json.*

/** A string in the requested language, and whether it fell back to English (the screen shows a notice when it did). */
data class Text(val text: String, val fellBack: Boolean)

/** Everything that is words: guide, interface strings, term definitions, names, checklists. Read from the bundled JSON. */
object Content {
    private fun load(name: String): JsonObject {
        val s = Bundled.text("content/$name.json") ?: error("content/$name.json is not bundled")
        return Json.parseToJsonElement(s).jsonObject
    }
    private val uiJson by lazy { JsonObject(load("ui")["strings"]!!.jsonObject + load("apps")["strings"]!!.jsonObject) }
    val guideJson by lazy { load("guide")["entries"]!!.jsonArray.map { it.jsonObject } }
    val termsJson by lazy { load("terms")["terms"]!!.jsonArray.map { it.jsonObject } }
    val namesJson by lazy { load("names")["names"]!!.jsonObject }
    val observanceNames by lazy { load("observances")["names"]!!.jsonObject }
    val checklistsJson by lazy { load("checklists")["checklists"]!!.jsonObject }
    val toolsJson by lazy { load("tools") }
    val citiesJson by lazy { load("cities")["cities"]!!.jsonArray.map { it.jsonObject } }
    private val placesJson by lazy { load("places") }
    private val calendarJson by lazy { load("calendar")["names"]!!.jsonObject }

    fun pick(o: JsonObject?, l: Lang): Text? {
        o ?: return null
        o[l.code]?.let { return Text(Brand.fill(it.jsonPrimitive.content, l), false) }
        return o["en"]?.let { Text(Brand.fill(it.jsonPrimitive.content, l), l != Lang.En) }
    }
    fun pickList(o: JsonObject?, l: Lang): Pair<List<String>, Boolean>? {
        o ?: return null
        o[l.code]?.let { return it.jsonArray.map { x -> Brand.fill(x.jsonPrimitive.content, l) } to false }
        return o["en"]?.let { it.jsonArray.map { x -> Brand.fill(x.jsonPrimitive.content, l) } to (l != Lang.En) }
    }
    /** Interface string by key. A missing key returns the key, which the content gate would have caught. */
    /** Licences of the open-source work and data inside the apps. */
    fun notices(): String = Bundled.text("content/notices.txt")!!
    fun ui(key: String, l: Lang): String = pick(uiJson[key]?.jsonObject, l)?.text ?: key
    /** True when [key] has no text in [l] and the screen is showing English instead (so it can say so). */
    fun uiFellBack(key: String, l: Lang): Boolean = uiJson[key]?.jsonObject?.get(l.code) == null && l != Lang.En
    fun tool(tool: String, key: String, l: Lang): String = pick(toolsJson["tools"]!!.jsonObject[tool]?.jsonObject?.get(key)?.jsonObject, l)?.text ?: ""
    fun generic(key: String, l: Lang): String = pick(toolsJson["generic"]!!.jsonObject[key]?.jsonObject, l)?.text ?: key

    class Term(val id: String, val category: String, val label: Map<String, String>, val definition: Map<String, String>, val guide: String?) {
        fun label(l: Lang) = label[l.code] ?: label.getValue("en")
        fun definition(l: Lang) = Text(definition[l.code] ?: definition.getValue("en"), definition[l.code] == null)
    }
    val terms: Map<String, Term> by lazy {
        termsJson.associate { t ->
            fun m(k: String) = t[k]!!.jsonObject.mapValues { it.value.jsonPrimitive.content }
            t["id"]!!.jsonPrimitive.content to Term(t["id"]!!.jsonPrimitive.content, t["category"]!!.jsonPrimitive.content, m("label"), m("definition"), t["guide"]?.jsonPrimitive?.contentOrNull)
        }
    }
    class GuideEntry(val id: String, val raw: JsonObject) {
        fun title(l: Lang) = pick(raw["t"]?.jsonObject, l)!!.text
        fun section(key: String, l: Lang) = pick(raw[key]?.jsonObject, l)
        fun list(key: String, l: Lang) = pickList(raw[key]?.jsonObject, l)
        /** Like [section] and [list], but quiet when the entry does not have that part or keeps it in another shape. */
        fun text(key: String, l: Lang) = (raw[key] as? JsonObject)?.takeIf { it["en"] is JsonPrimitive }?.let { pick(it, l) }
        fun items(key: String, l: Lang) = (raw[key] as? JsonObject)?.takeIf { it["en"] is JsonArray }?.let { pickList(it, l) }
        val sources: List<String> get() = raw["src"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()
    }
    val guide: List<GuideEntry> by lazy { guideJson.map { GuideEntry(it["id"]!!.jsonPrimitive.content, it) } }

    private fun names(key: String, l: Lang): List<String>? = namesJson[key]?.jsonObject?.get(l.code)?.takeIf { it is JsonArray }?.jsonArray?.map { it.jsonPrimitive.content }
    val RASHI_EN = listOf("Mesha", "Vrishabha", "Mithuna", "Karka", "Simha", "Kanya", "Tula", "Vrishchika", "Dhanu", "Makara", "Kumbha", "Meena")
    fun rashi(i: Int, l: Lang) = names("rashi", l)?.get(i) ?: RASHI_EN[i]
    fun nakshatra(i: Int, l: Lang) = names("nak", l)?.get(i) ?: app.shashwata.engine.Names.NAKSHATRA[i]
    fun vara(i: Int, l: Lang) = names("vara", l)?.get(i) ?: app.shashwata.engine.Names.VARA[i]
    fun month(i: Int, l: Lang) = names("month", l)?.get(i) ?: app.shashwata.engine.Names.MONTH[i]
    fun graha(g: app.shashwata.engine.Graha, l: Lang) = namesJson["planet"]!!.jsonObject[l.code]?.jsonObject?.get(g.name)?.jsonPrimitive?.content ?: g.name
    /** A dasha lord (the engine names it in English) in the chosen language. */
    fun lord(name: String, l: Lang) = app.shashwata.engine.Graha.entries.firstOrNull { it.name == name }?.let { graha(it, l) } ?: name
    fun tithi(num: Int, l: Lang): String {   // num 1..30
        val inP = if (num <= 15) num else num - 15; val shukla = num <= 15
        if (inP == 15) return namesJson[if (shukla) "purnima" else "amavasya"]!!.jsonObject[l.code]?.jsonPrimitive?.content ?: if (shukla) "Purnima" else "Amavasya"
        val base = names("tithi", l)?.get(inP - 1) ?: app.shashwata.engine.Names.TITHI[inP - 1]
        val pk = namesJson["paksha"]!!.jsonObject[if (shukla) "Shukla" else "Krishna"]!!.jsonObject[l.code]?.jsonPrimitive?.content ?: if (shukla) "Shukla" else "Krishna"
        return "$pk $base"
    }
    /** "Dwitiya" without its half of the month, 1..14. */
    fun tithiName(n: Int, l: Lang) = names("tithi", l)?.get(n - 1) ?: app.shashwata.engine.Names.TITHI[n - 1]
    fun paksha(shukla: Boolean, l: Lang) = (if (shukla) "Shukla" else "Krishna").let { namesJson["paksha"]!!.jsonObject[it]!!.jsonObject[l.code]?.jsonPrimitive?.content ?: it }
    fun observance(id: String, l: Lang): String {
        val key = when (id) { "ekadashi_s", "ekadashi_k" -> "ekadashi"; "pradosh_s", "pradosh_k" -> "pradosh"; else -> id }
        return pick(observanceNames[key]?.jsonObject, l)?.text ?: id
    }
    /** The name of one Ekadashi ("Mokshada"). Hindi writes it in its own script; Bengali and Odia keep the Latin name until a native speaker supplies them. */
    fun ekadashi(name: String, l: Lang) = ui("eka_" + name.lowercase().replace(' ', '_'), l).let { if (it.startsWith("eka_")) name else it }
    /** "Sankranti" where that word is settled; the drafted Bengali and Odia words elsewhere. */
    fun sankranti(l: Lang) = if (l == Lang.En || l == Lang.Hi) terms.getValue("sankranti").label(l) else observance("sankranti", l)
    /** Checklist for an observance id (festival, monthly or shraddha), falling back to the generic list. */
    fun checklist(id: String, l: Lang): Pair<List<String>, Boolean> {
        val key = when (id) { "ekadashi_s", "ekadashi_k", "devuthani" -> "ekadashi"; "pradosh_s", "pradosh_k" -> "pradosh"; "sarvapitru", "shraddha" -> "shraddha"; else -> id }
        val o = (checklistsJson[key] ?: checklistsJson["generic"])!!.jsonObject
        return pickList(o, l)!!
    }
    /** The 27 yogas of the panchang and the 11 karanas, in the chosen language where the names file has them. */
    fun yogaName(i: Int, l: Lang) = names("yoga", l)?.get(i) ?: app.shashwata.engine.Names.YOGA[i]
    fun karana(idx: Int, l: Lang): String { val en = app.shashwata.engine.Names.karana(idx); return namesJson["karana"]!!.jsonObject[l.code]?.jsonObject?.get(en)?.jsonPrimitive?.content ?: en }

    // ---- civil calendar names (Unicode CLDR, content/calendar.json) ----
    private fun cal(key: String, l: Lang) = calendarJson.getValue(l.code).jsonObject.getValue(key).jsonArray
    /** [m] is 1..12, [w] is 0..6 with Sunday first. */
    fun civilMonth(m: Int, l: Lang) = cal("month", l)[m - 1].jsonPrimitive.content
    fun weekday(w: Int, l: Lang) = cal("weekday", l)[w].jsonPrimitive.content
    fun weekdayShort(w: Int, l: Lang) = cal("weekdayShort", l)[w].jsonPrimitive.content
    fun longDate(y: Int, m: Int, d: Int, l: Lang) = "$d ${civilMonth(m, l)} $y"
    /** An engine stamp ("2015-12-21 01:09") as a person writes it: "21 Dec 2015, 01:09", or without the time. */
    fun stamp(t: String, l: Lang, time: Boolean = true): String { val (y, m, d) = t.take(10).split('-').map { it.toInt() }
        return shortDate(m, d, l).trimEnd('.', '॰') + " " + y + if (time && t.length > 11) ", " + t.substring(11) else "" }
    fun shortDate(m: Int, d: Int, l: Lang) = "$d ${cal("monthShort", l)[m - 1].jsonPrimitive.content}"
    /** An ISO date (yyyy-mm-dd) as a person writes it: "Sunday, 8 November 2026". */
    fun fullDate(iso: String, l: Lang): String { val (y, m, d) = iso.split('-').map { it.toInt() }
        return weekday(app.shashwata.engine.Civil.weekday(app.shashwata.engine.Civil.daysFromCivil(y, m, d)), l) + ", " + longDate(y, m, d, l) }

    // ---- review state: read from the data, never assumed ----
    private fun approved(review: JsonElement?, l: Lang): Boolean {
        val r = review as? JsonObject ?: return false; val shown = if ((r[l.code]?.jsonPrimitive?.content ?: "native-pending").startsWith("native")) "en" else l.code   // text falls back to English
        return r[shown]?.jsonPrimitive?.content == "approved"
    }
    private val termById by lazy { termsJson.associateBy { it["id"]!!.jsonPrimitive.content } }
    private val checklistReview by lazy { load("checklists")["review"] }
    /** True once she has approved the text (its `review` entry says "approved"). Until then every screen that shows it carries one short note. */
    fun termReviewed(id: String, l: Lang) = approved(termById[id]?.get("review"), l)
    fun guideReviewed(id: String, l: Lang) = approved(guide.firstOrNull { it.id == id }?.raw?.get("review"), l)
    /** Tables whose rules or citations nobody has yet compared with a printed source (STATUS.md, "Needs a person"). Take an id out once it is done. */
    private val UNCHECKED_RULES = setOf("yogas", "lalkitab", "mangal", "matching")
    fun rulesChecked(panel: String) = panel !in UNCHECKED_RULES
    fun checklistReviewed(l: Lang) = approved(checklistReview, l)
    private val greetingReview by lazy { load("greetings")["review"] }
    /** Bengali and Odia greetings are shown as written, so only their own approval counts. */
    fun greetingsReviewed(l: Lang) = (greetingReview as? JsonObject)?.get(l.code)?.jsonPrimitive?.content == "approved"

    /** The 25 cities the site and the fixtures use, then the Natural Earth places (content/places.json): India first, then by size. */
    val cities: List<City> by lazy {
        fun strings(e: JsonElement?) = (e as? JsonArray)?.map { it.jsonPrimitive.content } ?: emptyList()
        fun names(o: JsonObject?) = (o?.get("names") as? JsonObject)?.mapValues { it.value.jsonPrimitive.content } ?: emptyMap()
        val extra = placesJson["base"]!!.jsonObject
        citiesJson.map { c -> val id = c["id"]!!.jsonPrimitive.content; val x = extra[id] as? JsonObject
            City(id, c["name"]!!.jsonPrimitive.content, c["lat"]!!.jsonPrimitive.double, c["lon"]!!.jsonPrimitive.double, c["iana"]!!.jsonPrimitive.content, x?.get("country")?.jsonPrimitive?.content ?: "", "", names(x), strings(x?.get("alt"))) } +
        placesJson["places"]!!.jsonArray.map { e -> val c = e.jsonObject
            City(c["id"]!!.jsonPrimitive.content, c["name"]!!.jsonPrimitive.content, c["lat"]!!.jsonPrimitive.double, c["lon"]!!.jsonPrimitive.double, c["iana"]!!.jsonPrimitive.content,
                c["country"]!!.jsonPrimitive.content, c["region"]?.jsonPrimitive?.content ?: "", names(c), strings(c["alt"])) }
    }
    const val DEFAULT_CITY = "indore"
    private val cityById by lazy { cities.associateBy { it.id } }
    /** The city with this id, or the default when the id is not known (for example after an update of the list). */
    fun city(id: String?): City = cityById[id] ?: cityById.getValue(DEFAULT_CITY)
    /** Cities whose name in any language, or an everyday spelling, starts with [q]; then those that contain it. */
    fun findCities(q: String, limit: Int = 8): List<City> {
        val n = Search.normalise(q); if (n.isEmpty()) return emptyList()
        fun rank(c: City): Int { val k = c.searchKeys; return if (k.any { it.startsWith(n) }) 0 else if (k.any { it.contains(n) }) 1 else 9 }
        return cities.map { it to rank(it) }.filter { it.second < 9 }.sortedBy { it.second }.take(limit).map { it.first }
    }
}
data class City(val id: String, val name: String, val lat: Double, val lon: Double, val tz: String, val country: String = "", val region: String = "", val names: Map<String, String> = emptyMap(), val alt: List<String> = emptyList()) {
    fun label(l: Lang) = names[l.code] ?: name
    /** Where it is, for telling two places apart in a list. */
    val where: String get() = listOf(region, country).filter { it.isNotEmpty() && it != name }.joinToString(", ")
    /** [where] with India written in the language on screen; other countries and the regions have English names only. */
    fun whereIn(l: Lang) = when (l) { Lang.Hi -> "भारत"; Lang.Bn -> "ভারত"; Lang.Or -> "ଭାରତ"; else -> "India" }.let { india -> listOf(region, if (country == "India") india else country).filter { it.isNotEmpty() && it != name }.joinToString(", ") }
    val searchKeys: List<String> by lazy { (listOf(name) + names.values + alt).map { Search.normalise(it) } }
    fun place(l: Lang = Lang.En) = app.shashwata.engine.Place(label(l), lat, lon, tz)
}
