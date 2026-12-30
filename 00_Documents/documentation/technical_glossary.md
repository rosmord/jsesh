# JSesh technical glossary

JSesh is old, and its vocabulary comes from several sources: Egyptology, the Manuel de
Codage, typesetting, and thirty years of code. Some words are used for two different
things (*wrap*, *scope*, *ligature*, *glossary*). This file defines the words which
are easy to misunderstand when reading the code.

It is a reference for **human** programmers. For how to *use* the library, see
[programmer_documentation.md](programmer_documentation.md); for the syntax of the
encoding, see [manuel-de-codage.md](manuel-de-codage.md); for the packages which may
depend on which, see [jsesh-package-dependencies.md](jsesh-package-dependencies.md).

**Conventions.** Class names are given without their package when the package is the
obvious one (`jsesh.model` for the model, `jsesh.render.*` for rendering). Each entry
says, when it matters, **where the information lives**:

- *document*: in the model, so saved, exported and copied;
- *style*: in `JSeshStyle`, so a rendering parameter (the document may save part of it);
- *editor only*: a view option of the Swing editor, not saved, exported or copied.

**Adding an entry.** Keep it short (2-4 lines), name the classes, and say what the term
is *not* when there is a trap. Entries are alphabetical inside each section.

## Index by domain

- [Line wrapping and pages](#line-wrapping-and-pages): hard line break, soft wrap, wrap
  width, wrap to component width, pagination, line alignment, logical line, justification,
  wrap in zone
- [Text and model](#text-and-model): quadrat, hbox, inner group, ligature, insert,
  overwrite (overlay), simple MdC, stack, Unicode export, absolute group, philology, kerning, cartouche loop kerning, absolute tab, tab (tab stop, tab cell, tab
  column), running annotation, margin note, text block, retrograde writing, quadrat direction, zone, free zone, picture, layout settings, unit, document header, scope, position, range,
  mark, caret granularity, alphabetic text, superscript, sign id, ignored sign
- [Parsing and writing MdC](#parsing-and-writing-mdc): MdC, literal AST, model builder, lexer
- [Signs and fonts](#signs-and-fonts): embedded sign, embedded picture, Gardiner code, phonetic code, shape
  repository, sign icon, hieroglyph database, glossary, hieroglyph resources, possibility list
- [Rendering](#rendering): style, render context, layout unit, view, layout, lone sign
  fitting, text geometry, device, sign annotation
- [Editor and user interface](#editor-and-user-interface): document, text model, template,
  workflow, active view, enabled state, action id, labels, interface scale, nominal size, palette sign height,
  command finder, context menu, document resources, document settings, former menu path,
  model (document settings), editing session, typing in progress
- [Project and build](#project-and-build): modules, JS port, fixtures, genuine singletons

---

## Line wrapping and pages

The word *wrap* names two unrelated things in the code. The first one is about lines of
text (this section). The second one, *Wrap in Zone*, is about zones (see below). Do not
mix them up.

### Hard line break

An explicit end of line (`!` in MdC; end of column in vertical text). It is a
`TopItem` of the model, `LineBreak`: it is part of the document, and it is saved,
exported and copied. Compare with [soft wrap](#soft-wrap).

The *end of page* (`!!`) is the same kind of thing: `PageBreak`. In a zone, a page break is
read as a line break (`!`) when parsing MdC, and the editor inserts a line break instead. Both implement `LineEnd`: they carry the
[alignment](#line-alignment) of the line they end.

### Soft wrap

A line end which is **not** in the text: the layout cuts the line because the next
element would not fit in the available width. Nothing is added to the model, and no
view is added either, so that the index of a subview is still the index of the model
child (carets, selections and `MDCViewUpdater` are not affected).

- Done by `LineLayout`, for horizontal text only. **Columns are never wrapped.**
- Active when `GeometrySpecification.isWrapping()` is true, i.e. when a page is defined
  or when `wrapWidth` is positive.
- Never cut: an alphabetic run is cut only after a space or punctuation (or anywhere in
  a word longer than a line), and an element kerned to the previous one stays with it.
  An element wider than the line is placed alone on its line.
- Where it lives: *style* (the width), never *document* (the cuts themselves).

### Wrap width

The width at which lines are cut (`GeometrySpecification.wrapWidth`, in
[layout units](#layout-unit), margins included; 0 means "no wrapping"). It comes
from one of the following, from the strongest to the weakest:

1. **the page** (`PageSpecification`): when a page is defined, its usable width is used
   and `wrapWidth` is ignored. *Document* (it is saved in the document header);
2. **the width of a zone** (`%zone[width=…]`): a horizontal zone with a width wraps its own
   content at that width, and never inherits the wrapping of the enclosing text
   (`Layout.zoneRenderContext`). *Document*;
3. **`wrapWidth` in the style**: set by the code which embeds JSesh. *Style*;
4. **the width of the editor window**, see next entry. *Editor only*. The page prevails
   over it (`JMDCEditor.getDisplayRenderContext`).

`GeometrySpecification.maxLineWidth()` is the width available for the *content* of a line.

### Wrap to component width

The **only** kind of wrapping which depends on the current state of the editor. When
`JMDCEditor.setWrapToComponentWidth(true)` (menu *View > Wrap Lines*,
`ToggleWrapLinesAction`, remembered in the user preferences), the lines are cut at the
width of the component (in pixels, divided by the editor's scale). The editor tracks the
width of its viewport (`Scrollable`) and lays the text out again when it is resized.

It is a **view option**: it is added to the render context of the editor's own view by
`getDisplayRenderContext()`, and nowhere else. So the document and its style do not change,
and printing, exporting and copying are not affected. The sign palette uses it for sign
descriptions.

In this mode, the display is optimised for reading, not WYSIWYG: the
[alignment of the lines](#line-alignment) is ignored (`LayoutOptions.ignoreLineAlignment`,
set by `getDisplayRenderContext()`). The content of a zone keeps its alignment, as it has its
own width (`Layout.zoneRenderContext` resets the option).

*JS port*: `<jsesh-editor wrap-lines>` (`EditorView.wrapLines`); `<jsesh-text>` has no
such attribute (use `jseshStyle.geometry.wrapWidth`).

### Pagination

Cutting the text into pages: a line which does not fit in the page height goes to the top
of the next page. It needs a page *with a height* (`PageSpecification.isPaginated()`);
a page without height only wraps lines. To draw a fragment (a selection copied as a
picture), which should be neither as tall nor as wide as a page,
`GeometrySpecification.Builder.withoutPagination()` replaces the page by a
[wrap width](#wrap-width). In the view, pages are stacked, `pageStride()` apart (page height
plus `PAGE_GAP`).

On a page, right-to-left text starts at the right margin
(`GeometrySpecification.startMargin()`): the document view is as wide as the page, and
mirrored across this width.

### Line alignment

How a line is placed in the width available to it: `LineAlignment` (`jsesh.sharedvocabulary`),
`START` (the default), `END`, `CENTER` or `JUSTIFY`. Written on the [hard break](#hard-line-break)
which ends the line: `-![align=center]`, `-!=150%[align=end]`, `-!![align=justify]`. *Start*
and *end*, not *left* and *right*: the layout works in left-to-right coordinates, and
right-to-left text is drawn mirrored, so a *start* line is on the right there.

- A line break without `align` is `START`. The last line of a text or zone, when it has no
  line break, takes the alignment of the line before it.
- The width: the page's usable width or the zone's width if there is one
  (`GeometrySpecification.maxLineWidth()`), else the visible width of the longest line of the
  text (or zone).
- Applied by `LineLayout` at the end of the layout (`LineAccumulator.alignTo`).
- Ignored when [wrapping to the component width](#wrap-to-component-width).
- **Columns** (vertical text) use the same `align` option and the same enum, along the y axis:
  `START` is the top, `END` the bottom, `JUSTIFY` shares the free height between the units of
  the column. The height: the usable height of the page if it has one, or the height of a
  `%zone[layout=columns,height=…]`, or `GeometrySpecification.columnHeight` (minus the top margins)
  (`GeometrySpecification.maxColumnHeight()`), else the visible height of the longest column.
  Applied by `ColumnLayout` (`LineAccumulator.alignVerticallyTo`). The view of the line break,
  which gives a column its minimal size, is not part of the aligned content
  (`LineAccumulator.addColumnEnd`). Columns are never wrapped, so their alignment is **not**
  ignored when wrapping to the component width (their height doesn't depend on the window).
  The direction of the text doesn't change it (the mirroring is horizontal).
- Editor: `JMDCEditorWorkflow.lines().getAlignmentAtCaret()` (empty when the selected lines differ:
  the *mixed* state) and `setAlignment(...)`, shown by the combo box of the editor's
  toolbar (`JSeshViewComponent`; its label and icons follow the orientation and direction of
  the text at the caret). A new line break copies the alignment of the line where it is
  inserted.

### Logical line

A logical line is the text between two [hard breaks](#hard-line-break). When it is [soft-wrapped](#soft-wrap), it works as a paragraph in most word processors, and is drawn as several lines, with the same alignment. If the alignment is  `JUSTIFY`: the last line drawn is START aligned in practice.
  
When the text is not soft-wrapped, a logical line works as a single line or column, depending on the text orientation.

### Justification

The `JUSTIFY` [alignment](#line-alignment): the free space is shared between the units of the
line (a sign, a run of alphabetic text, or a group of kerned elements:
`LineAccumulator.justifyWidthTo`). It always applies, however large the spaces, except to the
last part of a [soft-wrapped](#logical-line) line. A line with a single unit, which has nothing
to distribute, stays at the start. The global
`LayoutOptions.justified` boolean, which justified the whole text, has been removed.

### Wrap in Zone / Unwrap Zone

*Not* a line wrap. *Wrap in Zone* (Text > Zone) puts the selection inside a `%zone(...)`;
*Unwrap Zone* (`ActionsID.UNWRAP_ZONE`, `JMDCEditorWorkflow.zones().unwrap()`) replaces the
innermost zone around the cursor with its content. See [zone](#zone).

### Known limitations of wrapping

- Up, Down, Home and End are model-based: a wrapped paragraph counts as one line.
- *View > Show Line Breaks* draws a return arrow on hard line breaks only; a soft wrap has
  none, which is how you tell the two apart. Editor only; not ported to the JS port.
- Any change to wrapping or layout must be mirrored in `jsesh-js/packages/core`
  (`render/layout.ts`), with the fixtures re-exported (see [fixtures](#fixtures-js-export)).

---

## Text and model

The model is a tree: `HieroglyphicText` → `TopItem`s (`Cadrat`, `Cartouche`, `LineBreak`...)
→ `HBox` → `HorizontalListElement`s (`Hieroglyph`, `InnerGroup`s, `ComplexLigature`).

### Absolute group

`AbsoluteGroup` (`a**b`): signs placed at explicit coordinates (`{{x,y,scale}}`, in
thousandths of the height of A1). It needs at least two signs.

### Absolute tab

`AbsoluteTab` (`?N`, formerly `TabStop`): the next item is placed at an absolute position
from the start of the line, in tab units (`tabUnitWidth`); from Winglyph. `HRule`
(`{lA,B}`) is a thin horizontal rule, `{LA,B}` a wide one, **not** in tab units: it is drawn
from `A` % to `B` % of the *rule width*. The rule width (the width of its view) is the width
available: at least one quadrat; else the width of its zone, or the usable width of the page;
else the width of the text (`LineLayout.fitRules`). The percents start at the beginning of
the text, so from the right edge in right-to-left text. `A` and `B` are clamped to 0–100 and taken
in order (`HRule.startFraction()`/`endFraction()`).
Not to be confused with the dynamic [tab](#tab-tab-stop-tab-cell-tab-column) `%tab`.

### Alphabetic text

Latin, transliteration, Greek, Coptic... written as a block in MdC (`+lsome text+s`). In the
model each character is one `AlphabeticCharacter`, so that the caret can move in the text;
writers gather them back into runs (`jsesh.model.tools.AlphabeticRuns`). MdC `^x` is *one*
character (an uppercase `x`).

### Caret granularity

`CaretGranularity`: `QUADRAT` (the caret stands between top-level items) or `INNER` (it
also stands between the rows and elements inside a quadrat). `PositionNavigator` lists the
places where the caret may stand for a given granularity.

### Hbox

`HBox`: one row of a quadrat, a horizontal list of elements. A `Cadrat` is a vertical
list of `HBox`es (`a:b` is two rows, `a*b` is one row of two elements).

### Inner group

`InnerGroup`: base class of the things which can stand in a row: `Hieroglyph`,
`Ligature`, `Cartouche`, `SubCadrat`, `Philology`, `Overwrite`, `Insert`, `Stack`, `AbsoluteGroup`,
`Kerning`. Not to be confused with a `TopItem` (which stands in the text itself).

### Insert

`Insert` (`%insert[dir=bs](D36,(n:t))`): a group placed in the free space of a sign,
computed from the actual shapes. Its two children are `SubCadrat`s in reading order; the
`target` option says which one is the main element. Compare with [ligature](#ligature).
In Unicode, the container always comes first, whatever the reading order: see
[Unicode export](#unicode-export).

### Kerning

`Kerning` (`%hkern`, `%vkern`): an operator which moves the groups before and after it
closer. It has no content, and acts only on its own axis (`KerningAxis`); elsewhere it is
ignored. *View > Show Kerning Marks* is an *editor only* option.

### Cartouche loop kerning

The ends of a regular cartouche (`CartoucheType.CARTOUCHE`) and of a circular enclosure (`CIRCULAR_ENCLOSURE`) act as if a kerning (`%hkern`, `%vkern`
in columns) was active between the loop and the content, as in Nederhof's RES: a small sign
in the middle of the line (the `ra` of `<-ra-wsr-s-C10->`) slips into the bulge of the loop, instead of
stopping at its chord. It is on by default (`[kern=no]` turns it off), and independent of `Kerning` elements. `Layout.visitCartouche`
moves the content towards each end, up to the usual margin (`cartoucheMargin`) from the curve, and the view gets
shorter accordingly; the drawing only depends on the view's size. The curve is shared with the
drawing (`CartoucheLoops`), and the computation uses `Kerner.shiftTowardsShape`. The chords never
cross. The *chord* is the straight line across the text where the body of the cartouche stops, and
where the loop starts. Serekh and castle have no loops, and are not concerned (hwt: see below). `CartoucheLoops.curve` is given the type, because only the second part of a cartouche has a double line.

Spaces (`.`, `..`) count here, unlike for `%hkern`: a space at the start or the end of a cartouche
is room the user asked for, and the loop does not enter it (this also keeps the cursor inside the
cartouche). The kerning is turned off for one cartouche with the option `[kern=no]` after it
(`<-ra->[kern=no]`, `<-ra->[fill,kern=no]`; `Cartouche.isKernLoops()`), or with the menu item
*Fit signs into the ends* (a toggle, next to *Fill the tab cell*, with the same targets).

**Hwt squares.** The same switch applies to a hwt enclosure (`<h1-...-h2>`), whose ends have no loop but
may have a small square in a corner (`CartouchePart` `SECOND`: bottom in lines, `THIRD`: top; the
mirror in columns). The square, *considered as filled*, and the end line are the obstacle
(`HwtSquares.obstacle`); the margin is the one of a hwt (`cartoucheMargin` + line width), so signs which reach
the square keep exactly the usual layout. Signs which stay clear of the square (the `t` of `<h1-H-bit-t:.-h2>`, lifted by the space
under it) slip over it, up to the end line. The squares are given in layout coordinates, where `SECOND` is
always the low side across the text (also in right-to-left text), and a test checks that they are where
`HwtDrawer` draws them. Spaces are seen differently: only a space which makes a whole quadrat counts (`..` at the
end of the hwt is room the user asked for), the one of a stack such as `t:.` is only there to lift the sign
(`ViewOutlineExtractor.Spaces.STANDALONE`). Hwt ends without a square (`h1`) are not kerned.

**Hwt square size.** By default the squares of a hwt have the size `hwtSquareSize` of the style. `[square=N]` after the
enclosure (`<h2-i-h3>[square=30]`, combinable: `[fill,kern=no,square=30]`; `Cartouche.getHwtSquarePercent()`, 0 = default)
makes it N % of the dimension *across* the text (the height of the enclosure in a line, its width in a column). As the
length reserved for an end depends on it, `Layout.visitCartouche` first computes the cross dimension, then the end lengths
(`CartoucheSizeHelper.hwtSquareSize`). Menu: Format ▸ "Hwt square size" and the context menu
(`SetCartoucheHwtSquareAction`). Not yet in the JS port.

The default itself can be set for the document or for a zone: layout setting `hwtsquaresize` (`%zone[hwtsquaresize=25](...)`,
header `++JSesh_hwtsquaresize 25 +s`; % of the unit, so of a quadrat height, not of the enclosure). It is mapped to
`GeometrySpecification.hwtSquareSize` by `LayoutSettingsApplier`, like the other lengths; the style's default is thus
the one of the enclosing zone, and `[square=N]` on one enclosure still wins.

### Ligature

Three things share the word:

- `Ligature` (`a&b`): signs joined, the smaller one placed in a *ligature zone* of the
  larger one (or a predefined ligature, if one exists). Only signs, not groups;
- `ComplexLigature` (`t^^^w`, `w&&&t`): a whole group placed in the ligature zones of a
  sign. It is a `HorizontalListElement`, not an `InnerGroup`;
- the **legacy ligatures** of the *Text* menu: the old operators, kept in their own submenu.

For placing a group using the real shapes, use an [insert](#insert).

### Mark, position, range

- `MDCPosition`: a place in the text. A plain immutable value, **a path of integers** in the
  tree (all but the last are child indices, the last is a *gap* index). It holds no
  reference to the text: ask the `HieroglyphicText`.
- `MDCRange`: two ordered positions. Use `MDCRange.ofUnordered` for a user selection.
- `MDCMark`: a long-term position which **follows the modifications** of the text, like a
  mark of the Tk text widget. Must be released.

### Overwrite

`Overwrite` (`a##b`): one sign drawn over another (the second one is on top). This is
what Unicode calls an **overlay** (`OVERLAY MIDDLE`, U+13436): signs stacked at their
centres. [`%stack(g1,g2)`](#stack) is the generic version, for groups. Unlike an [insert](#insert),
an overlay places no sign into the free space of the other. See
[Unicode export](#unicode-export) for the order of the signs.

### Simple MdC

*Copy as > Simple Manuel de Codage Text* (`jsesh.io.mdc.SimpleMdCConverter`). A fallback format
for software which doesn't know the recent extensions of JSesh's MdC. It keeps quadrats made
of signs (`*`, `:`), sub-quadrats and ligatures (`&`) of two or three signs. Anything else
(longer ligatures, stack, overwrite, absolute group, insertions and `&&&` ligatures of more than three signs) becomes a sequence of
one-sign quadrats; an insertion or a complex ligature of two or three signs becomes a ligature (`a&b`, in reading order); zones are replaced by their content; tabs, rules, pictures and kerning are
dropped. No sign is lost, but the layout is approximate. An embedded sign (`sign1`) is written
with its "variant of" Gardiner code if it has one, else with its own code (so it won't render
elsewhere). *Not* the same as the normalised MdC of `MdCModelWriter#setNormalized`, which only
rewrites sign codes.

### Stack

`Stack` (`%stack(D36:n,t*w)`): two groups drawn one over the other, centered (the second one
is on top). It is to groups what [`a##b`](#overwrite) is to signs. Its two children are
`SubCadrat`s, so stacks can be nested. In the editor: *Text* menu, *Stack groups*, which groups
the two selected items (or the two items before the cursor). Written to Unicode as an
overlay, like `Overwrite`.

### Unicode export

`jsesh.model.unicode.MdCToUnicodeConverter`. With format controls (Unicode 17, block
U+13430-U+1345F), it writes:

- quadrats and groups with `VJ` (`:`), `HJ` (`*`), and `BEGIN/END SEGMENT` where precedence
  requires it (insertions bind tighter than overlay, then `HJ`, then `VJ`);
- an **insertion** as *container, control, inserted sign*, in any reading order. `dir=s` and
  `dir=e` have no Unicode control: the signs are written in reading order, with no control;
- an **overlay** in *graphical order* (the sign drawn last comes last, as in the MdC). The signs are
  **not** sorted by `kEH_Cat`, as UAX #57 revision 7 says they should: the published data doesn't follow that
  rule consistently;
- mirroring (`MIRROR HORIZONTALLY`) and rotation (a *variation sequence*, only if Unicode defines it for the
  sign), in this order; shading as *damage modifiers* (U+13447-U+13455).

If a sign has no Unicode equivalent, no control is written around it. Cartouches are not encoded
yet, and the JS port has no Unicode export.

The sign table is `jsesh.model.unicode.MdcUnicodeTable`. It distinguishes:

- **exact equivalent**: from our own `mdc2unicode.txt`, or a conversion M.-J. Nederhof considers
  confirmed (blue in his tables);
- **approximate equivalent**: a JSesh sign with no Unicode character of its own, mapped onto the
  nearest one (green in Nederhof's tables; e.g. `A1B`, a linear `A1`, → U+13000, `A1`). Only used if
  asked for (`MdCToUnicodeConverter.setIncludeApproximations`, clipboard preference); otherwise the
  sign is written as its MdC code;
- **composition** (purple in Nederhof's tables): a sign plus format controls or a variation selector.
  Never taken from `namemdc.csv`: rotations and layout are to be generated from the model.

The status of each entry of `namemdc.csv` is in `namemdc-status.csv`, generated from Nederhof's
PDF by `00_Documents/tools/extract_nederhof_status.py`.

### Philology

`Philology`: philological brackets. In current JSesh each mark (`[[`, `]]`...) is **a sign**;
a `Philology` element exists only when reading `.hie` files (tksesh), where the marks are
parentheses. The editor's command, `workflow.philology().add(type)` (`PhilologyEditing`),
follows the choice of the document (`HieroglyphicTextModel#isPhilologyIsSign()`).

### Quadrat (cadrat)

`Cadrat`: the "ideal square" of hieroglyphic writing, a group of signs written as a unit.
The French spelling stayed in the code: *cadrat* in English texts means *quadrat*.
`SubCadrat` is a quadrat-like group inside a row (`n*(t:r)`).

A sub-quadrat is a *syntactic* device, not a layout one. It is needed when a stack or a
sequence must sit inside a row (`n:(x:t)*nxt`, `(i-w)`), but a *useless* one — the only
content of the only row of its quadrat, as in `i-(mn:n)` — is dropped when reading
(`AstModelBuilder`) and not written (`MdCModelWriter`); `i-((mn:n))` is just `i-mn:n`.
See `Cadrat.uselessSubCadratContent()`.

Likewise, a sub-quadrat which only adds parentheses is flattened: `x*(a*b)` is `x*a*b`
(single-row sub-quadrat inserted in the row), `a:(b:c)` is `a:b:c` (sub-quadrat alone in its
row: its rows replace that row). Shaded sub-quadrats and ones with kerning operators are kept.
The model may keep the nested form while editing (`a:(b:c)` before adding `*t`); the flattening
happens when reading and writing MdC. See `Cadrat.withoutUselessSubCadrats()`.

### Retrograde writing

Layout setting `retrograde` (document, or zone with yes/no/inherit; default no). All the
signs are mirrored, as if they carried `\`, **and so is the content of every quadrat**
(`A1*B1` is drawn `B1*A1`, each sign facing the other way). The order of the quadrats along the
line does not change: it follows `dir` (`lr`/`rl`), which is independent. A `\` in a
retrograde text mirrors the sign back. Implemented by giving the quadrat-level views the
*quadrat direction* (`LayoutOptions.quadratDirection()`: the text direction, reversed when
retrograde), while the elements which structure the line (zones and their content, tabs, rules,
running annotations, breaks) keep the text direction. Each model element says which one it
follows: `ModelElement.followsQuadratDirection()`.

### Quadrat direction

The direction in which the content of a quadrat (and of a cartouche) is laid out and drawn,
as opposed to the *text direction*, which orders the quadrats along the line. They differ only
in retrograde writing (see above). Not to be confused with the direction of a zone
(`%zone[dir=rl]`), which is a text direction.

### Scope (text scope)

`TextScope`: a sequence of quadrat-level items that can be edited like a whole text. The
text itself is the root scope; the content of a cartouche or of a `SubCadrat` are nested
scopes, designated by a path. `ItemSequence` is the interface; `EditingScope` (in
`jsesh.document`) presents a scope of a `HieroglyphicTextModel` as if it was a whole text.
Here *scope* has nothing to do with zones, though a `ZoneContent` is a scope as well.

### Sign id (`\sid`)

A unique number carried by a real hieroglyph (not a space, a red point, a small text or a
philology mark) as the integer modifier `\sid` (`A1\sid2424`), so that a part of a text can be
quoted from outside as a list of ids. Not to be confused with the generic `\id` modifier,
which JSesh doesn't use any more. Ids are given **on request** (Text > *Number Signs*), by
`jsesh.document.SignIdManager`, according to its `Policy`: `UNMANAGED` (a bare
`HieroglyphicTextModel`: nothing is touched), `STRIP` (the document has no ids: those which
are inserted are removed) or `NUMBERED`. In a numbered document, an *insertion* (paste,
glossary, palette, typing) gives new ids; a *replacement* (group, explode, ligature, sign
modifiers, editing a line as MdC) keeps the ids which were in the replaced items, once each.
The highest id ever given, which never decreases, is stored in the header
(`++JSesh_max_sign_id N +s`, `SignIdsHeaderCodec`); the key's presence means "numbered".
`ModifiersList.equalsIgnoreId` ignores `\sid` (and `\id`).

Pictures and zones get an id too, drawn from the **same counter** as the signs: an id
designates one object of the text, whatever its type (the type is read from the model). They
keep it in `TopItem.getSid()`, outside their parameters records, and the MdC option is
`sid=N` (`%picture[ref=pic1,sid=12]`, `%zone[layout=columns,sid=7](...)`). The `ref` of a
picture is *not* its id: it names the SVG stored in the header, which may be placed several
times, while each occurrence has its own `sid`. Moving or resizing a picture (a replacement)
keeps its id; a pasted copy gets a new one. Quadrats, cartouches and lines have no id.

Ids start at 1: 0 is never given. When ids are used to denote positions, the convention is
that position `n` is just after the object whose id is `n`, and position 0 (`\sid0`) is the
start of the text. Such a position is not an `MDCPosition` (a path of integers in the tree,
see *Mark, position, range*): ids do not follow text order, so two of them can't be compared.
`SignIdManager.getId` also returns 0 for an item without id, which must not be read as
"start of the text".

### Ignored sign (`\i`)

A sign carrying the boolean modifier `i` (`A1\i`): drawn in gray, and not part of the text.
Sign searches (`jsesh.search.simple.SignStringSearchQuery`, `jsesh.search.wildcard.WildCardQuery`,
hence both document and folder search) skip such signs by default, so `A1-C1` finds `A1-B1\i-C1`;
the search form has a check box to take them into account. Whole-quadrat search
(`QuadratSearchQuery`) is exact and doesn't skip them.

### Superscript

`Superscript` (`|a-`): a text above the line, used for line numbers. A `TopItem`, allowed
at top level only.

### Tab, tab stop, tab cell, tab column

`Tab` (`%tab`, `%tab[n=3,align=end]`): a *dynamic* tab, as in a LaTeX `tabular`. The tabs
of a zone cut its lines into **tab cells**; a **tab stop** is a position, number *i*,
shared by all the lines of the zone (its **tab scope**), and pushed by the longest cell
which ends there. Stop 0 is the start of the line, never written. A **tab column** is the
interval between two consecutive stops; a cell may span several columns when indexes are
skipped.

- `n`: the absolute index of the stop (default: the previous tab of the line, plus 1);
- `align`: the alignment of the cell **before** the tab (default `start`). The cell after
  the last tab takes the alignment of the line.
- `%zone[tabgap=N]` (`ZoneParameters.tabGap`): the minimal space between a cell and the
  next stop; the quadrat gap by default.

Laid out only in zones (`TabLayout`, called by `LineLayout` and `ColumnLayout` at the end of
the layout, before line alignment); ignored in the main text, and after the first soft
wrap of a logical line. Also in the JS port. `TabLine` gives the stop index of a tab in
the model, and moves a tab to another stop (editor: Text > Tabs; View > Show Tabs). Spec and progress in todo 0131. Not to be
confused with the absolute tab `?N`.

### Running annotation (haplography, lacuna)

`RunningAnnotation` (`%haplography[size=200]`, `%lacuna[size=fill]`, kind
`RunningAnnotationKind`): a line drawn along the text (vertical in columns) to mark a stretch
of it. An *haplography* (running variant) has an arrow at each end; a *lacuna* (running
lacuna) is dashed. A `TopItem`, one quadrat across. `size` is a length in percent of a
quadrat, or `fill`: it then takes the rest of its line, or of its **tab cell** if the line has
tabs (`FillLayout.fillCell`, called by `TabLayout`), without pushing the tab stop. Read from the
legacy `^-..-..-^` and `?-..-..-?` (each dot is half a quadrat). Not a *fill zone*: that one is
ignored in tabbed lines. Rules in [manuel-de-codage.md](manuel-de-codage.md) §10.3.

### Fill cartouche

A `Cartouche` with `fill` (`<-ra-ms->[fill]`, `Cartouche.isFill()`): it takes the width of its
**tab cell**, or the free space of its line. A *filling view* like the running annotation with
`size=fill` and the [fill zone](#fill-zone), but with a **real natural length**, so that it
pushes the tab stops: all the filling cartouches of a column get the width of the widest.
Only if it is alone in its quadrat (`Cadrat.loneCartouche()`): the view the line sees is the
view of that quadrat (`Layout.fillingCartouche`). Stretching is **along the lines only**: the
quadrat is built again at its natural size (`Layout.fillCartouche`), then made longer by
`Layout.stretchCartouche`, which adds the extra length to the quadrat, its box and the
cartouche, and spreads the content; the height in lines (the width in columns) and the scale
of the signs don't change. Rules in [manuel-de-codage.md](manuel-de-codage.md) §10.4. Editor:
Cartouches > *Fill the tab cell* (`JMDCEditorWorkflow.cartouches().setFillAtCaret`).

### Top item

`TopItem`: an item of the text itself, between two `-`: a quadrat, a cartouche, a line or
page break, a zone, an absolute tab, a tab, a running annotation, a superscript, a rule, a
comment.

### Picture

`Picture` (`%picture[ref=pic1,x=..,y=..,width=..,height=..]`, `PictureParameters`): a top item
which draws an SVG [embedded picture](#embedded-picture) of the document. In a [free
zone](#free-zone), placed at its position and drawn behind the zones; elsewhere, in its line like a
large quadrat. The model only knows the code (`ref`); the layout and the drawing find the
picture through `JSeshRenderContext.pictureSource()`. In the editor, the *picture at the cursor*
(Text ▸ Picture ▸ *Edit Picture...*) is the selection if it is one picture, else the item just
before the cursor, else the one just after (`JMDCEditorWorkflow.getPictureParametersAtCaret`). Not a *sign picture* (exported bitmap or
vector picture of a text, `ExportPictures`), nor a sign icon.

### Zone

`Zone` (`%zone[options](content)`): an area of the text with its own layout (lines or
columns), direction and optional size. It is placed in the line like a large quadrat and
may contain anything a text contains, including other zones. Its only child is a
`ZoneContent` (a scope). The whole text plays the role of the outermost zone; its
settings are the `DocumentPreferences`.

Older code uses "zone" for the *selection*: the actions `ActionsID.SHADE_ZONE`,
`UNSHADE_ZONE`, `RED_ZONE`, `BLACK_ZONE` (formerly the workflow's `shadeZone`,
`paintZoneInRed`...) shade or colour the selected items, not a `%zone`. They are now
`JMDCEditorWorkflow.groups().setShaded(boolean)` and `setRed(boolean)`. The editing
commands for `%zone` are in `JMDCEditorWorkflow.zones()` (`ZoneEditing`).

The options of a zone are of two sorts (`ZoneParameters`): the *layout settings*, shared
with the document (see below), and the settings proper to a zone: `scale`, `width`,
`height`, `tabgap`, `separator`, `frame`, `fill`. Lengths are percents of the *unit* of the
document. With `scale=N`, the content is laid out at full size and its view is scaled by
N % (signs, gaps, lines and all); the lengths of the zone are then in its own quadrats.

### Zone shift

`%zone[shift=N]` (`ZoneParameters.shift`): the signed displacement of a zone across the line
of its parent, from its normal place (downwards in lines, towards the next column in
columns), in percent of the parent's quadrat. The line grows to contain the zone. Unlike
`x`/`y`, which are positions in a [free zone](#free-zone), it is relative, and ignored there.

### Zone rotation

`%zone[rotation=N]` (`ZoneParameters.rotation`): a zone of a [free zone](#free-zone) turned
by N degrees, clockwise, around its centre, frame included (0 to 359). Its `x`/`y` are those
of the box around the turned zone. In the views, it is the *rotation* of the zone's view
(`MDCView.setRotation`): the view keeps its own, unturned, width and height, and occupies
in its parent the box around it (`getOuterWidth`/`getOuterHeight`, used by
`getSubViewBounds`); `getRotationTransform` maps the view into that box, for drawing and
locating. Not to be confused with `MDCView.angle`, which turns the *content* of a view
around its origin without changing its place, nor with the `\R` rotation of a sign.

### Fill zone

A zone with `%zone[fill=yes]` (`ZoneParameters.fill`, `fills(parentHorizontal)`): it
stretches to take the free space of its line **in its parent**. Named by role, like the
gaps: the axis is the one of the parent's lines (width in a parent in lines, height in a
parent in columns), not of the zone's own text. Rules in
[manuel-de-codage.md](manuel-de-codage.md) §10.2.

- **Natural length**: the length of the zone along that axis before stretching, frame
  included (`MDCView.getNaturalLength()`, NaN for other views; `isFilling()`).
- Layout (two passes): the zone is first laid out at its natural size. At the end of the
  layout of its parent, before the line alignment, `FillLayout` (used by `LineLayout` and
  `ColumnLayout`) shares the free length of each line between its fill zones; `Layout.fillZone`
  (the `ZoneFiller`) then **rebuilds the content of the zone** from the model, with
  `ViewBuilder`'s sub-view builder (`Layout.setSubViewBuilder`), as if the zone had that
  length as `width` (`JSeshRenderContext.forZone(p, forcedWidth, forcedHeight)`).
- When the text is laid out again from the same views (the editor, after an edit),
  `FillLayout.prepare` places the zone at its natural length first, so that the wrapping of
  the lines doesn't depend on the previous fill.
- A running annotation with `size=fill` is a filling view too ([running annotation](#running-annotation-haplography-lacuna)): `FillLayout` just makes it longer (no content to build again).
- Not to be confused with *fitting* ([lone sign fitting](#lone-sign-fitting)), nor with
  the `.f`/`.h`/`.v` fillers of MacScribe (todo 0160).

### Free zone

A zone with `%zone[layout=free]` (`ZoneParameters.free`, `ZoneContent.isFree()`): its content
is not laid out in lines or columns, but holds zones and [pictures](#picture), each placed at
its own `x`, `y` (`ZoneParameters.x/y`, `PictureParameters.x/y`; read only in a free zone).
`Layout.layoutFreeItems`; the pictures are drawn first, behind the zones
(`ViewDrawer.drawSubViews`). Other items are wrapped in a zone when reading
(`AstModelBuilder.wrapForFreeZone`). `free` is **not** a [layout setting](#layout-settings):
`layout=free` is read apart, and a free zone has no orientation of its own. In the editor, a
picture is moved by dragging it, any item by Alt+drag (`FreeItemLocator`,
`JMDCEditorWorkflow.zones().moveFreeItem`). Rules in [manuel-de-codage.md](manuel-de-codage.md) §10.5.

### Layout settings

`LayoutSetting` (enum, the only place where their names are written) and
`TextLayoutSettings` (a set of values; unset ones are inherited): the settings of the
layout of a text, with the **same names and values** in zone options
(`%zone[linegap=50]`) and in the document header (`++JSesh_linegap 50 +s`):

| name | values | document default | meaning |
|---|---|---|---|
| `layout` | `lines`/`columns` | lines | orientation |
| `dir` | `lr`/`rl` | lr | direction |
| `quadratheight` | % | 100 | maximal height of a quadrat |
| `quadratwidth` | % | 122.22 | maximal width of a quadrat |
| `signheight` | % | 100 | height of A1 |
| `linegap` | % | 33.33 | space between two lines |
| `columngap` | % | 44.44 | space between two columns |
| `signgap` | % | 11.11 | space between signs: between the signs of a quadrat and its lines (`a*b`, `a:b`), and between two quadrats of a line or of a column |
| `cartouchelinewidth` | % | 5.56 | line of cartouches and zone frames |
| `cartouchemargin` | % | 11.11 | space between an enclosure (cartouche, serekh, hwt, fortified enclosure...) and its content, on all sides; also between the frame of a zone and its content |
| `textbaseline` | % | 22.22 | baseline of alphabetic text above the quadrats' bottom |
| `smalltextsize` | % | 40 | font size of small texts (`"..."`), before the scale modifier: `"abc"\200` is twice as big. As for any sign, a quadrat is limited to `quadratheight`, so a small text which gets higher than that is scaled down again |
| `hwtsquaresize` | % | 33.33 | default size of the squares of a hwt enclosure; the `[square=N]` option of an enclosure (% of its height) overrides it (see *Hwt square size*) |
| `fitsigns` | `yes`/`no` | yes | [lone sign fitting](#lone-sign-fitting) |
| `honourmaxquadratwidth` | `yes`/`no` | yes | in lines, scale quadrats down to `quadratwidth` (see [quadrat scaling](#quadrat-scaling)) |
| `uniformquadratscaling` | `yes`/`no` | no | scale a too large quadrat as a whole, with a single scale (see [quadrat scaling](#quadrat-scaling)) |
| `centresmallsigns` | `yes`/`no` | no | centre small signs |

The gaps are named by **role**, never by axis: `linegap` is always between lines, even in a
zone in columns. (In `GeometrySpecification`, the fields are still named by axis:
`lineSkip`, `columnSkip`, and `smallSkip` for `signgap`; `LayoutSettingsApplier` is the
only correspondence.)

### Unit (of a document)

`DocumentPreferences.unit` (`++JSesh_unit`, `GeometrySpecification.unit`): the height of a
quadrat, in points, 18 by default. It is the **only absolute length of the text**: the
lengths of the layout settings are percents of it, so changing it scales the whole
document. The page and the small body limit stay in points. Not to be confused with the
[layout unit](#layout-unit) (the unit of all the lengths of the geometry, in points).

### Document header

The `++JSesh_xxx value +s` lines at the start of a `.gly` file, read and written by
`DocumentHeaderCodec`. Since `JSesh_Info 2.0`: `JSesh_unit`, the layout settings
(`JSesh_linegap`...), `JSesh_smallbodylimit`, `JSesh_shading`, and the page. A header
without `JSesh_unit` is an old one (all lengths in points, `JSesh_line_skip`...), converted
without loss; the old keys are also written for older versions of JSesh
(`DocumentHeaderCodec.WRITE_LEGACY_KEYS`). The user's default preferences use the same
format. The [embedded signs](#embedded-sign-text-specific-sign) are header properties too
(`EmbeddedSignsHeaderCodec`), but they live in `MDCDocument`, not in the preferences.

### margin note

`%inmargin[...](...)` (`MarginNote`): a text (also called *marginalia*) written outside a line or column, anchored
on a point of it. It is *out of flow*: no advance, ignored by wrapping and justification
(`MarginNotePlacer`); lines only move apart when it doesn't fit between them. Not a
*superscript* (`|text-`, a small text *in* the line), and not the page margins.

### text block

A top item holding a text of its own (`TextBlock`): a zone or a margin note. Its child is a
`ZoneContent`, which is therefore *not* always the content of a zone.

---

## Parsing and writing MdC

### MdC (Manuel de Codage)

The plain-text encoding of hieroglyphic texts (`i-w-r:a-ra-m-p*t:pt`). See
[manuel-de-codage.md](manuel-de-codage.md).

### Literal AST and model

Two trees, with **no common types**, and neither package imports the other:

- the *literal AST* (`jsesh.parser.ast`, `AstDocument`) is what was written;
- the *model* (`jsesh.model`) is its interpretation.

`jsesh.mdcreader` bridges them (`AstModelBuilder`, `MDCParserModelGenerator`). The AST
stores the lexer's own enums, and their mapping to the model constants is done there.
`jsesh.parser` must not import `jsesh.model`.

### Lexer

`jsesh.parser.lexer.MdcLexer` and `MdcLexicon`, hand-written, on the generic scanner
framework of the `mdwlexer` module. `MDCParser` (recursive descent) drives it directly.
The JFlex and CUP generated versions are retired.

---

## Signs and fonts

### Embedded sign (text-specific sign)

A sign drawn by the user and stored **in one document**, not in the user's sign folder:
`sign1`, `sign2`... (*document*). `EmbeddedSignList`, owned by `MDCDocument` (not by
`DocumentPreferences`); saved in the header as the user's SVG file, base64-encoded, with a
rendering cache for the JS port (`EmbeddedSignsHeaderCodec`; format in
[embedded_signs.md](embedded_signs.md)).
Numbers are never reused (`JSesh_max_embedded_sign_id`). A sign may be a *variant of* a
Gardiner code, and is then proposed in that code's possibility list
(`EmbeddedSignPossibilityRepository`). Not a *user sign* (`US1A1`...), which belongs to
the user's sign folder and is shared by all documents.

### Embedded picture

An SVG drawing stored **in one document**, drawn by `%picture[ref=pic1]`: `pic1`, `pic2`...
(*document*). `EmbeddedPictureList` (`jsesh.document.pictures`), owned by `MDCDocument`; saved in
the header (`PicturesHeaderCodec`, format in [manuel-de-codage.md](manuel-de-codage.md) §12) as the
user's file, base64-encoded, with its size for the JS port. Numbers are never reused; only the
pictures used are written. The SVG is untrusted: `SvgSanitizer` cleans it, then `SvgPicture` draws
it with JSVG. Not an [embedded sign](#embedded-sign-text-specific-sign): a picture is not a sign
(no code in the possibility lists, no ligature zones, colours kept).

### Gardiner code and phonetic code

A *Gardiner code* names a sign by its place in Gardiner's list (`A1`, `G17`, `Aa1`). A
*phonetic code* is a short name (`n`, `nfr`; case matters: `A` is G1, `a` is D36). Both are
sign codes in MdC. `GardinerCode` is a value usable for sorting; `ManuelDeCodage` knows
which codes are standard (a genuine [singleton](#genuine-singletons)).

### Glossary

Two unrelated things:

- `Glossary` (`jsesh.glossary`): the user's map from a transliteration to **precomposed MdC
  text**, used for completion (a key may have several entries);
- the vocabulary of this file.

### Hieroglyph database

`HieroglyphDatabase`: what is known about signs (values, descriptions, variants) through
`SignInfo`. It knows **nothing about shapes**; they belong to a shape repository.

### Hieroglyph resources

`HieroglyphResources`: a record bundling a shape repository, a database and the
possibility repository (completion). Build it with `HieroglyphResourcesBuilder`
(`buildFull`, or `buildFullFromUserPreferences` for "use it like JSesh itself").

### Possibility list, possibility repository

What is proposed when the user types a code: `m` → `m`, G17, Aa15...; `a1` → A1 and its
variants; glossary words (`jsesh.glyphs.possibilities`). Each candidate is a `Possibility`,
a sealed interface: either `Possibility.Sign` (a single sign code) or `Possibility.MdCText`
(a Manuel de Codage text, inserted as is, e.g. a glossary word). A `PossibilitiesList` is
**immutable**: the possibility currently selected (cycled with the space key) is kept by
the editor (`PossibilitiesHandler`), which also remembers the last choice for each code
(typing `iw` again proposes the sign chosen last time in this editor). The choice is
forgotten when the list for the code changes (e.g. an embedded sign is added). A `PossibilityRepository` gives the list for a code; independent *sources*
(`SignDatabasePossibilities`, `GlossaryPossibilities`) are merged by order of preference
with `CompositePossibilityRepository` (`combine`); a source whose proposals depend on what
the others propose is a *decorator* (`EmbeddedSignPossibilityRepository`). Not to be
confused with the palette search, which asks the hieroglyph database directly.

The `PossibilityHandler` is now local to each component. It means that typing the same code in two different component may give a different sign. This is a change in the UI. With the addition of signs embedding, the old behaviour, with a shared list and position becomes illogical.

### Shape repository

`HieroglyphShapeRepository`: gives the drawing of a sign from its code. Implementations
are composable (`CompositeHieroglyphShapeRepository`: first font that has the sign wins),
or read a directory (`DirectoryHieroglyphShapeRepository`: the file name is the code), or
the built-in fonts (`PredefinedFonts`).

### Sign icon

The picture of a *single* sign, shown in the palette, the hieroglyphic menus and the sign
information tool. Built by `HieroglyphIconBuilder.createHieroglyphIcon`, which returns a
**vector** icon (`HieroglyphIcon`): the sign is drawn when the icon is painted, so it stays
sharp at any screen scale. Its size and the placement of the sign are computed once
(`SignPictureLayout`), and shared with `buildSignBitmap`, the bitmap version. Not to be
confused with the icons of menus and toolbars, which show *MdC text* (cartouche, shading...):
those come from `MDCIconFactory` and are `ImageIcon`s holding a multi-resolution image.

---

## Rendering

### Device

The output target: screen, PDF (iText), RTF, SVG... described by a
`JSeshTechRenderContext`.

### Layout unit

The unit of `GeometrySpecification`: by default, the height of an A1 sign is **18**
(`standardSignHeight`). Page sizes, margins and `wrapWidth` are in layout units. The
*scale* of the device is a magnifying glass on top: it does not change the design.

### Layout

`Layout`, `LineLayout`, `ColumnLayout`: compute the positions and sizes of the views. They
do **not** create views (that is `ViewBuilder`'s job). Short-lived objects.

### Quadrat scaling

A quadrat which is too large is scaled down (`QuadratLayout`). Two independent options say
when and how (`LayoutOptions`; layout settings `honourmaxquadratwidth` and
`uniformquadratscaling`, document header `JSesh_honourmaxquadratwidth` and
`JSesh_uniformquadratscaling`, per zone `%zone[honourmaxquadratwidth=no,...]`):

- **honour max quadrat width** (`honourMaxQuadratWidthInLines`, on by default): in lines,
  whether the width of a quadrat is limited to `quadratwidth`. Columns always limit it. A
  quadrat with a single line of signs (a "flat" quadrat) and a *wide* quadrat are never
  scaled for their width in lines. The height is always limited in lines (to `quadratheight`).
- **uniform quadrat scaling** (`uniformQuadratScaling`, off by default): *how* a quadrat is
  scaled down when its width is limited. Off: each line of the quadrat (each hbox) is first
  scaled to the maximal width, then the quadrat is scaled to the maximal height if needed, so
  the lines of a quadrat may end with different scales. On: the quadrat is built at its
  natural size, then scaled as a whole with the smallest scale which fits both limits (the
  height limit is ignored in columns). With no width limit, the height limit alone applies,
  and it is always uniform: the option has no effect then.

### Lone sign fitting

In a quadrat, a low broad sign (as `n`, `N35`) alone on its line, at its normal size, is
enlarged to the width of the quadrat (`QuadratLayout.fitLoneSignsToColumnWidth`). It shows
in columns, where a lone `n` fills the column. Not to be confused with the *wide* quadrats
of `%insert` or with `honourMaxQuadratWidthInLines` (which scales quadrats *down*). Option
`LayoutOptions.fitLoneSigns` (layout setting `fitsigns`: document header `JSesh_fitsigns`,
`yes` by default), overridden per zone with `%zone[fitsigns=yes|no]`.

### Render context

Two objects, to be told apart: `JSeshRenderContext` says *what* to draw with (the style,
the shape repository and the pictures of the document, `PictureSource`); `JSeshTechRenderContext` says *where* (the `Graphics2D` font context
and the device scale).

### Sign annotation

Information about a sign written in a vector export, as an attribute of the `<g>` group which
encloses the sign's drawing in SVG: `data-jsesh-code` (canonical Gardiner code),
`data-jsesh-sid` ([sign id](#sign-id-sid)), `data-jsesh-ending`, `data-jsesh-grammar`, and
chosen modifiers (`\det` → `data-jsesh-det`). Zones may be annotated too (`data-jsesh-zone`, their
MdC options): their group contains everything drawn for the zone, and the groups of their signs
are nested in it (`SignAnnotator.annotateZone`, drawn on a context of its own by `ViewDrawer`). Computed by a `jsesh.render.draw.SignAnnotator`
(JSesh's own is `ConfigurableSignAnnotator`, configured by `SvgSignAnnotationOptions`), passed to
the drawer as the rendering hint `SVGGroupHints.KEY_GROUP_ATTRIBUTES` of jvectclipboard; the
other outputs ignore it. Only real signs are annotated (not small texts, red points or philology
marks). Not an XML `id`: the same sign id may appear in two pictures of the same page. JS port:
`sign-annotations.ts`, option `signAnnotations` of `drawSvg`. Format: `svg-export-format.md`.

### Style

`JSeshStyle`: all the parameters of rendering: `geometry` (`GeometrySpecification`, from
line width to page size, including `wrapWidth`), colours, fonts for non-hieroglyphic text,
rendering options. Immutable; changed through a builder (`copy()`).

### Text geometry

`TextGeometry`, `CursorLocator`, `PositionLocator`: map model positions to points of the
drawing (where to paint the caret, which position is under a click), working from the view
tree only, independently of the drawing recursion of `ViewDrawer`.

### View

`MDCView`: the geometric view of a model element (position, size, subviews), built by
`ViewBuilder` and drawn by `ViewDrawer` through an `ElementDrawer`. y axis is oriented
downwards. A view is deliberately *not* intelligent: layout is somewhere else.

---

## Editor and user interface

### Action ID

`ActionsID`: the identifier of every action in the editor's action map. Menus are built
elsewhere (`JSeshMenuBuilder`, in `jseshAppli`).

### Active view

`Application.getActiveView()` (jhdfw): the document window the menu actions act on,
set when a document window gets the focus (`setActiveView`). It is *not* "the window in
front": a palette or a dialog in front leaves it unchanged, and minimising a window sets
it to `null`, which disables every [view action](#enabled-state).

### Command finder

*Edit ▸ Find Command…* (Mod-Shift-K, `jsesh.appli.commands.FindCommandDialog`): a
search field over the items of the window's menu bar, plus a few actions which left the
menus but are still useful alone (the export formats, the sign ids...). It also searches
the [former menu paths](#former-menu-path) and some keywords (`<action id>.keywords`
labels). A shortcut to existing commands, never the only way to reach one.

### Context menu

The menu opened by a right-click (Ctrl-click on a Mac, Shift-F10, the context menu key)
in the editor, whose entries depend on what the commands would act on: a sign, a group,
a zone (`jsesh.appli.documentview.EditorContextMenu`). The editor only knows a
`ContextMenuProvider` (`JMDCEditor#setContextMenuProvider`); without one, as in older
versions, right-click extends the selection. Shift-click always does. Not to be confused
with the *Basic Hieroglyphs* popup or the shading popup opened by `#`.

### Document resources

The data stored in a document besides its text and settings:
[embedded signs](#embedded-sign-text-specific-sign), pictures, sign ids.
Also the name of the window which manages them, *File ▸ Document Resources…*
(`jsesh.appli.dialogs.DocumentResourcesDialog`; see [ui-design.md](ui-design.md)).

### Document settings

The settings of one document, as opposed to the application preferences: lines or
columns, direction, drawing settings (the `JSeshStyle` minus the fonts), page and
margins. Also the dialog *File ▸ Document Settings…*, which edits them, and where the
*model* is set.

### Document, text, and text model

Three levels, see §4 of [programmer_documentation.md](programmer_documentation.md):
`HieroglyphicText` (the text), `MDCDocument` (text plus file metadata), and
`HieroglyphicTextModel` (a live, observable, undoable wrapper used by the editor).

### Template, template header

A *template* is a `.gly` file giving a ready-made layout, from which *File > New from
Template…* creates a new document. They are bundled in the `jsesh-templates` module
(`JSeshTemplateLibrary`). Between the [document header](#document-header) and the content,
a template has a *template header*: lines of text giving its name (first line) and its
description, ended by a line whose text is `END`. The template header is not part of the
new document. Not to be confused with the texts of the text library (`jsesh-texts`), which
are opened to be read.

### Enabled state

A view action (`AbstractViewAction`: Save, Export, Print...) is enabled only if the
application, the [active view](#active-view) and the action itself are enabled. Open,
save, print disable the view or the application while they work, and must enable them
again whatever happens. Changes are logged by `EnabledStateTracer`.

Not to be confused with an **editable** editor (`JMDCEditor#setEditable`): a read-only
editor keeps its actions enabled, but those which modify the text (`EditingAction`)
do nothing. The test is made each time the action runs, so an editor can switch between
both states at any time.

### Former menu path

Where a command was in the menus of JSesh 7, before the reorganisation of 2026
(`jsesh.appli.commands.MenuHistory`, `menuHistory.*` labels). Used by the
[command finder](#command-finder) and by *Help ▸ Where Did My Menu Go?*. Only the former
paths are written down; the current places are read from the menu bar.

### Interface scale

The factor by which the whole Swing interface is enlarged (1.5 for 150 %); one single user
setting, in the "Interface" tab of the preferences (`ApplicationUIPreferences.UI_SCALE`,
0 = automatic). `Main` turns it into FlatLaf's `flatlaf.uiScale` system property *before any
component exists*, so it only takes effect at the next startup. It is *not* the screen's
HiDPI scale (which the system and Java handle on their own), and it does not touch the
fonts of the documents. Code which draws by itself, or sizes things in pixels, multiplies
by it (`UIScale.scale(...)` in `jseshAppli`; `PalettePresenter.setDisplayScale` in the
library, which does not depend on FlatLaf).

### Labels

All user-visible strings live in the `jseshLabels` module, one `labels_xx.properties` per
language. Add text there, not inline.

### Model (document settings)

The document settings given to new documents ("Set as Model" in older versions).
Saved in the preferences. Not to be confused with the document model
(`jsesh.model`), nor with a [template](#template-template-header), which is a whole
document to start from.

### Nominal size

A size given "at 100 %", in pixels, before the [interface scale](#interface-scale) is
applied: the icon height of the preferences, the palette sign height. What is displayed is
nominal size × interface scale. Stored preferences are always nominal.

### Palette sign height

The height of the signs in the hieroglyphic palette's list, a nominal size
(`PalettePresenter.setSignHeight`, 24 to 120, 50 by default). Set with the slider under the
list or Cmd/Ctrl + mouse wheel on it, and stored in the preferences (`paletteSignHeight`)
by the presenter itself, so every application embedding the palette gets it. The
"contains" combo box and the slider's legend have their own fixed (nominal) sizes.

### Workflow

`JMDCEditorWorkflow`: the editing process of a text behind `JMDCEditor`, without Swing. Since
December 2026 it is a facade: text model, caret, listeners, undo. The work is done by objects
obtained from it: `typing()` (see [typing in progress](#typing-in-progress)), and the editing
commands grouped by domain in `jsesh.ui.editor.workflow`: `moves()`, `signs()`, `groups()`,
`insertions()`, `lines()`, `zones()`, `cartouches()`, `pictures()`, `philology()`. They share an
[editing session](#editing-session).

### Editing session

`EditingSession` (`jsesh.ui.editor.workflow`): what the workflow shares with `Typing` and its
domain objects: the model, the caret, the current [scope](#scope-text-scope), and the two
methods for the commands which need something else than the automatic end of the typing
(`commitTyping()`, `keepingSeparator(...)`), plus `followCaret()` after a move. Not a user
session, and nothing to do with the document: one per workflow.

### Typing in progress

The state of the keyboard entry of hieroglyphs in a workflow, not yet in the text: the
*code being typed* (e.g. `A1`, shown in the code field), the *separator* which will
join the next sign to the previous one (`:`, `*`...; a space if none), the *possibilities*
for the sign just entered (space or the popup replaces it), and the *input mode*
(hieroglyphs, latin, transliteration...). It works much like an input method for Chinese
or Japanese. Held by `jsesh.ui.editor.Typing` (`workflow.typing()`). Changes are reported to a
`TypingListener` (`typing().addTypingListener()`), not to the `MDCModelEditionListener`, which
only reports changes of the text and the caret. `getCurrentCode()` returns a copy.

**End of the typing.** The commands don't end the typing themselves. Any change of the text
or of the caret which `Typing` didn't make (a command, an undo, a click, a sign from the
palette) *ends the typing in progress*: the possibilities are forgotten and the separator
becomes a space; the code being typed is kept. A command which needs a different
behaviour asks for it through the [editing session](#editing-session): `commitTyping()` (the
code becomes a sign first, before a line break or a tab) and `keepingSeparator(...)` (a change
of the last sign keeps the grouping: `A1:`, *reverse*, `B1` gives `A1:B1`).

---

## Project and build

### Fixtures (JS export)

Test data exported by the `jseshJsExport` module (`./gradlew :jseshJsExport:exportAll`):
ASTs, written MdC, and view trees. The tests of `jsesh-js` compare the port with them.
Re-export after any change of layout or drawing.

### Genuine singletons

`MdcUnicodeTable`, `ManuelDeCodage` and `GnutraceHieroglyphShapeRepository` are singletons
on purpose: each wraps one immutable global piece of data. Do not turn them into
instance-per-caller objects.

### JS port

`jsesh-js/`: a TypeScript port (core, glyphs, elements) which mirrors the Java parser,
model, writer, layout and drawing (to SVG), with the Java names. See `jsesh-js/README.md`
and `jsesh-js/documentation/`.

### Arrow key policy

How an editor interprets the arrow keys (`jsesh.ui.editor.arrows.ArrowKeyPolicy`, one per editor, chosen in the preferences among `ArrowKeyPolicies`). The choice between policies is still open; all their code lives in `jsesh.ui.editor.arrows` (and `ArrowKeyControls` for the toolbar, `jsesh-js/packages/editor/src/arrows.ts` for the JS port), so one can be dropped without touching the rest of the editor.

- **Visual arrows** (`VisualArrowKeyPolicy`): the arrows follow the screen. Right moves to the right: forward in left-to-right text, backward in right-to-left text, to the next column on the right in columns. At the boundary of a zone with another direction, the move follows what is seen on screen. Behaviour of JSesh up to 9.0.
- **Logical arrows** (`LogicalArrowKeyPolicy`): the arrows never depend on the text under the cursor. They follow an **arrow key mode** (`ArrowKeyMode`: a *direction*, LTR or RTL, and an *orientation*, lines or columns). LTR + lines (the default): Right = forward, Left = backward, Down/Up = next/previous line. RTL swaps Left and Right. In columns mode, Down/Up move forward/backward in the column and Right/Left change column (side given by the direction). Word moves (Ctrl/Alt + Left/Right) follow the direction only. The mode is either *fixed* (from the preferences) or *switchable* (selector in the document toolbar). A switchable mode defaults to the document's direction and orientation: it is reset when these change, and the user's choice is kept otherwise. Home and End are logical too (start and end of the line).

### Modules

`jsesh` (the library), `jseshAppli` (the application, entry point `jsesh.appli.Main`),
`jseshLabels`, `mdwlexer` (generic scanner framework), `jseshJsExport`, `jseshSearch`,
`jseshTests` (demo programs, *not* unit tests); the full list is in `settings.gradle.kts`.

### Underline for red

Document option `PaintingSpecifications.underlineRed` (`DocumentPreferences.useUnderlineForRed`,
header `JSesh_redsigns` = `underline`/`colour`, set next to the shading style): the monochrome
typographic convention. A top-level quadrat in a red part (`$r`...`$b`) is drawn in black and
underlined (`DefaultElementDrawer.visitCadrat`); a red sign inside a quadrat (`\red`) is simply
drawn in black. Other red items (cartouches...) are drawn in black without underline.
The line lies `underlinegap` below the quadrat (layout setting, `GeometrySpecification.underlineGap`, independent of `quadratgap`/`smallSkip`). A run of red quadrats on a line is underlined
without break: `ViewDrawer.prepareUnderline` (and `underlineFor` in the JS port) extends the
line over the gap to the next red quadrat, and the element drawer draws it
(`ElementDrawer.setUnderline`). Only horizontal lines are handled (not yet columns).

### Free move mode and free zones toolbar

*Free move mode* (`JMDCEditor.isFreeMoveMode`, property `FREE_MOVE_MODE_PROPERTY`; not saved): dragging a
zone or a picture of a [free zone](#free-zone) moves it with the mouse, without Alt (which still works
everywhere); dragging elsewhere doesn't select text, a simple click still places the cursor. The
*free zones toolbar* is the third part of the document toolbar (`DocumentToolBar.installFreeZoneTools`,
hidden by default, *View ▸ Free Zones Toolbar*): the mode toggle, the rotation of the current zone by
15° steps (`RotateZoneAction`), and the creation of a free zone or a picture.
