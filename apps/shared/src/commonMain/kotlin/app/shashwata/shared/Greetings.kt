package app.shashwata.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*

/** Who a greeting is from: whoever uses the app writes this once. Empty until then; nobody's name is put on a card for them. */
@Serializable data class Sender(val name: String = "", val line: String = "", val contact: String = "", val place: String = "")

/** The words of the greeting cards (content/greetings.json) and the days they belong to. The pictures are drawn in apps/ui, GreetingArt. */
object Greetings {
    private val file by lazy { Json.parseToJsonElement(Bundled.text("content/greetings.json") ?: error("greetings.json is not bundled")).jsonObject }
    private val cards by lazy { file.getValue("greetings").jsonObject }
    /** Days without a greeting on purpose: mourning, Amavasya. Eclipses have none either, because no card has their name. */
    val NONE: List<String> by lazy { file.getValue("none").jsonArray.map { it.jsonPrimitive.content } }
    class Card(val id: String, private val o: JsonObject) {
        private fun s(k: String) = o.getValue(k).jsonPrimitive.content; private fun s(k: String, l: Lang) = o.getValue(k).jsonObject[l.code]?.jsonPrimitive?.content
        /** A family's own day (a birthday, a new home) instead of a day of the calendar. */
        val own get() = s("kind") == "own"; val art get() = s("art"); val tone get() = s("tone")
        /** "01-26" for a day of the civil calendar. */
        val on: String? get() = o["on"]?.jsonPrimitive?.content
        fun title(l: Lang) = s("title", l) ?: s("title", Lang.En)!!
        fun under(l: Lang) = s("under", l) ?: ""
        /** Sentences to choose from: the day's own first, where the language has one. */
        fun texts(l: Lang): List<String> = listOfNotNull(s("text", l)) + any(l)
    }
    /** Both Ekadashis of a month share one card, and so on. */
    fun idOf(observance: String) = when (observance) { "ekadashi_s", "ekadashi_k" -> "ekadashi"; "pradosh_s", "pradosh_k" -> "pradosh"; else -> observance }
    fun card(id: String): Card? = cards[idOf(id)]?.jsonObject?.let { Card(idOf(id), it) }
    val own: List<Card> by lazy { cards.keys.mapNotNull(::card).filter { it.own } }
    private val fixed: List<Card> by lazy { cards.keys.mapNotNull(::card).filter { it.on != null } }
    private fun any(l: Lang) = file.getValue("any").jsonObject.getValue(l.code).jsonArray.map { it.jsonPrimitive.content }
    fun dear(name: String, l: Lang) = file.getValue("dear").jsonObject.getValue(l.code).jsonPrimitive.content.replace("{n}", name.trim())
    /** The coming days that have a card, in date order; a festival comes before the monthly vrata it falls together with. */
    fun upcoming(alm: Almanac, from: Day, days: Int = 45): List<DateEntry> { val last = plusDays(from, days).let { (y, m, d) -> app.shashwata.engine.Civil.isoDate(y, m, d) }; val first = app.shashwata.engine.Civil.isoDate(from.first, from.second, from.third)
        val civil = fixed.flatMap { c -> listOf(from.first, from.first + 1).map { DateEntry("$it-${c.on}", c.id, "festival", c.title(alm.lang), minor = true) } }.filter { it.date in first..last }
        return (civil + alm.entries(from.first, from.second, from.third, days, withEclipses = false, minor = true).filter { card(it.id)?.own == false }.distinctBy { it.date + idOf(it.id) }.toList()).sortedWith(compareBy({ it.date }, { it.kind != "festival" })) }
    fun within(e: DateEntry, from: Day, days: Int) = plusDays(from, days).let { (y, m, d) -> e.date <= app.shashwata.engine.Civil.isoDate(y, m, d) }
    /** The message as plain words, for a chat without a picture. */
    fun words(dear: String, title: String, under: String, text: String, date: String, s: Sender): String =
        listOf(dear, listOf(title, under).filter { it.isNotBlank() }.joinToString(" "), text, date, listOf(s.name, s.line, s.contact, s.place).filter { it.isNotBlank() }.joinToString("\n")).filter { it.isNotBlank() }.joinToString("\n\n")
}

/** What the greeting page remembers on this device: the sender, their picture (a small JPEG or PNG) and the last language and shape. */
class GreetingBook(private val store: KeyValueStore) {
    var sender: Sender get() = store.get("greet.sender")?.let { runCatching { Lenient.decodeFromString<Sender>(it) }.getOrNull() } ?: Sender(); set(v) = store.put("greet.sender", Json.encodeToString(v))
    var photo: String? get() = store.get("greet.photo"); set(v) { if (v == null) store.remove("greet.photo") else store.put("greet.photo", v) }
    var lang: Lang? get() = store.get("greet.lang")?.let { Lang.of(it) }; set(v) { if (v != null) store.put("greet.lang", v.code) }
    var second: Boolean get() = store.get("greet.second") != "0"; set(v) = store.put("greet.second", if (v) "1" else "0")
    var shape: String get() = store.get("greet.shape") ?: "post"; set(v) = store.put("greet.shape", v)
}
