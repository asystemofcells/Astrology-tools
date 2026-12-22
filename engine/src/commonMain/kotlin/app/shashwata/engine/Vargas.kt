package app.shashwata.engine

import kotlin.math.floor

/**
 * Divisional charts (vargas) by the Parashari rules of Brihat Parashara Hora Shastra chapter 6, in the form used by
 * Jagannatha Hora's defaults. The variant chosen for each is named in docs/methods/vargas.md.
 */
object Vargas {
    val supported = listOf(1, 2, 3, 4, 7, 9, 10, 12, 16, 20, 24, 27, 30, 40, 45, 60)

    private fun isOdd(sign: Int) = sign % 2 == 0           // Mesha (0) is the first, so an odd sign has an even index
    private fun modality(sign: Int) = sign % 3             // 0 movable, 1 fixed, 2 dual
    private fun element(sign: Int) = sign % 4              // 0 fire, 1 earth, 2 air, 3 water

    /** Sign (0..11) of a longitude in varga [n]. */
    fun sign(lon: Double, n: Int): Int {
        val l = lon.mod360(); val s = floor(l / 30).toInt(); val d = l - s * 30
        fun part(size: Double) = floor(d / size + 1e-12).toInt()
        return when (n) {
            1 -> s
            2 -> if (isOdd(s)) (if (d < 15) 4 else 3) else (if (d < 15) 3 else 4)                 // Sun's hora (Leo) / Moon's hora (Cancer)
            3 -> (s + 4 * part(10.0)) % 12                                                         // same, 5th, 9th
            4 -> (s + 3 * part(7.5)) % 12                                                          // same, 4th, 7th, 10th
            7 -> ((if (isOdd(s)) s else (s + 6)) + part(30.0 / 7)) % 12
            9 -> (s * 9 + part(30.0 / 9)) % 12                                                     // continuous from Mesha: 9 signs per sign
            10 -> ((if (isOdd(s)) s else (s + 8)) + part(3.0)) % 12
            12 -> (s + part(2.5)) % 12
            16 -> ((when (modality(s)) { 0 -> 0; 1 -> 4; else -> 8 }) + part(30.0 / 16)) % 12
            20 -> ((when (modality(s)) { 0 -> 0; 1 -> 8; else -> 4 }) + part(1.5)) % 12
            24 -> ((if (isOdd(s)) 4 else 3) + part(1.25)) % 12
            27 -> ((when (element(s)) { 0 -> 0; 1 -> 3; 2 -> 6; else -> 9 }) + part(30.0 / 27)) % 12
            30 -> trimsamsa(s, d)
            40 -> ((if (isOdd(s)) 0 else 6) + part(0.75)) % 12
            45 -> ((when (modality(s)) { 0 -> 0; 1 -> 4; else -> 8 }) + part(30.0 / 45)) % 12
            60 -> (s + part(0.5)) % 12
            else -> throw IllegalArgumentException("unsupported varga D$n")
        }
    }

    /** Trimsamsa: unequal parts. Odd signs: Mars 5, Saturn 5, Jupiter 8, Mercury 7, Venus 5; even signs reversed. Returns the sign of the ruling graha. */
    private fun trimsamsa(s: Int, d: Double): Int =
        if (isOdd(s)) when { d < 5 -> 0; d < 10 -> 10; d < 18 -> 8; d < 25 -> 2; else -> 6 }          // Mesha, Kumbha, Dhanu, Mithuna, Tula
        else when { d < 5 -> 1; d < 12 -> 5; d < 20 -> 11; d < 25 -> 9; else -> 7 }                    // Vrishabha, Kanya, Meena, Makara, Vrishchika

    /** Position (longitude within the varga sign) is the proportion of the part crossed, mapped onto the sign. Used by Vimshopaka and Shadbala. */
    fun longitudeInVarga(lon: Double, n: Int): Double {
        val l = lon.mod360(); val s = floor(l / 30).toInt(); val d = l - s * 30
        if (n == 30) return sign(l, 30) * 30.0 + 15.0
        val size = 30.0 / n
        val frac = (d % size) / size
        return sign(l, n) * 30.0 + frac * 30.0
    }

    /** All grahas and the lagna in a varga: sign index for each. */
    fun chart(chart: Chart, n: Int): Pair<Int, Map<Graha, Int>> =
        sign(chart.lagna, n) to chart.positions.mapValues { sign(it.value.lon, n) }
}
