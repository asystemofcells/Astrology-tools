package app.shashwata.engine

import kotlin.math.floor

/**
 * Marriage matching from the Moon's nakshatra and rashi of two charts. Tables are written once here; each table is listed
 * in docs/methods/jhora-checklist.md for a hand check against a printed source because school variants exist.
 */
object Matching {
    data class Koota(val name: String, val score: Double, val max: Double, val note: String)
    data class Ashtakoot(val koota: List<Koota>) { val total get() = koota.sumOf { it.score }; val max get() = koota.sumOf { it.max } }
    data class Person(val moonLon: Double) {
        val rashi get() = floor(moonLon / 30).toInt()
        val nakshatra get() = floor(moonLon / (360.0 / 27)).toInt()
    }

    private val VARNA = listOf(2, 1, 3, 4, 3, 2, 1, 4, 3, 2, 1, 4)            // by rashi: Shudra 1, Vaishya 2, Kshatriya 3, Brahmin 4 (Mesha first)
    private const val CHATU = 0; private const val MANAVA = 1; private const val JALA = 2; private const val VANA = 3; private const val KEETA = 4
    private val VASHYA_MATRIX = arrayOf(
        doubleArrayOf(2.0, 1.0, 1.0, 0.5, 1.0), doubleArrayOf(1.0, 2.0, 0.5, 0.0, 1.0), doubleArrayOf(1.0, 0.5, 2.0, 1.0, 1.0),
        doubleArrayOf(0.0, 0.0, 0.0, 2.0, 0.0), doubleArrayOf(1.0, 1.0, 1.0, 0.0, 2.0))
    fun vashyaGroup(rashi: Int, lon: Double): Int {
        val d = lon - rashi * 30
        return when (rashi) { 0, 1 -> CHATU; 2, 5, 6, 10 -> MANAVA; 3, 11 -> JALA; 4 -> VANA; 7 -> KEETA
            8 -> if (d < 15) MANAVA else CHATU; 9 -> if (d < 15) CHATU else JALA; else -> MANAVA }
    }

    val YONI_NAMES = listOf("Horse", "Elephant", "Sheep", "Serpent", "Dog", "Cat", "Rat", "Cow", "Buffalo", "Tiger", "Deer", "Monkey", "Mongoose", "Lion")
    val YONI_OF_NAKSHATRA = intArrayOf(0, 1, 2, 3, 3, 4, 5, 2, 5, 6, 6, 7, 8, 9, 8, 9, 10, 10, 4, 11, 12, 11, 13, 0, 13, 7, 1)
    val YONI_MATRIX = arrayOf(
        intArrayOf(4, 2, 2, 3, 2, 2, 2, 1, 0, 1, 3, 3, 2, 1), intArrayOf(2, 4, 3, 3, 2, 2, 2, 2, 3, 1, 2, 3, 2, 0), intArrayOf(2, 3, 4, 2, 1, 2, 1, 3, 3, 1, 1, 2, 1, 1),
        intArrayOf(3, 3, 2, 4, 2, 1, 1, 1, 1, 2, 2, 2, 0, 2), intArrayOf(2, 2, 1, 2, 4, 2, 1, 2, 2, 1, 0, 2, 1, 1), intArrayOf(2, 2, 2, 1, 2, 4, 0, 2, 2, 1, 3, 3, 2, 1),
        intArrayOf(2, 2, 1, 1, 1, 0, 4, 2, 2, 2, 2, 2, 1, 2), intArrayOf(1, 2, 3, 1, 2, 2, 2, 4, 3, 0, 3, 2, 2, 1), intArrayOf(0, 3, 3, 1, 2, 2, 2, 3, 4, 1, 2, 2, 2, 1),
        intArrayOf(1, 1, 1, 2, 1, 1, 2, 0, 1, 4, 1, 1, 2, 1), intArrayOf(3, 2, 1, 2, 0, 3, 2, 3, 2, 1, 4, 2, 2, 1), intArrayOf(3, 3, 2, 2, 2, 3, 2, 2, 2, 1, 2, 4, 3, 2),
        intArrayOf(2, 2, 1, 0, 1, 2, 1, 2, 2, 2, 2, 3, 4, 2), intArrayOf(1, 0, 1, 2, 1, 1, 2, 1, 1, 1, 1, 2, 2, 4))

