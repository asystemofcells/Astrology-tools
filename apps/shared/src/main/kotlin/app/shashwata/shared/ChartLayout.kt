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
}
