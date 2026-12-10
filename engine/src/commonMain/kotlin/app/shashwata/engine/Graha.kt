package app.shashwata.engine

import kotlin.math.floor

/** The nine grahas in the traditional order. Rahu and Ketu are the lunar nodes. */
enum class Graha(val body: Body?, val sanskrit: String) {
    Sun(Body.Sun, "Surya"), Moon(Body.Moon, "Chandra"), Mars(Body.Mars, "Mangala"), Mercury(Body.Mercury, "Budha"), Jupiter(Body.Jupiter, "Guru"),
    Venus(Body.Venus, "Shukra"), Saturn(Body.Saturn, "Shani"), Rahu(null, "Rahu"), Ketu(null, "Ketu");
    val isNode get() = this == Rahu || this == Ketu
    companion object { val seven = listOf(Sun, Moon, Mars, Mercury, Jupiter, Venus, Saturn) }
}

enum class Dignity { Exalted, Moolatrikona, Own, GreatFriend, Friend, Neutral, Enemy, GreatEnemy, Debilitated }

/** Sign (0 = Mesha) lords, exaltation, debilitation, moolatrikona and friendships after Brihat Parashara Hora Shastra chapter 3 and 4. */
object Rules {
    val signLord = listOf(Graha.Mars, Graha.Venus, Graha.Mercury, Graha.Moon, Graha.Sun, Graha.Mercury, Graha.Venus, Graha.Mars, Graha.Jupiter, Graha.Saturn, Graha.Saturn, Graha.Jupiter)
    /** Exaltation sign and exact degree of the seven grahas. */
    val exaltation = mapOf(Graha.Sun to (0 to 10.0), Graha.Moon to (1 to 3.0), Graha.Mars to (9 to 28.0), Graha.Mercury to (5 to 15.0),
        Graha.Jupiter to (3 to 5.0), Graha.Venus to (11 to 27.0), Graha.Saturn to (6 to 20.0))
    val debilitationSign = exaltation.mapValues { (it.value.first + 6) % 12 }
    /** Moolatrikona: sign and degree range within it. */
    val moolatrikona = mapOf(Graha.Sun to Triple(4, 0.0, 20.0), Graha.Moon to Triple(1, 3.0, 30.0), Graha.Mars to Triple(0, 0.0, 12.0), Graha.Mercury to Triple(5, 15.0, 20.0),
        Graha.Jupiter to Triple(8, 0.0, 10.0), Graha.Venus to Triple(6, 0.0, 15.0), Graha.Saturn to Triple(10, 0.0, 20.0))
    val ownSigns = mapOf(Graha.Sun to listOf(4), Graha.Moon to listOf(3), Graha.Mars to listOf(0, 7), Graha.Mercury to listOf(2, 5), Graha.Jupiter to listOf(8, 11), Graha.Venus to listOf(1, 6), Graha.Saturn to listOf(9, 10))
    private val friends = mapOf(Graha.Sun to listOf(Graha.Moon, Graha.Mars, Graha.Jupiter), Graha.Moon to listOf(Graha.Sun, Graha.Mercury), Graha.Mars to listOf(Graha.Sun, Graha.Moon, Graha.Jupiter),
        Graha.Mercury to listOf(Graha.Sun, Graha.Venus), Graha.Jupiter to listOf(Graha.Sun, Graha.Moon, Graha.Mars), Graha.Venus to listOf(Graha.Mercury, Graha.Saturn), Graha.Saturn to listOf(Graha.Mercury, Graha.Venus))
    private val enemies = mapOf(Graha.Sun to listOf(Graha.Venus, Graha.Saturn), Graha.Moon to emptyList(), Graha.Mars to listOf(Graha.Mercury), Graha.Mercury to listOf(Graha.Moon),
        Graha.Jupiter to listOf(Graha.Mercury, Graha.Venus), Graha.Venus to listOf(Graha.Sun, Graha.Moon), Graha.Saturn to listOf(Graha.Sun, Graha.Moon, Graha.Mars))
    /** 1 friend, 0 neutral, -1 enemy (natural, permanent relationship). Nodes are not rated. */
    fun naturalRelation(a: Graha, b: Graha): Int = when { b in (friends[a] ?: emptyList()) -> 1; b in (enemies[a] ?: emptyList()) -> -1; else -> 0 }
    /** Temporary friend if b is in the 2nd, 3rd, 4th, 10th, 11th or 12th sign from a. */
    fun temporaryFriend(signA: Int, signB: Int): Boolean = ((signB - signA + 12) % 12) in intArrayOf(1, 2, 3, 9, 10, 11)
    /** Five-fold relationship (panchadha maitri): -2 great enemy .. +2 great friend. */
    fun compound(a: Graha, signA: Int, b: Graha, signB: Int): Int = naturalRelation(a, b) + if (temporaryFriend(signA, signB)) 1 else -1

    fun dignity(g: Graha, lon: Double, signLordRelationSignOf: (Graha) -> Int): Dignity {
        val sign = floor(lon / 30).toInt(); val deg = lon - sign * 30
        if (g.isNode) return Dignity.Neutral
        if (exaltation.getValue(g).first == sign) return Dignity.Exalted
        if (debilitationSign.getValue(g) == sign) return Dignity.Debilitated
        moolatrikona.getValue(g).let { if (it.first == sign && deg >= it.second && deg < it.third) return Dignity.Moolatrikona }
        if (sign in ownSigns.getValue(g)) return Dignity.Own
        val lord = signLord[sign]
        return when (compound(g, signLordRelationSignOf(g), lord, signLordRelationSignOf(lord))) { 2 -> Dignity.GreatFriend; 1 -> Dignity.Friend; 0 -> Dignity.Neutral; -1 -> Dignity.Enemy; else -> Dignity.GreatEnemy }
    }
}
