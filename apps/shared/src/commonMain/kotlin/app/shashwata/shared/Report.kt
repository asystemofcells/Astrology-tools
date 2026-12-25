package app.shashwata.shared

import app.shashwata.engine.*

/**
 * The report a person can hand to a client or keep. Sections are chosen by the person. The default template uses only descriptive
 * statements about positions and periods: it never predicts death, illness or disaster. A test scans every default string for that.
 */
object Report {
    /** A chart to draw: the varga, its lagna sign and the grahas in each sign. */
    data class Figure(val title: String, val lagnaSign: Int, val occupants: Map<Int, List<String>>)
    data class Section(val id: String, val title: String, val panel: Panel? = null, val text: String? = null, val figures: List<Figure> = emptyList())
    /** [footer] is the astrologer who made it, from their settings, or empty; [basis] the calculation choices, so another astrologer can repeat the numbers. */
    data class Doc(val title: String, val subtitle: String, val lang: Lang, val sections: List<Section>, val footer: String, val basis: String = "", /** the letterhead of the first page; [logo] is a PNG in base64 */ val from: Sender = Sender(), val logo: String? = null, /** a portrait is cut to a circle, a logo stays whole */ val round: Boolean = true)

    /** Every table that can be put in, and those ticked at first. Tables whose rules nobody has checked yet start unticked. */
    val SECTIONS = listOf("birthday", "planets", "mahadashas", "antardashas", "dasha", "ashtakavarga", "shadbala", "bhavabala", "karakas", "chalit", "yogas", "kp", "kpcusps", "lalkitab", "mangal")
    val FIRST = setOf("birthday", "planets", "mahadashas", "antardashas")

    /** Words that must never appear in a default template. Checked in all four languages by the test. */
    val FORBIDDEN = listOf("death", "die ", "dies", "dead", "illness", "disease", "cancer", "accident", "disaster", "calamity", "fatal", "maraka", "cursed", "poison",
        "मृत्यु", "रोग", "दुर्घटना", "आपदा", "श्रापित", "মৃত্যু", "রোগ", "দুর্ঘটনা", "ମୃତ୍ୟୁ", "ରୋଗ", "ଦୁର୍ଘଟଣା")

