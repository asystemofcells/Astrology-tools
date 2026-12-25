package app.shashwata.shared

/**
 * Geometry of the three chart styles on a unit square (0..1, y down). A cell is where a sign or house label and its planets are drawn.
 * South Indian: signs are fixed (Mesha top row, second from left) and run clockwise. North Indian: houses are fixed, the lagna is the top
 * diamond and houses run anticlockwise. East Indian (Bengal and Odisha): signs are fixed on three by three squares, Mesha at the top middle, running
 * anticlockwise; the four corner squares are cut from their outer corner, so each holds two signs, and the middle square is empty.
 * Layouts are documented in docs/methods/chart-styles.md.
 */
object ChartLayout {
    data class Cell(val index: Int, val cx: Double, val cy: Double, val w: Double, val h: Double)
    enum class Style(val id: String) { North("north"), South("south"), East("east") }

    /** South: sign 0..11 to a cell in a 4x4 ring. Row/col of each sign, clockwise from top second column. */
    private val southRC = listOf(0 to 1, 0 to 2, 0 to 3, 1 to 3, 2 to 3, 3 to 3, 3 to 2, 3 to 1, 3 to 0, 2 to 0, 1 to 0, 0 to 0)
    fun south(): List<Cell> = southRC.mapIndexed { i, (r, c) -> Cell(i, (c + 0.5) / 4, (r + 0.5) / 4, 0.25, 0.25) }
    /** East: sign 0..11 anticlockwise from the top middle; a corner square is shared by two. */
    fun east(): List<Cell> { val a = 1.0 / 6; val b = 0.5; val c = 5.0 / 6; val w = 1.0 / 3; val n = 1.0 / 9; val f = 2.0 / 9
        return listOf(b to a, f to n, n to f, a to b, n to 1 - f, f to 1 - n, b to c, 1 - f to 1 - n, 1 - n to 1 - f, c to b, 1 - n to f, 1 - f to n).mapIndexed { i, (x, y) -> Cell(i, x, y, w, w) } }
    /** The lines inside the outer square, each as x1, y1, x2, y2. */
    fun lines(style: Style): List<FloatArray> {
        fun l(a: Float, b: Float, c: Float, d: Float) = floatArrayOf(a, b, c, d)
        val t = 1 / 3f; val u = 2 / 3f
        return when (style) { Style.North -> listOf(l(0f, 0f, 1f, 1f), l(1f, 0f, 0f, 1f), l(.5f, 0f, 0f, .5f), l(0f, .5f, .5f, 1f), l(.5f, 1f, 1f, .5f), l(1f, .5f, .5f, 0f))
            Style.South -> listOf(l(.25f, 0f, .25f, 1f), l(.75f, 0f, .75f, 1f), l(0f, .25f, 1f, .25f), l(0f, .75f, 1f, .75f), l(.5f, 0f, .5f, .25f), l(.5f, .75f, .5f, 1f), l(0f, .5f, .25f, .5f), l(.75f, .5f, 1f, .5f))
            Style.East -> listOf(l(t, 0f, t, 1f), l(u, 0f, u, 1f), l(0f, t, 1f, t), l(0f, u, 1f, u), l(0f, 0f, t, t), l(1f, 0f, u, t), l(0f, 1f, t, u), l(1f, 1f, u, u)) } }
    /** North: house 1..12 (index 0..11). Centres of the twelve triangles/diamonds of the diagonally cut square. */
    fun north(): List<Cell> = listOf(
        Cell(0, .50, .25, .5, .5), Cell(1, .25, .125, .25, .25), Cell(2, .125, .25, .25, .25), Cell(3, .25, .50, .5, .5), Cell(4, .125, .75, .25, .25), Cell(5, .25, .875, .25, .25),
        Cell(6, .50, .75, .5, .5), Cell(7, .75, .875, .25, .25), Cell(8, .875, .75, .25, .25), Cell(9, .75, .50, .5, .5), Cell(10, .875, .25, .25, .25), Cell(11, .75, .125, .25, .25))

    /** What is written in each cell: for south and east the cells are signs, for north they are houses and carry their sign. */
    data class Filled(val cell: Cell, val sign: Int, val house: Int, val items: List<String>, val isLagna: Boolean)
    fun fill(style: Style, lagnaSign: Int, occupants: Map<Int, List<String>> /* sign -> labels */): List<Filled> {
        return when (style) {
            Style.South, Style.East -> (if (style == Style.South) south() else east()).map { c -> Filled(c, c.index, ((c.index - lagnaSign + 12) % 12) + 1, occupants[c.index].orEmpty(), c.index == lagnaSign) }
            Style.North -> north().map { c -> val s = (lagnaSign + c.index) % 12; Filled(c, s, c.index + 1, occupants[s].orEmpty(), c.index == 0) }
        }
    }

