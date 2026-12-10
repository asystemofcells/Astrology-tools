package app.shashwata.shared

import kotlinx.serialization.json.*

/** A string in the requested language, and whether it fell back to English (the screen shows a notice when it did). */
data class Text(val text: String, val fellBack: Boolean)

/** Everything that is words: guide, interface strings, term definitions, names, checklists. Read from the bundled JSON. */
object Content {
    private fun load(name: String): JsonObject {
        val s = Content::class.java.getResourceAsStream("/content/$name.json") ?: error("content/$name.json is not bundled")
        return Json.parseToJsonElement(s.readBytes().toString(Charsets.UTF_8)).jsonObject
    }
    private val uiJson by lazy { JsonObject(load("ui")["strings"]!!.jsonObject + load("apps")["strings"]!!.jsonObject) }
    val guideJson by lazy { load("guide")["entries"]!!.jsonArray.map { it.jsonObject } }
    val termsJson by lazy { load("terms")["terms"]!!.jsonArray.map { it.jsonObject } }
    val namesJson by lazy { load("names")["names"]!!.jsonObject }
    val observanceNames by lazy { load("observances")["names"]!!.jsonObject }
    val checklistsJson by lazy { load("checklists")["checklists"]!!.jsonObject }
    val toolsJson by lazy { load("tools") }
    val citiesJson by lazy { load("cities")["cities"]!!.jsonArray.map { it.jsonObject } }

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
    fun tithi(num: Int, l: Lang): String {   // num 1..30
        val inP = if (num <= 15) num else num - 15; val shukla = num <= 15
        if (inP == 15) return namesJson[if (shukla) "purnima" else "amavasya"]!!.jsonObject[l.code]?.jsonPrimitive?.content ?: if (shukla) "Purnima" else "Amavasya"
        val base = names("tithi", l)?.get(inP - 1) ?: app.shashwata.engine.Names.TITHI[inP - 1]
        val pk = namesJson["paksha"]!!.jsonObject[if (shukla) "Shukla" else "Krishna"]!!.jsonObject[l.code]?.jsonPrimitive?.content ?: if (shukla) "Shukla" else "Krishna"
        return "$pk $base"
    }
    fun observance(id: String, l: Lang): String {
        val key = when (id) { "ekadashi_s", "ekadashi_k" -> "ekadashi"; "pradosh_s", "pradosh_k" -> "pradosh"; else -> id }
        return pick(observanceNames[key]?.jsonObject, l)?.text ?: id
    }
    /** Checklist for an observance id (festival, monthly or shraddha), falling back to the generic list. */
    fun checklist(id: String, l: Lang): Pair<List<String>, Boolean> {
        val key = when (id) { "ekadashi_s", "ekadashi_k" -> "ekadashi"; "pradosh_s", "pradosh_k" -> "pradosh"; "sarvapitru", "shraddha" -> "shraddha"; else -> id }
        val o = (checklistsJson[key] ?: checklistsJson["generic"])!!.jsonObject
        return pickList(o, l)!!
    }
    val cities: List<City> by lazy { citiesJson.map { City(it["id"]!!.jsonPrimitive.content, it["name"]!!.jsonPrimitive.content, it["lat"]!!.jsonPrimitive.double, it["lon"]!!.jsonPrimitive.double, it["iana"]!!.jsonPrimitive.content) } }
}
data class City(val id: String, val name: String, val lat: Double, val lon: Double, val tz: String) { fun place() = app.shashwata.engine.Place(name, lat, lon, tz) }