    /** Latin words match as whole words (so "studies" is not "dies"); other scripts match as written. */
    fun mentions(text: String, word: String): Boolean =
        if (word.all { it.code < 128 }) Regex("\\b" + Regex.escape(word.trim()) + "\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) else text.contains(word)

    fun build(rec: ChartRecord, panels: ChartPanels, lang: Lang, which: List<String>, now: AstroTime, by: String = "", basis: String = "", h24: Boolean = true): Doc {
        val all = (panels.all(now) + panels.birthDay() + panels.mahadashas() + panels.antardashas(now)).associateBy { it.id }
        val secs = which.mapNotNull { id -> (if (id == "yogas" && panels.timeKnown) panels.yogasPlain() else all[id])?.takeIf { it.rows.isNotEmpty() }?.let { Section(id, Content.ui("panel_$id", lang), it, if (Content.rulesChecked(id)) null else Content.ui("rules_pending", lang)) } }
        val intro = Section("about", Content.ui("report_about", lang), text = Content.ui("report_note", lang) + if (panels.timeKnown) "" else " " + Content.ui("no_time_note", lang))
        fun figure(title: String, varga: Int) = panels.occupants(varga, marks = true).let { (lag, occ) -> Figure(title, lag, occ) }
        val charts = Section("charts", Content.ui("charts", lang), figures = if (panels.timeKnown) listOf(figure(Content.ui("chart_d1", lang), 1), figure(Content.ui("panel_varga9", lang), 9)) else listOf(figure(Content.ui("moon_chart", lang), 1)))
        return Doc(rec.name, rec.line(lang, h24), lang, listOf(charts, intro) + secs, by, basis)
    }
    /** The comparison of two charts as a document of the same kind. */
    fun matching(boy: ChartRecord, girl: ChartRecord, r: MatchingView.Result, lang: Lang, by: String, basis: String, h24: Boolean = true): Doc { fun u(k: String) = Content.ui(k, lang)
        val people = Panel("people", "gunmilan", "matching", listOf("role", "name", "birth"), listOf(listOf(u("groom"), boy.name, boy.line(lang, h24)), listOf(u("bride"), girl.name, girl.line(lang, h24))))
        val koota = Panel("ashtakoot", "gunmilan", "matching", listOf("name", "score", "max", "why"), MatchingView.rows(r, lang) + listOf(listOf(u("total_word"), "%.1f".fmt(r.ashtakoot.total), "%.0f".fmt(r.ashtakoot.max), "")))
        val mangal = Panel("mangal", "mangal", "matching", listOf("name", "result"), listOf(boy.name to r.boyMangal, girl.name to r.girlMangal).mapIndexed { i, (n, m) -> val t = (if (i == 0) boy else girl).timeKnown; listOf(n, (listOf(ChartPanels.mangalLine(m, lang, t)) + ChartPanels.mangalReasons(m, lang, t)).joinToString(" ")) })
        return Doc(u("matching"), boy.name + " · " + girl.name, lang, listOf(Section("people", u("two_charts"), people), Section("ashtakoot", Content.terms.getValue("ashtakoot").label(lang), koota, u("rules_pending")),
            Section("mangal", u("panel_mangal"), mangal), Section("about", u("report_about"), text = u("matching_note"))), by, basis) }

    /** The small lines of the letterhead: the work, then phone and address on one line. */
    fun letter(s: Sender): List<String> = listOf(s.line, listOf(s.contact, s.place).filter { it.isNotBlank() }.joinToString("  ·  ")).filter { it.isNotBlank() }
    private fun head(p: Panel, l: Lang) = p.header.map { h -> Content.ui("h_$h", l).let { if (it.startsWith("h_")) h else it } }
    fun heads(p: Panel, l: Lang) = head(p, l)

    /** One chart as an SVG drawing. Widths of words are estimated on the safe side, because nothing here can measure a font. */
    fun svg(f: Figure, style: ChartLayout.Style, lang: Lang): String { val s = 400f; val sb = StringBuilder("<svg viewBox=\"-2 -2 404 404\" xmlns=\"http://www.w3.org/2000/svg\"><g fill=\"none\" stroke=\"#9A6A10\" stroke-width=\"1.4\"><rect width=\"400\" height=\"400\"/>")
        for (l in ChartLayout.lines(style)) { val p = l.map { fixed((it * s).toDouble(), 1) }; sb.append("<path d=\"M${p[0]} ${p[1]}L${p[2]} ${p[3]}\"/>") }
        sb.append("</g>")
        for (c in ChartLayout.fill(style, f.lagnaSign, f.occupants)) for (w in ChartLayout.words(style, c, ChartPanels.lagnaMark(lang), .04f) { t, z -> t.length * z * .62f })
            sb.append("<text x=\"${fixed((w.x * s).toDouble(), 1)}\" y=\"${fixed(((w.y + w.size) * s).toDouble(), 1)}\" text-anchor=\"middle\" font-size=\"${fixed((w.size * s).toDouble(), 1)}\" fill=\"${when (w.kind) { ChartLayout.Kind.Sign -> "#6E5544"; ChartLayout.Kind.Lagna -> "#7A1F1F"; else -> "#2A1A12" }}\"${if (w.kind == ChartLayout.Kind.Lagna) " font-weight=\"700\"" else ""}>${esc(w.text)}</text>")
        return sb.append("</svg>").toString() }
    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    /** The report as one web page, for printing with the system's own text shaping (which is what sets Devanagari, Bengali and Odia correctly). Every sheet repeats the name and the settings. */
    fun html(doc: Doc, style: ChartLayout.Style = ChartLayout.Style.North): String {
        val sb = StringBuilder()
        sb.append("<!doctype html><html lang=\"${doc.lang.code}\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width\"><title>${esc(doc.title)}</title><style>@page{size:A4;margin:16mm 15mm}")
        sb.append("body{font-family:'Hanken Grotesk','Noto Sans','Noto Sans Devanagari','Noto Sans Bengali','Noto Sans Oriya',sans-serif;color:#2A1A12;margin:0;font-size:10.5pt;line-height:1.45}")
        sb.append("h1,h2{color:#7A1F1F;font-family:'Newsreader','Noto Serif','Noto Serif Devanagari',serif;font-weight:500;margin:0 0 2mm}h1{font-size:22pt}h2{border-top:1px solid #E0CBA6;padding-top:5mm;margin-top:7mm;font-size:14pt;break-after:avoid}")
        sb.append("table{border-collapse:collapse;width:100%;font-size:9.5pt}thead{display:table-header-group}tr{break-inside:avoid}td,th{border-bottom:1px solid #E0CBA6;padding:1.6mm 2mm 1.6mm 0;text-align:left;vertical-align:top}th{color:#6E5544;font-weight:500}")
        sb.append(".run{width:100%}.run>tbody>tr>td,.run>thead>tr>td,.run>tfoot>tr>td{border:0;padding:0}.top,.foot{color:#6E5544;font-size:8.5pt;padding:0 0 4mm!important}.foot{padding:4mm 0 0!important}.run>tbody>tr{break-inside:auto}.run tfoot{display:table-footer-group}.from{display:flex;gap:5mm;align-items:center;border-bottom:1.5px solid #C8901E;padding-bottom:4mm;margin-bottom:7mm;break-after:avoid}.from img{width:18mm;height:18mm;border-radius:50%;object-fit:cover}.from img.whole{width:auto;height:auto;max-width:40mm;max-height:18mm;border-radius:0}.from b{display:block;color:#7A1F1F;font:500 15pt 'Newsreader','Noto Serif','Noto Serif Devanagari',serif}.from span{color:#6E5544;font-size:9.5pt}.two{display:flex;gap:8mm}.two figure{flex:1;margin:0;max-width:82mm}figcaption{color:#6E5544;margin-bottom:2mm}svg{width:100%;height:auto}</style></head><body>")
        sb.append("<table class=\"run\"><thead><tr><td class=\"top\">${esc(doc.title)}${if (doc.footer.isEmpty()) "" else " · " + esc(doc.footer)}</td></tr></thead><tfoot><tr><td class=\"foot\">${esc(doc.basis)}</td></tr></tfoot><tbody><tr><td>")
        val f = doc.from; val small = letter(f); if (f.name.isNotBlank() || small.isNotEmpty() || doc.logo != null) sb.append("<div class=\"from\">" + (doc.logo?.let { "<img${if (doc.round) "" else " class=\"whole\""} alt=\"\" src=\"data:image/png;base64,${esc(it)}\">" } ?: "") + "<div>" + (if (f.name.isBlank()) "" else "<b>${esc(f.name)}</b>") + small.joinToString("<br>") { "<span>${esc(it)}</span>" } + "</div></div>")
        sb.append("<h1>${esc(doc.title)}</h1><p>${esc(doc.subtitle)}</p>")
        for (s in doc.sections) {
            sb.append("<h2>${esc(s.title)}</h2>")
            s.text?.let { sb.append("<p>${esc(it)}</p>") }
            if (s.figures.isNotEmpty()) sb.append("<div class=\"two\">").append(s.figures.joinToString("") { "<figure><figcaption>${esc(it.title)}</figcaption>${svg(it, style, doc.lang)}</figure>" }).append("</div>")
            s.panel?.let { p -> sb.append("<table><thead><tr>").append(head(p, doc.lang).joinToString("") { "<th>${esc(it)}</th>" }).append("</tr></thead>")
                p.rows.forEach { r -> sb.append("<tr>").append(r.joinToString("") { "<td>${esc(it)}</td>" }).append("</tr>") }; sb.append("</table>") }
        }
        return sb.append("</td></tr></tbody></table></body></html>").toString()
    }
}
