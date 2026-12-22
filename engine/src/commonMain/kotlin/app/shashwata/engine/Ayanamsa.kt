package app.shashwata.engine

/**
 * Ayanamsa models. Lahiri is the default (Chitrapaksha, as adopted by the Indian Calendar Reform Committee).
 * Values are polynomial fits to published definitions, see docs/methods/ayanamsa.md and fixtures/ayanamsa_fit.json.
 */
sealed class Ayanamsa(val id: String) {
    abstract fun degrees(t: AstroTime): Double
    protected fun poly(key: String, t: AstroTime): Double {
        val c = AyanamsaData.coefficients.getValue(key); val T = t.ut / 36525.0
        var r = 0.0; for (i in c.indices.reversed()) r = r * T + c[i]
        return r
    }
    object Lahiri : Ayanamsa("lahiri") { override fun degrees(t: AstroTime) = poly("lahiri", t) }
    object Raman : Ayanamsa("raman") { override fun degrees(t: AstroTime) = poly("raman", t) }
    object Krishnamurti : Ayanamsa("krishnamurti") { override fun degrees(t: AstroTime) = poly("krishnamurti", t) }
    /** Spica fixed at 0 degrees Libra. Fit residual 21 arcseconds, see known-differences.md D-006. */
    object TrueChitrapaksha : Ayanamsa("true_chitrapaksha") { override fun degrees(t: AstroTime) = poly("true_chitrapaksha", t) }
    /** Lahiri plus a constant, for users who follow a school with a different zero point. */
    class UserOffset(val offsetDegrees: Double) : Ayanamsa("user") { override fun degrees(t: AstroTime) = poly("lahiri", t) + offsetDegrees }

    companion object {
        fun byId(id: String, offset: Double = 0.0): Ayanamsa = when (id) {
            "lahiri" -> Lahiri; "raman" -> Raman; "krishnamurti" -> Krishnamurti; "true_chitrapaksha" -> TrueChitrapaksha
            "user" -> UserOffset(offset); else -> throw IllegalArgumentException("unknown ayanamsa $id")
        }
    }
}
