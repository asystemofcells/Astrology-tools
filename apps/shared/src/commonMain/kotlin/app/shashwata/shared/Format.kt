package app.shashwata.shared
import kotlin.math.abs
import kotlin.math.round
/** The few printf forms the apps use: %d %02d %04d %s %.Nf %%. */
fun String.fmt(vararg args: Any?): String { var i = 0
    return Regex("%(?:%|(0?)(\\d*)(?:\\.(\\d+))?([dsf]))").replace(this) { m -> if (m.value == "%%") "%" else { val a = args[i++]; val w = m.groupValues[2].toIntOrNull() ?: 0; val pad = if (m.groupValues[1] == "0") '0' else ' '
        when (m.groupValues[4]) { "s" -> a.toString().padStart(w); "d" -> a.toString().padStart(w, pad); else -> fixed((a as Number).toDouble(), m.groupValues[3].toInt()).padStart(w, pad) } } } }
fun fixed(x: Double, n: Int): String { var p = 1L; repeat(n) { p *= 10 }; val v = round(abs(x) * p).toLong(); val s = (v / p).toString() + if (n == 0) "" else "." + (v % p).toString().padStart(n, '0'); return if (x < 0 && v != 0L) "-$s" else s }
