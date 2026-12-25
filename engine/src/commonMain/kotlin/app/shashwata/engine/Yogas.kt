package app.shashwata.engine

import kotlinx.serialization.json.*
import kotlin.math.floor

/** One yoga from content/yogas.json. The rule is data; [Yogas.evaluate] interprets it. */
data class YogaDef(val id: String, val category: String, val nameEn: String, val nameHi: String, val rule: JsonObject,
                   val plainEn: String, val plainHi: String, val traditionEn: String, val traditionHi: String,
                   val sourceText: String, val sourceChapter: String, val sourceVerified: Boolean)

data class YogaResult(val def: YogaDef, val present: Boolean)

object Yogas {
    val all: List<YogaDef> by lazy {
        val root = Json.parseToJsonElement(YogaData.json).jsonObject
        root.getValue("yogas").jsonArray.map { e ->
            val o = e.jsonObject
            fun s(k: String, l: String) = o.getValue(k).jsonObject.getValue(l).jsonPrimitive.content
            val src = o.getValue("source").jsonObject
            YogaDef(o.getValue("id").jsonPrimitive.content, o.getValue("category").jsonPrimitive.content, s("name", "en"), s("name", "hi"),
                o.getValue("rule").jsonObject, s("plain", "en"), s("plain", "hi"), s("tradition", "en"), s("tradition", "hi"),
                src.getValue("text").jsonPrimitive.content, src.getValue("chapter").jsonPrimitive.content, src.getValue("verified").jsonPrimitive.boolean)
        }
    }

    fun evaluate(chart: Chart): List<YogaResult> { val ctx = Ctx(chart); return all.map { YogaResult(it, ctx.test(it.rule)) } }
    fun present(chart: Chart) = evaluate(chart).filter { it.present }

    /** The grahas a yoga is about, for those rules that say "any planet": without the name the yoga tells an astrologer little. */
    fun who(c: Chart, d: YogaDef): List<Graha> = when (d.rule["kind"]?.jsonPrimitive?.content) {
        "anyVargottama" -> Graha.seven.filter { Vargas.sign(c[it].lon, 9) == c[it].sign }
        "anyYogakaraka" -> Graha.seven.filter { g -> yogakaraka(c, g) }
        else -> emptyList() }
    private fun yogakaraka(c: Chart, g: Graha): Boolean { val owned = (1..12).filter { Rules.signLord[(c.lagnaSign + it - 1) % 12] == g }; return owned.any { it in listOf(4, 7, 10) } && owned.any { it == 5 || it == 9 } }

    /** Parashari graha drishti by sign distance: all grahas aspect the 7th; Mars also 4th and 8th, Jupiter 5th and 9th, Saturn 3rd and 10th. Rahu and Ketu: 5th and 9th (a school choice). */
    fun aspects(g: Graha, fromSign: Int, toSign: Int): Boolean {
        val d = ((toSign - fromSign + 12) % 12) + 1
        return d == 7 || when (g) { Graha.Mars -> d == 4 || d == 8; Graha.Jupiter -> d == 5 || d == 9; Graha.Saturn -> d == 3 || d == 10; Graha.Rahu, Graha.Ketu -> d == 5 || d == 9; else -> false }
    }

    private class Ctx(val c: Chart) {
        val kendra = listOf(1, 4, 7, 10)
        fun lord(house: Int) = Rules.signLord[(c.lagnaSign + house - 1) % 12]
        fun g(s: String) = Graha.valueOf(s)
        fun sign(x: Graha) = c.signOf(x)
        /** House of graha counted from another reference: "Lagna" or a graha name. */
        fun houseFrom(x: Graha, from: String): Int { val base = if (from == "Lagna") c.lagnaSign else sign(g(from)); return ((sign(x) - base + 12) % 12) + 1 }
        fun isBenefic(x: Graha) = when (x) {
            Graha.Jupiter, Graha.Venus, Graha.Mercury -> true
            Graha.Moon -> ((c[Graha.Moon].lon - c[Graha.Sun].lon + 360) % 360) < 180
            else -> false
        }
        fun isMalefic(x: Graha) = x == Graha.Sun || x == Graha.Mars || x == Graha.Saturn || x.isNode
        fun related(a: Graha, b: Graha): Boolean {
            if (a == b) return false
            if (sign(a) == sign(b)) return true
            if (sign(a) in Rules.ownSigns.getValue(b) && sign(b) in Rules.ownSigns.getValue(a)) return true
            return Yogas.aspects(a, sign(a), sign(b)) && Yogas.aspects(b, sign(b), sign(a))
        }
        fun strs(o: JsonObject, k: String) = o[k]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()
        fun ints(o: JsonObject, k: String) = o[k]?.jsonArray?.map { it.jsonPrimitive.int } ?: emptyList()
        fun str(o: JsonObject, k: String) = o.getValue(k).jsonPrimitive.content
        fun int(o: JsonObject, k: String) = o.getValue(k).jsonPrimitive.int