    /** Gana by nakshatra: 0 Deva, 1 Manushya, 2 Rakshasa. */
    val GANA = intArrayOf(0, 1, 2, 1, 0, 1, 0, 0, 2, 2, 1, 1, 0, 2, 0, 2, 0, 2, 2, 1, 1, 0, 2, 2, 1, 1, 0)
    /** Nadi by nakshatra: pattern Adi, Madhya, Antya, Antya, Madhya, Adi repeating. */
    fun nadi(nak: Int) = intArrayOf(0, 1, 2, 2, 1, 0)[nak % 6]


    fun ashtakoot(boy: Person, girl: Person): Ashtakoot {
        val ks = ArrayList<Koota>()
        ks += Koota("Varna", if (VARNA[boy.rashi] >= VARNA[girl.rashi]) 1.0 else 0.0, 1.0, "Boy's rank at least the girl's")
        ks += Koota("Vashya", VASHYA_MATRIX[vashyaGroup(boy.rashi, boy.moonLon)][vashyaGroup(girl.rashi, girl.moonLon)], 2.0, "Group of each Moon sign")
        fun goodTara(from: Int, to: Int): Boolean { val r = ((to - from + 27) % 27 + 1) % 9; return r !in intArrayOf(3, 5, 7) }
        val g1 = goodTara(girl.nakshatra, boy.nakshatra); val g2 = goodTara(boy.nakshatra, girl.nakshatra)
        ks += Koota("Tara", if (g1 && g2) 3.0 else if (g1 || g2) 1.5 else 0.0, 3.0, "Count each way, remainder mod 9; 3, 5, 7 are unfavourable")
        ks += Koota("Yoni", YONI_MATRIX[YONI_OF_NAKSHATRA[boy.nakshatra]][YONI_OF_NAKSHATRA[girl.nakshatra]].toDouble(), 4.0, "Animal of each nakshatra")
        val la = Rules.signLord[boy.rashi]; val lb = Rules.signLord[girl.rashi]
        val x = Rules.naturalRelation(la, lb); val y = Rules.naturalRelation(lb, la)
        val maitri = when { la == lb -> 5.0; x == 1 && y == 1 -> 5.0; x + y == 1 && minOf(x, y) == 0 -> 4.0; x == 0 && y == 0 -> 3.0; maxOf(x, y) == 1 && minOf(x, y) == -1 -> 1.0; maxOf(x, y) == 0 && minOf(x, y) == -1 -> 0.5; else -> 0.0 }
        ks += Koota("Graha Maitri", maitri, 5.0, "Natural friendship of the two Moon-sign lords, each way")
        val gb = GANA[boy.nakshatra]; val gg = GANA[girl.nakshatra]
        val ganaScore = if (gb == gg) 6.0 else when (gb to gg) { 0 to 1 -> 6.0; 0 to 2 -> 1.0; 1 to 0 -> 5.0; else -> 0.0 }
        ks += Koota("Gana", ganaScore, 6.0, "Deva, Manushya or Rakshasa temperament class of each nakshatra")
        val d = ((girl.rashi - boy.rashi + 12) % 12) + 1
        ks += Koota("Bhakoot", if (d == 2 || d == 12 || d == 5 || d == 9 || d == 6 || d == 8) 0.0 else 7.0, 7.0, "Sign distance 2/12, 5/9 or 6/8 scores nothing")
        ks += Koota("Nadi", if (nadi(boy.nakshatra) == nadi(girl.nakshatra)) 0.0 else 8.0, 8.0, "Same nadi scores nothing")
        return Ashtakoot(ks)
    }

