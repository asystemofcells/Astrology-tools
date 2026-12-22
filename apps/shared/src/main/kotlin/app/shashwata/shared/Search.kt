package app.shashwata.shared

import java.text.Normalizer
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Retrieval over the guide and the terms, for "Ask what this means". Retrieval only: it shows the matching entries and never writes an
 * answer. Same method as tools/content/build_index.py: normalised aliases first, then a hashed character-3-gram vector (256 int8).
 */
object Search {
    const val DIM = 256
    data class Hit(val kind: String, val id: String, val title: String, val one: String)

    fun normalise(s: String): String {
        val n = Normalizer.normalize(s, Normalizer.Form.NFKC).lowercase()
        val sb = StringBuilder()
        n.codePoints().forEach { cp ->
            val t = Character.getType(cp)
            val isMark = t == Character.NON_SPACING_MARK.toInt() || t == Character.COMBINING_SPACING_MARK.toInt() || t == Character.ENCLOSING_MARK.toInt()
            val keep = Character.isLetterOrDigit(cp) || isMark || t == Character.LETTER_NUMBER.toInt() || t == Character.OTHER_NUMBER.toInt()
            if (isMark && cp < 0x0900) return@forEach          // strip Latin diacritics only: Indic vowel signs change the word
            sb.appendCodePoint(if (keep) cp else ' '.code)
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    fun embed(text: String): ByteArray {
        val chars = (" " + normalise(text) + " ").codePoints().toArray()
        val counts = LinkedHashMap<String, Int>()
        for (i in 0 until maxOf(chars.size - 2, 1)) { val g = String(chars, i, minOf(3, chars.size - i)); counts.merge(g, 1, Int::plus) }
        val v = DoubleArray(DIM)
        for ((g, c) in counts) {
            var h = -3750763034362895579L       // 0xcbf29ce484222325 as signed
            for (b in g.toByteArray(Charsets.UTF_8)) h = (h xor (b.toLong() and 0xff)) * 0x100000001b3L
            val idx = java.lang.Long.remainderUnsigned(h, DIM.toLong()).toInt()
            v[idx] += (if ((h ushr 63) and 1L == 1L) 1 else -1) * (1 + ln(c.toDouble()))
        }
        val n = sqrt(v.sumOf { it * it }).let { if (it == 0.0) 1.0 else it }
        return ByteArray(DIM) { Math.rint(v[it] / n * 127).toInt().toByte() }
    }

    private class Item(val kind: String, val id: String, val title: Map<String, String>, val one: Map<String, String>, val text: String, val aliases: List<String>, val vec: ByteArray)
    private val items: List<Item> by lazy {
        val terms = Content.terms.values.map { t ->
            val al = t.label.values.toList() + Content.termsJson.first { it["id"].toString().trim('"') == t.id }["aliases"]!!.let { (it as kotlinx.serialization.json.JsonArray).map { a -> a.toString().trim('"') } }
            Item("term", t.id, t.label, t.definition, "${t.label["en"]} ${t.label["hi"]} ${t.definition["en"]}", al, ByteArray(0))
        }
        val guide = Content.guide.map { g ->
            fun m(k: String) = (g.raw[k] as kotlinx.serialization.json.JsonObject).mapValues { (it.value as kotlinx.serialization.json.JsonPrimitive).content }
            val al = (g.raw["alias"] as kotlinx.serialization.json.JsonArray).map { (it as kotlinx.serialization.json.JsonPrimitive).content } + m("t").values
            Item("guide", g.id, m("t"), m("one"), "${m("t")["en"]} ${m("t")["hi"] ?: ""} ${m("one")["en"]}", al, ByteArray(0))
        }
        (terms + guide).map { Item(it.kind, it.id, it.title, it.one, it.text, it.aliases, embed(it.text)) }
    }
    /** alias (normalised) to the entries that carry it, in the same shape as content/index.json. */
    val aliases: Map<String, List<Pair<String, String>>> by lazy {
        val m = LinkedHashMap<String, MutableList<Pair<String, String>>>()
        for (it in items) for (a in it.aliases) { val n = normalise(a); if (n.isNotEmpty()) { val l = m.getOrPut(n) { mutableListOf() }; if ((it.kind to it.id) !in l) l += it.kind to it.id } }
        m
    }
    fun vector(kind: String, id: String): ByteArray = items.first { it.kind == kind && it.id == id }.vec

    fun search(query: String, l: Lang, limit: Int = 8): List<Hit> {
        val n = normalise(query); if (n.isEmpty()) return emptyList()
        val exact = aliases[n].orEmpty().map { (k, i) -> items.first { it.kind == k && it.id == i } }
        val q = embed(query)
        val near = items.map { it to (0 until DIM).sumOf { i -> q[i] * it.vec[i] }.toDouble() / (127.0 * 127.0) }.filter { it.second > 0.2 }.sortedByDescending { it.second }.take(6).map { it.first }
        return (exact + near.filter { it !in exact }).take(limit).map { Hit(it.kind, it.id, it.title[l.code] ?: it.title.getValue("en"), it.one[l.code] ?: it.one.getValue("en")) }
    }
}
