package app.shashwata.engine

/** Lal Kitab layout: every graha keeps the house it has from the lagna, and the houses are then read as the twelve signs, the first as Mesha. */
object LalKitab {
    fun houseOf(c: Chart, g: Graha) = (c[g].sign - c.lagnaSign + 12) % 12 + 1
    fun layout(c: Chart): Map<Int, List<Graha>> = (1..12).associateWith { h -> Graha.entries.filter { houseOf(c, it) == h } }
    /** What the Lal Kitab layout associates with each house, in a few neutral words. English and Hindi, review pending. */
    val HOUSE_THEME_EN = listOf("self and body", "family wealth and speech", "courage and siblings", "home and mother", "children and learning", "debts and daily service", "partnership", "research and what is hidden", "fortune and teachers", "work and standing", "gains and friends", "expenses and rest")
    private val NAME_HI = mapOf(Graha.Sun to "सूर्य", Graha.Moon to "चंद्र", Graha.Mars to "मंगल", Graha.Mercury to "बुध", Graha.Jupiter to "गुरु", Graha.Venus to "शुक्र", Graha.Saturn to "शनि", Graha.Rahu to "राहु", Graha.Ketu to "केतु")
    val HOUSE_THEME_HI = listOf("स्वयं और शरीर", "कुटुंब धन और वाणी", "साहस और भाई-बहन", "घर और माता", "संतान और विद्या", "ऋण और सेवा", "साझेदारी", "शोध और गुप्त विषय", "भाग्य और गुरु", "कर्म और प्रतिष्ठा", "लाभ और मित्र", "व्यय और विश्राम")
    /** Houses the Lal Kitab calls each planet's 'pakka ghar' (permanent house). Unverified: needs a hand check against the printed book. */
    val PAKKA_GHAR = mapOf(Graha.Sun to 1, Graha.Moon to 4, Graha.Mars to 3, Graha.Mercury to 7, Graha.Jupiter to 2, Graha.Venus to 7, Graha.Saturn to 8, Graha.Rahu to 12, Graha.Ketu to 6)
    fun reading(g: Graha, house: Int, lang: String): String =
        if (lang == "hi") "लाल किताब की व्यवस्था में ${NAME_HI.getValue(g)} भाव $house में है; यह भाव ${HOUSE_THEME_HI[house - 1]} से जुड़ा माना जाता है।"
        else "In the Lal Kitab layout ${g.name} is in house $house, which that tradition associates with ${HOUSE_THEME_EN[house - 1]}."
    /** Annual chart (varshfal) is disabled: the source table has not been supplied. See STATUS.md. */
    const val VARSHFAL_ENABLED = false
}
