# jseshUnicodeCatalogue

Produces a PDF catalogue of the signs in JSesh's built-in fonts that have a Unicode equivalent, to check the MdC → Unicode table (`jsesh.model.unicode.MdcUnicodeTable`).

For each sign, the catalogue gives: the sign code, the JSesh glyph, the Unicode string that JSesh would export for that code (drawn with a Unicode hieroglyphic font), and its code points. If the font cannot display the string, the line is shown in red. Approximate equivalences (green in M.-J. Nederhof's tables, which JSesh exports only on request) are shown in green.

```bash
./gradlew :jseshUnicodeCatalogue:run
```

The PDF is written to `jseshUnicodeCatalogue/build/unicode-catalogue.pdf`.

Options:

- `-Pfont=<file .ttf/.otf>`: the Unicode font. By default, NewGardinerOmni (Mark-Jan Nederhof), looked up in `~/Library/Fonts` (`NewGardinerOmni4.ttf`, then `NewGardinerSMP.ttf`, which only covers the base block). Andrew Glass's Egyptian Text font also works.
- `-Poutput=<file.pdf>`: the file to produce.

The JSesh signs are drawn to scale (A1 has the same height in both columns), and are reduced only when they do not fit in their cell.