    // ---- Dashakoot (the ten poruthams of the southern tradition). Each is a yes/no.
    private val RAJJU = intArrayOf(0, 1, 2, 3, 4, 3, 2, 1, 0, 0, 1, 2, 3, 4, 3, 2, 1, 0, 0, 1, 2, 3, 4, 3, 2, 1, 0)   // 0 pada, 1 kati, 2 nabhi, 3 kantha, 4 siro (zig-zag)
    private val VEDHA = listOf(0 to 17, 1 to 16, 2 to 15, 3 to 14, 5 to 21, 6 to 20, 7 to 19, 8 to 18, 9 to 26, 10 to 25, 11 to 24, 12 to 23, 4 to 22, 4 to 13, 13 to 22)
    data class Porutham(val name: String, val ok: Boolean, val note: String)
    fun dashakoot(boy: Person, girl: Person): List<Porutham> {
        val cnt = ((boy.nakshatra - girl.nakshatra + 27) % 27) + 1
        val out = ArrayList<Porutham>()
        out += Porutham("Dina", (cnt % 9) !in intArrayOf(1, 3, 5, 7), "Count from the bride's star to the groom's star; remainder mod 9 of 1, 3, 5 or 7 fails")
        val gb = GANA[boy.nakshatra]; val gg = GANA[girl.nakshatra]
        out += Porutham("Gana", gb == gg || (gb == 0 && gg == 1) || (gb == 1 && gg == 0), "Same class, or Deva with Manushya")
        out += Porutham("Mahendra", cnt in intArrayOf(4, 7, 10, 13, 16, 19, 22, 25), "Count 4, 7, 10, ... from bride's to groom's star")
        out += Porutham("Stree Deergha", cnt > 13, "Count from the bride's star to the groom's star exceeds 13")
        out += Porutham("Yoni", YONI_MATRIX[YONI_OF_NAKSHATRA[boy.nakshatra]][YONI_OF_NAKSHATRA[girl.nakshatra]] >= 2, "Yoni score of at least 2 of 4")
        val rc = ((boy.rashi - girl.rashi + 12) % 12) + 1
        out += Porutham("Rasi", rc > 6, "Groom's rashi is the 7th or later from the bride's")
        val lb = Rules.signLord[boy.rashi]; val lg = Rules.signLord[girl.rashi]
        out += Porutham("Rasyadhipati", lb == lg || (Rules.naturalRelation(lb, lg) >= 0 && Rules.naturalRelation(lg, lb) >= 0), "The two rashi lords are the same or not enemies")
        out += Porutham("Vasya", VASHYA_MATRIX[vashyaGroup(boy.rashi, boy.moonLon)][vashyaGroup(girl.rashi, girl.moonLon)] > 0, "Vashya groups are not mutually unfavourable")
        out += Porutham("Rajju", RAJJU[boy.nakshatra] != RAJJU[girl.nakshatra], "The two stars lie in different rajju groups")
        out += Porutham("Vedha", VEDHA.none { (a, b) -> (a == boy.nakshatra && b == girl.nakshatra) || (b == boy.nakshatra && a == girl.nakshatra) }, "The two stars are not an obstructing pair")
        return out
    }

    // ---- Mangal dosha
    data class MangalDosha(val fromLagna: Boolean, val fromMoon: Boolean, val fromVenus: Boolean, val cancellations: List<String>) {
        val present get() = fromLagna || fromMoon || fromVenus
        val effective get() = present && cancellations.isEmpty()
    }
    fun mangalDosha(c: Chart): MangalDosha {
        val bad = setOf(1, 2, 4, 7, 8, 12)
        val mars = c[Graha.Mars]; val ms = mars.sign
        fun from(base: Int) = ((ms - base + 12) % 12) + 1
        val fl = c.houseOf(Graha.Mars) in bad; val fm = from(c[Graha.Moon].sign) in bad; val fv = from(c[Graha.Venus].sign) in bad
        val can = ArrayList<String>()
        if (fl || fm || fv) {
            val dig = c.dignity(Graha.Mars)
            if (dig == Dignity.Own || dig == Dignity.Exalted || dig == Dignity.Moolatrikona) can += "Mars is in its own or exalted sign"
            val h = c.houseOf(Graha.Mars)
            val fav = mapOf(2 to listOf(2, 5), 4 to listOf(0, 7), 7 to listOf(9, 3), 8 to listOf(8, 11), 12 to listOf(1, 6))
            if (fav[h]?.contains(ms) == true) can += "Mars is in a sign the tradition lists as cancelling it for house $h"
            if (c.sign(Graha.Jupiter) == ms) can += "Jupiter is in the same sign as Mars"
            else if (Yogas.aspects(Graha.Jupiter, c.sign(Graha.Jupiter), ms)) can += "Jupiter aspects Mars"
        }
        return MangalDosha(fl, fm, fv, can)
    }
    private fun Chart.sign(g: Graha) = this[g].sign
}