        fun test(r: JsonObject): Boolean {
            when (str(r, "kind")) {
                "all" -> return r.getValue("of").jsonArray.all { test(it.jsonObject) }
                "any" -> return r.getValue("of").jsonArray.any { test(it.jsonObject) }
                "not" -> return !test(r.getValue("of").jsonObject)
                "inHouse" -> return c.houseOf(g(str(r, "graha"))) in ints(r, "houses")
                "dignity" -> return c.dignity(g(str(r, "graha"))).name in strs(r, "any")
                "houseFrom" -> return houseFrom(g(str(r, "graha")), str(r, "from")) in ints(r, "houses")
                "occupants" -> {
                    val ex = strs(r, "exclude").map { g(it) }; val off = int(r, "offset"); val from = str(r, "from")
                    return Graha.entries.any { it !in ex && it.name != from && houseFrom(it, from) == off }
                }
                "conjunctAny" -> { val x = g(str(r, "graha")); val ex = strs(r, "exclude").map { g(it) }; return Graha.entries.any { it != x && it !in ex && sign(it) == sign(x) } }
                "conjunct" -> return sign(g(str(r, "a"))) == sign(g(str(r, "b")))
                "countIn" -> {
                    val from = r["from"]?.jsonPrimitive?.content ?: "Lagna"; val hs = ints(r, "houses")
                    return strs(r, "grahas").count { houseFrom(g(it), from) in hs } >= int(r, "min")
                }
                "kalaSarpa" -> {
                    val rahu = c[Graha.Rahu].lon
                    val rel = Graha.seven.map { (c[it].lon - rahu + 360) % 360 }
                    return rel.all { it < 180 } || rel.all { it >= 180 }
                }
                "lordsRelated" -> return related(lord(int(r, "a")), lord(int(r, "b")))
                "anyLordPair" -> { for (h1 in ints(r, "a")) for (h2 in ints(r, "b")) if (h1 != h2 && related(lord(h1), lord(h2))) return true; return false }
                "anyYogakaraka" -> return Graha.seven.any { yogakaraka(c, it) }
                "lordHouseIn" -> return c.houseOf(lord(int(r, "house"))) in ints(r, "houses")
                "lordDignity" -> return c.dignity(lord(int(r, "house"))).name in strs(r, "any")
                "anyExchange" -> {
                    val dus = listOf(6, 8, 12)
                    val seven = Graha.seven
                    for (i in seven.indices) for (j in i + 1 until seven.size) {
                        val a = seven[i]; val b = seven[j]
                        if (sign(a) in Rules.ownSigns.getValue(b) && sign(b) in Rules.ownSigns.getValue(a)) {
                            val ha = c.wholeSignHouse(sign(a) * 30.0 + 1); val hb = c.wholeSignHouse(sign(b) * 30.0 + 1)
                            val anyDus = ha in dus || hb in dus
                            if (r["excludeDusthana"]?.jsonPrimitive?.boolean == true && !anyDus) return true
                            if (r["onlyDusthana"]?.jsonPrimitive?.boolean == true && anyDus) return true
                        }
                    }
                    return false
                }
                "anyNeechaBhanga" -> return Graha.seven.any { x ->
                    if (c.dignity(x) != Dignity.Debilitated) return@any false
                    val l = Rules.signLord[sign(x)]
                    c.houseOf(l) in kendra || houseFrom(l, "Moon") in kendra
                }
                "anyVargottama" -> return Graha.seven.any { Vargas.sign(c[it].lon, 9) == c[it].sign }
                "beneficIn" -> { val from = str(r, "from"); val hs = ints(r, "houses"); return Graha.seven.any { isBenefic(it) && it.name != from && houseFrom(it, from) in hs } }
                "kartari" -> {
                    val ben = r.getValue("benefic").jsonPrimitive.boolean
                    val f: (Graha) -> Boolean = { if (ben) isBenefic(it) else isMalefic(it) }
                    return Graha.entries.any { f(it) && c.houseOf(it) == 2 } && Graha.entries.any { f(it) && c.houseOf(it) == 12 }
                }
                "allOccupied" -> return ints(r, "houses").all { h -> Graha.seven.any { c.houseOf(it) == h } }
                "signsOccupied" -> return Graha.seven.map { sign(it) }.toSet().size == int(r, "n")
                "allModality" -> return Graha.seven.all { sign(it) % 3 == int(r, "modality") }
                "beneficsInKendras" -> {
                    val ben = r.getValue("benefic").jsonPrimitive.boolean
                    return kendra.count { h -> Graha.seven.any { (if (ben) isBenefic(it) else isMalefic(it)) && c.houseOf(it) == h } } >= int(r, "count")
                }
                "beneficInAnyOf" -> return Graha.seven.any { isBenefic(it) && c.houseOf(it) in ints(r, "houses") }
                "noMaleficIn" -> return Graha.seven.none { isMalefic(it) && c.houseOf(it) in ints(r, "houses") }
                "countDignity" -> return Graha.seven.count { c.dignity(it).name in strs(r, "any") } >= int(r, "min")
                "moonWaxingAndStrong" -> return isBenefic(Graha.Moon) && c.houseOf(Graha.Moon) in listOf(1, 4, 7, 10, 5, 9)
                else -> error("unknown yoga rule kind: ${str(r, "kind")}")
            }
        }
    }
}
