package app.shashwata.shared

/**
 * Geometry of the three chart styles on a unit square (0..1, y down). A cell is where a sign or house label and its planets are drawn.
 * South Indian: signs are fixed (Mesha top row, second from left) and run clockwise. North Indian: houses are fixed, the lagna is the top
 * diamond and houses run anticlockwise. East Indian: the same fixed ring as the south style but houses numbered from the lagna.
 * Layouts are documented in docs/methods/chart-styles.md.
 */
object ChartLayout {
    data class Cell(val index: Int, val cx: Double, val cy: Double, val w: Double, val h: Double)
    enum class Style(val id: String) { North("north"), South("south"), East("east") }

    /** South: sign 0..11 to a cell in a 4x4 ring. Row/col of each sign, clockwise from top second column. */
    private val southRC = listOf(0 to 1, 0 to 2, 0 to 3, 1 to 3, 2 to 3, 3 to 3, 3 to 2, 3 to 1, 3 to 0, 2 to 0, 1 to 0, 0 to 0)
    fun south(): List<Cell> = southRC.mapIndexed { i, (r, c) -> Cell(i, (c + 0.5) / 4, (r + 0.5) / 4, 0.25, 0.25) }
    /** East: house 1..12 (index 0..11) placed on the same ring, house 1 at the top second column, running anticlockwise. */
    fun east(): List<Cell> = (0 until 12).map { h -> val (r, c) = southRC[(12 - h) % 12].let { if (h == 0) southRC[0] else it }; Cell(h, (c + 0.5) / 4, (r + 0.5) / 4, 0.25, 0.25) }
    /** North: house 1..12 (index 0..11). Centres of the twelve triangles/diamonds of the diagonally cut square. */
    fun north(): List<Cell> = listOf(
        Cell(0, .50, .25, .5, .5), Cell(1, .25, .125, .25, .25), Cell(2, .125, .25, .25, .25), Cell(3, .25, .50, .5, .5), Cell(4, .125, .75, .25, .25), Cell(5, .25, .875, .25, .25),
        Cell(6, .50, .75, .5, .5), Cell(7, .75, .875, .25, .25), Cell(8, .875, .75, .25, .25), Cell(9, .75, .50, .5, .5), Cell(10, .875, .25, .25, .25), Cell(11, .75, .125, .25, .25))

    /** What is written in each cell: for south the cells are signs, for north and east they are houses and carry their sign. */
    data class Filled(val cell: Cell, val sign: Int, val house: Int, val items: List<String>, val isLagna: Boolean)
    fun fill(style: Style, lagnaSign: Int, occupants: Map<Int, List<String>> /* sign -> labels */): List<Filled> {
        return when (style) {
            Style.South -> south().map { c -> Filled(c, c.index, ((c.index - lagnaSign + 12) % 12) + 1, occupants[c.index].orEmpty(), c.index == lagnaSign) }
            Style.North -> north().map { c -> val s = (lagnaSign + c.index) % 12; Filled(c, s, c.index + 1, occupants[s].orEmpty(), c.index == 0) }
            Style.East -> east().map { c -> val s = (lagnaSign + c.index) % 12; Filled(c, s, c.index + 1, occupants[s].orEmpty(), c.index == 0) }
        }
    }

    /** One word inside a chart: its middle ([x], the unit square) and top [y], its [size] and what it is. */
    data class Word(val text: String, val x: Float, val y: Float, val size: Float, val kind: Kind)
    enum class Kind { Sign, Lagna, Planet }
    /** The width and the middle of a cell at height [y]: a North cell narrows towards its point, so a line there must be shorter. */
    private fun room(style: Style, i: Int, c: Cell, y: Double): Pair<Double, Double> {
        if (style != Style.North) return c.w to c.cx
        return when (i) { 0, 3, 6, 9 -> (0.5 - 2 * kotlin.math.abs(y - c.cy)) to c.cx; 1, 11 -> (0.5 - 2 * y) to c.cx; 5, 7 -> (0.5 - 2 * (1 - y)) to c.cx
            else -> (0.25 - kotlin.math.abs(y - c.cy)).let { w -> w to (if (c.cx < .5) w / 2 else 1 - w / 2) } } }

    /**
     * Where every word of a cell goes so that none touches a line of the chart, however many planets stand there. [size] and [line] are the letter
     * size and line height as parts of the chart's side; [measure] gives a word's width, as a part of the side, at a letter size. The letters shrink only when they must.
     */
    fun words(style: Style, f: Filled, lagna: String, size: Float, measure: (String, Float) -> Float): List<Word> {
        val items = (if (f.isLagna) listOf(lagna to Kind.Lagna) else emptyList()) + f.items.map { it to Kind.Planet }; val sign = (f.sign + 1).toString(); val i = f.cell.index; val top = style == Style.North && (i == 1 || i == 11); val foot = style == Style.North && (i == 5 || i == 7)
        val tall = if (style == Style.North) (if (f.cell.w > .3) .5 else if (top || foot) .25 else .5) else f.cell.h; var k = 1f
        while (true) { val sz = size * k; val small = size * .72f * k.coerceAtLeast(.8f); val lh = sz * 1.3f; val sh = small * 1.35f; val gap = sz * .3f
            for (n in (if (items.isEmpty()) 0 else 1)..items.size) { val high = sh + n * lh; if (high > tall - .02) break
                val y0 = if (top) .014 else if (foot) 1 - .014 - high else f.cell.cy - high / 2; val out = ArrayList<Word>()
                val signY = if (top) y0 + n * lh else y0; out += Word(sign, room(style, i, f.cell, signY + sh / 2).second.toFloat(), signY.toFloat(), small, Kind.Sign)
                var at = 0; for (r in 0 until n) { val y = y0 + r * lh + if (top) 0f else sh; val a = room(style, i, f.cell, y + lh * .12); val b = room(style, i, f.cell, y + lh * .95); val wide = minOf(a.first, b.first) - .022; val mid = if (a.first < b.first) a.second else b.second
                    val row = ArrayList<Pair<String, Kind>>(); var w = 0f
                    while (at < items.size) { val x = measure(items[at].first, sz) + if (row.isEmpty()) 0f else gap; if (w + x > wide) break; w += x; row += items[at++] }
                    var x = (mid - w / 2).toFloat(); row.forEachIndexed { j, (t, kind) -> val tw = measure(t, sz); if (j > 0) x += gap; out += Word(t, x + tw / 2, y.toFloat(), sz, kind); x += tw } }
                if (at == items.size) return out }
            k *= .92f; if (k < .3f) return listOf(Word(sign, f.cell.cx.toFloat(), f.cell.cy.toFloat() - small, small, Kind.Sign)) + items.mapIndexed { j, (t, kind) -> Word(t, f.cell.cx.toFloat(), (f.cell.cy + j * .02).toFloat(), sz, kind) } }
    }
}
