package app.shashwata.shared

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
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
        fun texts(l: Lang): List<String> = listOfNotNull(s("text", l)) + (o["more"]?.jsonObject?.get(l.code)?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()) + any(l)
        /** Offered to those who read or write one of these languages; empty for everybody. */
        val langs: List<String> get() = o["langs"]?.jsonArray?.map { it.jsonPrimitive.content } ?: emptyList()
    }
    /** Both Ekadashis of a month share one card, and so on. */
    fun idOf(observance: String) = when (observance) { "ekadashi_s", "ekadashi_k" -> "ekadashi"; "pradosh_s", "pradosh_k" -> "pradosh"; else -> observance }
    /** The card of a day in a list: Makar Sankranti among the Sankrantis has its own. */
    fun idOf(e: DateEntry): String = if (e.id == "sankranti" && e.sign == 9) "makarsankranti" else idOf(e.id)
    /** Other days that this entry carries with it: Chaitra Navratri begins with the new year, Guru Nanak's birthday is the full moon of Kartika. */
    fun also(e: DateEntry): List<String> = when { e.id == "ugadi" -> listOf("chaitranavratri"); e.id == "diwali" -> listOf("kalipuja"); e.id == "purnima" -> when (e.month) { 7 -> listOf("gurunanak"); 11 -> listOf("dol"); else -> emptyList() }
        e.id == "sankranti" -> when (e.sign) { 0 -> listOf("baisakhi", "panasankranti"); 2 -> listOf("raja"); 5 -> listOf("vishwakarma"); 9 -> listOf("pongal"); else -> emptyList() }; else -> emptyList() }
    /** The title of a card on one date: an Ekadashi has a name of its own, where the language has it. */
    fun title(c: Card, name: String?, l: Lang): String { if (c.id != "ekadashi" || name == null) return c.title(l); val n = Content.ekadashi(name, l).substringBefore(" ("); val word = Content.observance("ekadashi", l)
        return if (l == Lang.En) "$n Ekadashi" else if (n.any { it in 'A'..'z' }) c.title(l) else "$n $word" }
    fun card(id: String): Card? = cards[idOf(id)]?.jsonObject?.let { Card(idOf(id), it) }
    val own: List<Card> by lazy { cards.keys.mapNotNull(::card).filter { it.own } }
    private val fixed: List<Card> by lazy { cards.keys.mapNotNull(::card).filter { it.on != null } }
    private fun any(l: Lang) = file.getValue("any").jsonObject.getValue(l.code).jsonArray.map { it.jsonPrimitive.content }
    /** Ways to address a person by name, the respectful one first. */
    fun dear(l: Lang): List<String> = file.getValue("dear").jsonObject.getValue(l.code).jsonArray.map { it.jsonPrimitive.content }
    fun dear(name: String, l: Lang, way: Int = 0) = dear(l).let { it.getOrElse(way) { _ -> it[0] } }.replace("{n}", name.trim())
    /** The dates of the ancestors' fortnight, on which no other card is offered by itself. */
    private fun mourning(es: List<DateEntry>): List<ClosedRange<String>> = es.filter { it.kind == "pitru" }.groupBy { it.date.take(4) }.values.map { l -> l.minOf { it.date }..l.maxOf { it.date } }
    private val fullMoons = setOf("gurupurnima", "buddhapurnima", "sharadpurnima", "kartikpurnima", "holika", "rakshabandhan", "hanumanjayanti", "dattatreya")
    /** False for a monthly vrata in the ancestors' fortnight, an eclipse and every other day without a card. */
    fun offered(e: DateEntry, alm: Almanac): Boolean { if (card(idOf(e))?.own != false) return false; if (e.kind != "vrata" && e.kind != "sankranti") return true
        val (y, m, d) = dayOf(e.date); return m !in 9..10 || alm.entries(y, m, d, 0, withEclipses = false).none { it.kind == "pitru" } }
    /**
     * The coming days that have a card, in date order, each under the id of its card; a festival comes before the monthly vrata it falls together with. A
     * full moon with a name is not listed as a full moon as well. [langs] are the languages this person reads: some days belong to one region.
     */
    fun upcoming(alm: Almanac, from: Day, days: Int = 45, langs: Set<Lang> = setOf(alm.lang)): List<DateEntry> { fun iso(d: Day) = app.shashwata.engine.Civil.isoDate(d.first, d.second, d.third)
        val first = iso(from); val last = iso(plusDays(from, days))
        val civil = fixed.flatMap { c -> listOf(from.first, from.first + 1).map { DateEntry("$it-${c.on}", c.id, "festival", c.title(alm.lang), minor = true) } }
        // from a day before to a day after: Lohri is the eve of Makar Sankranti
        val start = plusDays(from, -1); val es = alm.entries(start.first, start.second, start.third, days + 2, withEclipses = false, minor = true); val quiet = mourning(es)
        val named = es.filter { it.id in fullMoons }.map { it.date }.toSet() + es.filter { it.id == "purnima" && also(it).any { a -> card(a)!!.isFor(langs) } }.map { it.date }; val great = es.filter { it.id == "durgaashtami" }.map { it.date }.toSet()
        val own = es.filter { e -> card(idOf(e))?.own == false && !((e.kind == "vrata" || e.kind == "sankranti") && quiet.any { e.date in it }) && !(e.id == "purnima" && e.date in named) && !(e.id == "durgashtami" && e.date in great) }.map { e -> idOf(e).let { if (it == "makarsankranti") e.copy(id = it, label = card(it)!!.title(alm.lang), kind = "festival", minor = false) else e } }
        fun more(id: String, date: String, e: DateEntry) = card(id)!!.takeIf { it.isFor(langs) }?.let { DateEntry(date, id, "festival", it.title(alm.lang).removePrefix("Happy "), from = e.from, to = e.to, minor = true) }
        val others = es.flatMap { e -> also(e).mapNotNull { more(it, e.date, e) } } + es.filter { it.sign == 9 }.mapNotNull { more("lohri", iso(plusDays(dayOf(it.date), -1)), it) }
        return (civil + own + others).filter { it.date in first..last }.distinctBy { it.date + idOf(it.id) }.sortedWith(compareBy({ it.date }, { it.kind != "festival" }, { it.minor })) }
    private fun Card.isFor(l: Set<Lang>) = langs.isEmpty() || l.any { it.code in langs }
    /** The entry whose times belong to a card on its date. */
    fun source(id: String, date: String, alm: Almanac): DateEntry? { val (y, m, d) = dayOf(date); return alm.entries(y, m, d, 0, withEclipses = false, minor = true).let { es -> es.firstOrNull { idOf(it) == id } ?: es.firstOrNull { id in also(it) } } }
    fun within(e: DateEntry, from: Day, days: Int) = plusDays(from, days).let { (y, m, d) -> e.date <= app.shashwata.engine.Civil.isoDate(y, m, d) }
    /** The message as plain words, for a chat without a picture. */
    fun words(dear: String, title: String, under: String, text: String, date: String, s: Sender): String =
        listOf(dear, listOf(title, under).filter { it.isNotBlank() }.joinToString(" "), text, date, listOf(s.name, s.line, s.contact, s.place).filter { it.isNotBlank() }.joinToString("\n")).filter { it.isNotBlank() }.joinToString("\n\n")
}