    /** One word inside a chart: its middle ([x], the unit square) and top [y], its [size] and what it is. */
    data class Word(val text: String, val x: Float, val y: Float, val size: Float, val kind: Kind)
    enum class Kind { Sign, Lagna, Planet }
    /** The width and the middle of a cell at height [y]: a North cell, or a corner of an East one, narrows towards its point, so a line there must be shorter. */
    private fun room(style: Style, i: Int, c: Cell, y: Double): Pair<Double, Double> {
        if (style == Style.South || (style == Style.East && i % 3 == 0)) return c.w to c.cx; val t = 1.0 / 3
        if (style == Style.East) return when (i) { 1 -> t - y to (y + t) / 2; 11 -> t - y to 1 - (y + t) / 2; 2 -> y to y / 2; 10 -> y to 1 - y / 2; 4 -> 1 - y to (1 - y) / 2; 8 -> 1 - y to 1 - (1 - y) / 2; 5 -> y - 2 * t to (1 - y + t) / 2; else -> y - 2 * t to 1 - (1 - y + t) / 2 }
        return when (i) { 0, 3, 6, 9 -> (0.5 - 2 * kotlin.math.abs(y - c.cy)) to c.cx; 1, 11 -> (0.5 - 2 * y) to c.cx; 5, 7 -> (0.5 - 2 * (1 - y)) to c.cx
            else -> (0.25 - kotlin.math.abs(y - c.cy)).let { w -> w to (if (c.cx < .5) w / 2 else 1 - w / 2) } } }

    /**
     * Where every word of a cell goes so that none touches a line of the chart, however many planets stand there. [size] is the letter
     * size as a part of the chart's side; [leastSign] the smallest a sign number may be; [measure] gives a word's width, as a part of the side, at a letter size. The letters shrink only when they must.
     */
    fun words(style: Style, f: Filled, lagna: String, size: Float, leastSign: Float = 0f, measure: (String, Float) -> Float): List<Word> {
        val items = (if (f.isLagna) listOf(lagna to Kind.Lagna) else emptyList()) + f.items.map { it to Kind.Planet }; val sign = (f.sign + 1).toString(); val i = f.cell.index; val north = style == Style.North; val corner = style == Style.East && i % 3 != 0
        val top = (north && (i == 1 || i == 11)) || (corner && (i == 1 || i == 11 || i == 4 || i == 8)); val foot = (north && (i == 5 || i == 7)) || (corner && !top)       // wide at the top, or wide at the foot
        val upper = if (corner && (i == 4 || i == 8)) 2.0 / 3 else 0.0; val lower = if (corner && (i == 2 || i == 10)) 1.0 / 3 else 1.0
        val tall = if (north) (if (f.cell.w > .3) .5 else if (top || foot) .25 else .5) else f.cell.h; var k = 1f
        while (true) { val sz = size * k; val small = maxOf(size * .72f * k.coerceAtLeast(.8f), leastSign); val lh = sz * 1.3f; val sh = small * 1.35f; val gap = sz * .3f
            for (n in (if (items.isEmpty()) 0 else 1)..items.size) { val high = sh + n * lh; if (high > tall - .02) break
                val y0 = if (top) upper + .014 else if (foot) lower - .014 - high else f.cell.cy - high / 2; val out = ArrayList<Word>()
                val signY = if (top) y0 + n * lh else y0; out += Word(sign, room(style, i, f.cell, signY + sh / 2).second.toFloat(), signY.toFloat(), small, Kind.Sign)
                var at = 0; for (r in 0 until n) { val y = y0 + r * lh + if (top) 0f else sh; val a = room(style, i, f.cell, y + lh * .12); val b = room(style, i, f.cell, y + lh * .95); val wide = minOf(a.first, b.first) - .022; val mid = if (a.first < b.first) a.second else b.second
                    val row = ArrayList<Pair<String, Kind>>(); var w = 0f
                    while (at < items.size) { val x = measure(items[at].first, sz) + if (row.isEmpty()) 0f else gap; if (w + x > wide) break; w += x; row += items[at++] }
                    var x = (mid - w / 2).toFloat(); row.forEachIndexed { j, (t, kind) -> val tw = measure(t, sz); if (j > 0) x += gap; out += Word(t, x + tw / 2, y.toFloat(), sz, kind); x += tw } }
                if (at == items.size) return out }
            k *= .92f; if (k < .3f) return listOf(Word(sign, f.cell.cx.toFloat(), f.cell.cy.toFloat() - small, small, Kind.Sign)) + items.mapIndexed { j, (t, kind) -> Word(t, f.cell.cx.toFloat(), (f.cell.cy + j * .02).toFloat(), sz, kind) } }
    }
}
