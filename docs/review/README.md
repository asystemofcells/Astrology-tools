# Review sheets

Made by `python3 tools/content/make_review.py` from `content/`. Do not edit them by hand.

**For Shashwata R. Baliga.** Open a sheet in a browser and print it (landscape), or read it on a tablet. English and Hindi stand side by side, with a box to tick and a column for corrections. In the order that helps most:

1. `2-observances.html`: names and checklists of the 56 observances. Shown in the free Android app.
2. `1-guide.html`: the 19 guide entries. Shown in the free Android app.
3. `6-app-words.html`: 668 words and notes on the screens.
4. `3-terms.html`: 283 short definitions.
5. `7-greetings.html`: titles and messages of the 66 greeting cards.
6. `4-yogas.html` and `5-lal-kitab.html`: 82 yoga rules with their sources, and the Lal Kitab houses. Shown in the Jyotish Workbench only.

**For a native Bengali and a native Odia speaker.** `to-write-bn-or.csv` opens in any spreadsheet: 1817 pieces of text with the English and Hindi beside them. Until they are written the apps show English and say so.

**Putting approvals in.** Correct the text in `content/` (or its source in `content/src/`), add the entry's id to `content/src/approved.json`, run `python3 tools/content/apply_review.py`, then `python3 tools/content/check.py`. The note "Draft text" disappears from that entry in every app.