/** What someone changed on the card of one day, kept so that it is there again when they come back. Empty words and names are the card's own. */
@Serializable data class CardWords(val title: String, val under: String, val text: String)
@Serializable data class CardDraft(val art: String = "", val tone: String = "", val withDate: Boolean = false, val words: Map<String, CardWords> = emptyMap())

/** What the greeting page remembers on this device: the sender, their picture (a small PNG), the last language and shape, and the cards that were changed. */
class GreetingBook(private val store: KeyValueStore) {
    var sender: Sender get() = store.get("greet.sender")?.let { runCatching { Lenient.decodeFromString<Sender>(it) }.getOrNull() } ?: Sender(); set(v) = store.put("greet.sender", Json.encodeToString(v))
    var photo: String? get() = store.get("greet.photo"); set(v) { if (v == null) store.remove("greet.photo") else store.put("greet.photo", v) }
    /** A portrait stands in a circle; a logo is shown whole. */
    var round: Boolean get() = store.get("greet.round") != "0"; set(v) = store.put("greet.round", if (v) "1" else "0")
    var lang: Lang? get() = store.get("greet.lang")?.let { Lang.of(it) }; set(v) { if (v != null) store.put("greet.lang", v.code) }
    var second: Boolean get() = store.get("greet.second") == "1"; set(v) = store.put("greet.second", if (v) "1" else "0")
    var shape: String get() = store.get("greet.shape") ?: "post"; set(v) = store.put("greet.shape", v)
    var dear: Int get() = store.get("greet.dear")?.toIntOrNull() ?: 0; set(v) = store.put("greet.dear", v.toString())
    /** Whether the words go with the picture; null until someone has chosen. */
    var withWords: Boolean? get() = store.get("greet.words")?.let { it == "1" }; set(v) { if (v != null) store.put("greet.words", if (v) "1" else "0") }
    private inline fun <reified T> map(key: String): Map<String, T> = store.get(key)?.let { runCatching { Lenient.decodeFromString<Map<String, T>>(it) }.getOrNull() } ?: emptyMap()
    fun draft(card: String): CardDraft = map<CardDraft>("greet.drafts")[card] ?: CardDraft()
    /** The last forty changed cards are kept. */
    fun keep(card: String, d: CardDraft) { val m = map<CardDraft>("greet.drafts"); if (m[card] ?: CardDraft() == d) return; val rest = (m - card).entries.map { it.key to it.value }; store.put("greet.drafts", Json.encodeToString((rest + if (d == CardDraft()) emptyList() else listOf(card to d)).takeLast(40).toMap())) }
    /** Clients a card for this day was shared for, by the id of their chart: their names stay inside the locked chart file. */
    fun done(day: String): Set<String> = map<List<String>>("greet.done")[day]?.toSet() ?: emptySet()
    fun done(day: String, id: String) { val m = map<List<String>>("greet.done"); store.put("greet.done", Json.encodeToString(((m - day).entries.map { it.key to it.value } + (day to (m[day].orEmpty() + id).distinct())).takeLast(6).toMap())) }
}
