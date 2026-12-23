# Chart styles

The three styles are layouts of the same data (`ChartLayout`, unit square, y down). Nothing is recalculated when the style changes.

- **South Indian:** the twelve signs are fixed in a 4×4 ring: Mesha in the top row, second column, then clockwise. The lagna sign is marked.
- **North Indian:** the twelve *houses* are fixed; house 1 is the top diamond and houses run anticlockwise. Each cell shows the sign that falls in that house.
- **East Indian:** a ring of twelve house cells. This is a simplified layout: houses numbered from the lagna, anticlockwise from the top. It is not the Bengal printed convention in every detail; recorded as a TODO for her review in STATUS.md.

Planets are written as two-letter labels (Su Mo Ma Me Ju Ve Sa Ra Ke), in Hindi as सू चं मं बु गु शु श रा के; Bengali and Odia keep the Latin ones until a native speaker gives theirs. A divisional chart uses the same layouts with the varga lagna and varga signs (`Vargas.chart`).
