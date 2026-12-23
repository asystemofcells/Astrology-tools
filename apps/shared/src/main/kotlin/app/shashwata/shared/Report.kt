package app.shashwata.shared

/**
 * The report a person can hand to a client or keep. Sections are chosen by the person. The default template uses only descriptive
 * statements about positions and periods: it never predicts death, illness or disaster. A test scans every default string for that.
 */
object Report {
    /** A chart to draw: the varga, its lagna sign and the grahas in each sign. */
    data class Figure(val title: String, val lagnaSign: Int, val occupants: Map<Int, List<String>>)
    data class Section(val id: String, val title: String, val panel: Panel? = null, val text: String? = null, val figures: List<Figure> = emptyList())
    data class Doc(val title: String, val subtitle: String, val lang: Lang, val sections: List<Section>, val footer: String)

    /** Words that must never appear in a default template. Checked in all four languages by the test. */
    val FORBIDDEN = listOf("death", "die ", "dies", "dead", "illness", "disease", "cancer", "accident", "disaster", "calamity", "fatal", "maraka",
        "मृत्यु", "रोग", "दुर्घटना", "आपदा", "মৃত্যু", "রোগ", "দুর্ঘটনা", "ମୃତ୍ୟୁ", "ରୋଗ", "ଦୁର୍ଘଟଣା")

    /** Latin words match as whole words (so "studies" is not "dies"); other scripts match as written. */
    fun mentions(text: String, word: String): Boolean =
        if (word.all { it.code < 128 }) Regex("\\b" + Regex.escape(word.trim()) + "\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) else text.contains(word)

    fun build(rec: ChartRecord, panels: ChartPanels, lang: Lang, which: List<String>, now: app.shashwata.engine.AstroTime): Doc {
        val all = panels.all(now).associateBy { it.id }
        val secs = which.mapNotNull { id -> all[id]?.let { Section(id, Content.ui("panel_$id", lang), it, if (Content.rulesChecked(id)) null else Content.ui("rules_pending", lang)) } }
        val intro = Section("about", Content.ui("report_about", lang), text = Content.ui("report_note", lang))
        fun figure(title: String, varga: Int) = panels.occupants(varga).let { (lag, occ) -> Figure(title, lag, occ) }
        val charts = Section("charts", Content.ui("charts", lang), figures = listOf(figure(Content.ui("chart_d1", lang), 1), figure(Content.ui("panel_varga9", lang), 9)))
        return Doc(rec.name, "%s, %02d:%02d · %s".fmt(Content.longDate(rec.y, rec.m, rec.d, lang), rec.hh, rec.mm, rec.placeName), lang, listOf(intro, charts) + secs, Brand.full(lang))
    }

    /** Plain HTML for printing to PDF with the system's own text shaping (the only way to set Devanagari, Bengali and Odia correctly). */
    fun html(doc: Doc): String {
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val sb = StringBuilder()
        sb.append("<!doctype html><html lang=\"${doc.lang.code}\"><meta charset=\"utf-8\"><title>${esc(doc.title)}</title><style>")
        sb.append("body{font-family:'Hanken Grotesk','Noto Sans','Noto Sans Devanagari','Noto Sans Bengali','Noto Sans Oriya',sans-serif;color:#2A1A12;margin:24mm 18mm}")
        sb.append("h1,h2{color:#7A1F1F;font-family:'Newsreader','Noto Serif',serif;font-weight:500}h2{border-top:1px solid #E0CBA6;padding-top:6mm;margin-top:8mm}")
        sb.append("table{border-collapse:collapse;width:100%;font-size:10pt}td,th{border-bottom:1px solid #E0CBA6;padding:2mm;text-align:left}footer{color:#6E5544;font-size:9pt;margin-top:12mm}</style>")
        sb.append("<h1>${esc(doc.title)}</h1><p>${esc(doc.subtitle)}</p>")
        for (s in doc.sections) {
            sb.append("<h2>${esc(s.title)}</h2>")
            s.text?.let { sb.append("<p>${esc(it)}</p>") }
            s.panel?.let { p -> sb.append("<table><tr>").append(p.header.joinToString("") { "<th>${esc(Content.ui("h_$it", doc.lang).let { v -> if (v.startsWith("h_")) it else v })}</th>" }).append("</tr>")
                p.rows.forEach { r -> sb.append("<tr>").append(r.joinToString("") { "<td>${esc(it)}</td>" }).append("</tr>") }; sb.append("</table>") }
        }
        sb.append("<footer>${esc(doc.footer)}</footer></html>")
        return sb.toString()
    }
}
