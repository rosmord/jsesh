# JSesh user interface: a revised design

*Status: proposal (2026-11-29). Phases 1 (menu reorganisation), 2 (merged dialogs) 3 (Find Command), 4 (context menu) and 6 (toolbar) are implemented; the inspector (phase 5) and the docked palette have been tried and removed (2026-11-30); see §4 and §10. The entries of `svg-include` (pictures, free zones) are in (2026-11-30), see the end of §10.*

## 1. Why

JSesh's interface has grown one feature at a time. Today, the document window has
about 98 top-level menu entries, about 260 commands once the submenus are opened, and
up to three levels of submenus (*Text ▸ Cartouches ▸ Hwt variants ▸ …*, *Text ▸
Philological Markup ▸ Dubious ▸ Start*). File has 22 entries, Edit 19. On a 768 px
laptop screen, with a large interface size, these menus don't fit.

The `svg-include` branch would add five more entries: *Text ▸ Picture ▸* (Insert
Picture from SVG, Edit Picture, Pictures of the Document), *Text ▸ Zone ▸ Insert Free
Zone*, and *File ▸ Export ▸ Export Pictures as SVG*.

We want:

- the same capabilities;
- smaller and shallower menus;
- an interface which long-time users (Egyptologists, not all computer-savvy) still
  recognise;
- something efficient, and if possible a bit more modern.

The decisions already taken are:

- right-click opens a **context menu**, and Shift-click extends the selection (today,
  right-click extends it);
- ~~a hideable **inspector** panel takes the variants~~ (dropped, see §4); the menus
  keep the common cases, at depth 2 at most.

The web editor (`jsesh-js`) is not concerned by this document.

## 2. Principles

1. **The menu bar stays the complete reference.** Every command is in a menu, or in a
   dialog opened from a menu. The toolbar, the context menu and the
   command finder are shortcuts to the same actions. No command lives *only* there:
   someone who only knows the menus loses nothing.
2. **Two levels at most** (menu ▸ submenu ▸ command), **about 15 entries per menu at
   most**. Long series of variants (16 rotations, 16 shadings, 12 hwt variants) go in
   visual grids, in a popup opened by one menu entry.
3. **Commands are sorted by what the user wants to do.** One *inserts* something new
   (Insert), *formats* what is selected (Format), *structures* quadrats and zones
   (Group), *sets up* the document (File ▸ Document Settings). Today's "Text" menu
   (whose real title is "Group Manipulation") mixes all of this.
4. **One entry point per family**: one Export dialog, one Document Settings dialog, one
   Document Resources window (text-specific signs and pictures).
5. **Old habits still work.** No keyboard shortcut changes. The command finder knows the
   old menu paths as synonyms. A help page, *Where did my menu go?*, gives the
   old → new table (§9).
6. **Everything can be hidden**: toolbar, palette. On a small screen,
   one keeps the text view and the MdC line.

## 3. The new menu bar

Order: File · Edit · View · Insert · Format · Group · Window · Help.

"Text" (Group Manipulation) is split between Insert, Format and Group. "Sign" is
absorbed by Format.

In the lists, `─` is a separator and `▸` a submenu. *Mod* is Cmd on macOS and Ctrl
elsewhere.

### File (14 entries)

- New (Mod-N), New from Template…, Open… (Mod-O), Open Recent ▸
- ─ Close, Save (Mod-S), Save As…
- ─ Import ▸ (from pasted PDF, from pasted RTF)
- Export… (Mod-Shift-B moves here, see §6)
- Export Again (Mod-Shift-F1): redoes the last export, with its settings. Replaces
  Quick PDF Export.
- ─ Document Settings… (§6)
- Document Resources… (§6)
- ─ Text Library ▸ (Browse…, Export…)
- Exit (Windows/Linux)

### Edit (14 entries)

- Undo (Mod-Z), Redo
- ─ Cut, Copy, Copy as ▸, Paste, Delete
  - *Copy as ▸*: PDF, RTF, JPEG or PNG, MdC, plain Unicode, Unicode V17 ─ (o) Small
    size, (o) Large size, (o) WYSIWYG. The copy-size radios come from the middle of
    today's Edit menu.
- ─ Select All (Mod-A), Deselect All
- ─ Find… (Mod-F), Find Next (Mod-Shift-F), Find in Folder…, Replace Sign…
- ─ Find Command… (new, §5)
- Preferences… (Windows/Linux)

### View (12 entries)

- Zoom In, Zoom Out, Actual Size (today, zoom is only in the status bar combo box)
- ─ [x] Toolbar, [x] Hieroglyphic Palette
- ─ Show Marks ▸ (Kerning, Line Breaks, Zone Limits, Tabs, Page Limits)
- [x] Wrap Lines
- ─ [x] Move Cursor Inside Quadrats (Mod-Shift-A)
- ─ Keyboard Arrows ▸ (the four directions of `ArrowKeyControls`; only with the
  "switchable" arrow policy)

### Insert (15 entries)

- Input Mode ▸: Hieroglyphs (Mod-E), Latin (Mod-D), Italic (Mod-I), Bold (Mod-B),
  Transliteration (Mod-T), Uppercase Transliteration (Mod-Shift-T), Line Numbers. These
  are typing modes, so they go with insertion. They are also in the toolbar.
  In transliteration, Shift and Caps-Lock are separate, as in the JSesh transliteration
  keyboards: Shift chooses the letter (`x` ḫ, `X` ẖ), Caps-Lock makes a capital (Ḫ, H̱).
  `^` has no effect; Uppercase Transliteration gives one capital, from the menu.
- Choose Sign from List… (Mod-U)
- ─ Space (Mod-P), Half Space (Mod-Shift-P), New Page (Shift-Enter)
- Points ▸ (Red Point, Black Point)
- Shading Mark ▸ (Full, Horizontal, Vertical, Quarter)
- Kerning ▸ (Horizontal, Vertical)
- Tab ▸: Tab (Mod-Alt-T), Move to Next Stop, Move to Previous Stop ─ the four cell
  alignments
- ─ Cartouche ▸: Cartouche (Mod-Shift-C), Serekh, Hwt, Enclosure, Circular Enclosure.
  Each type comes with its default shape; the variants are in submenus.
- Zone…: the dialog already has a "Free placement" check box, so *Insert Free Zone*
  doesn't need its own entry.
- Picture… (from `svg-include`)
- ─ Haplography…, Lacuna…
- Next Line Number (Mod-Shift-L), Short Text…

### Format (14 entries): acts on the selection

- Reverse Sign
- Size ▸ (the 10 sizes, 240 % to 1 %)
- Rotation…: a popup grid of the 16 angles, built like the shading popup opened by `#`.
- ─ Paint in Red (Mod-R), Paint in Black (Mod-Shift-R)
- Shade, Unshade, Shading…: the existing 4×4 popup (`editor.popups().showShading()`).
- ─ Philology ▸: the seven kinds, "around the selection" ─ Start/End Marker…, which
  opens a 7×2 grid of lone markers, plus the five arrows.
- ─ Sign Flags ▸ (Red, Wide, Ignored)
- Word and Grammar ▸ (Inside Word, Word End, Sentence End, Toggle Grammar)
- ─ [x] Fill the Tab Cell (the cartouche option; enabled only when it applies)

### Group (13 entries): structure of quadrats and zones

- Group Horizontally (Cmd-J / Ctrl-H), Group Vertically (Mod-G), Ligature (Mod-L),
  Stack, Explode (Mod-Shift-E), Center Vertically. Group Horizontally / Vertically,
  Ligature and Stack work on the selection, or, without a selection, on the two
  items before the cursor.
- Legacy Ligatures ▸ (the three entries, shortcuts unchanged)
- ─ Edit Group… (Mod-Shift-G)
- ─ Edit Zone Settings…, Unwrap Zone, Select Zone, Move to Parent Zone
- Edit Picture… (from `svg-include`; double-clicking a picture does the same)
- ─ Add Selection to Glossary

### Window

Unchanged: Minimize, Zoom/Maximize ─ the documents ─ [x] Glossary, [x] Palette (formerly
*Hieroglyphs*).
The palette and the glossary are separate windows, so they stay here (View ▸
Hieroglyphic Palette is the same action).

### Help

Documentation, Tutorials, *Where did my menu go?*, About (Windows/Linux).

### Result

| | Today | Proposed |
|---|---|---|
| Largest menu | 22 (File) | 15 (Insert) |
| Depth | 3 levels of submenus | 1 level of submenus |
| Largest submenu | Philological Markup, 26 leaves | Philology, 9 |
| Cost of `svg-include` | 5 entries | 2 entries |

The number of top-level entries hardly changes (about 95), but they are spread over
eight balanced menus, and the huge submenus disappear: Cartouches (21 leaves),
Philological Markup (26), Rotation (16), the two Shading grids.

## 4. The inspector (removed)

A panel on the right of the text view, whose content followed the selection, with the
hieroglyphic palette as an optional tab. A first version was written (2026-11-29) and
removed the next day: it didn't bring much, it was rather clumsy, and it looked
needlessly intimidating. Its commands are all in the menus.

## 5. Quick access

### Find Command…

A text field and a filtered list of all the actions of the view's `ActionMap`. Each row
shows the label, the shortcut, and the menu path. The search also looks at:

- the old menu paths (from the table in §9), so "Text Cartouches Hwt" finds the hwt
  variants;
- keywords, in `jseshLabels` under `*.keywords` keys ("rotate", "serekh", "lacuna"...).

On macOS, Help already has a native menu search, but it knows neither synonyms nor old
paths.

### Context menu

Right-click (Ctrl-click on a Mac) opens a menu of at most about ten entries, depending
on what is under the mouse:

- on a sign: Size ▸, Rotation…, Reverse, Paint in Red, Choose Sign from List…, Group
  Horizontally / Vertically, Explode;
- in a zone: Edit Zone Settings…, Select Zone, Unwrap Zone;
- on a picture: Edit Picture…, Replace SVG…;
- always: Cut, Copy, Copy as ▸, Paste.

Shift-click extends the selection (it replaces today's right-click, see
`MDCEditorMouseAndFocusController`, line 102).

### Toolbar

One compact toolbar per document, icons with tooltips, hidden with View ▸ Toolbar:

- input mode, as segmented buttons (Hieroglyphs, Latin, Italic, Bold, Transliteration,
  Line Numbers); a second click on Line Numbers, once selected, inserts the next line
  number;
- Group H, Group V, Ligature, Explode;
- line alignment (the existing combo box) and the behaviour of the arrow keys;
- zoom;
- the palette.

Red, Shade, Cartouche, Zone and the direction and orientation of the document were in a
first version; they were removed (2026-11-30) to keep the toolbar simple.

The toolbar has two parts: input mode and grouping, then everything from the line
alignment on. When the window is too narrow for one row, the second part goes under the
first (`FoldingToolBarLayout`, 2026-11-30).

## 6. Merged dialogs

- **Export…**: choose a format in a list (PDF, RTF, HTML, PNG/JPEG, SVG, EPS, EMF, WMF,
  PICT), then its options (the existing option dialogs become panels), then the file.
  The dialog remembers the last format, and Export Again uses it. Quick PDF Export
  becomes Export Again with a fixed folder; *Select Quick PDF Export Folder* becomes a
  PDF option.
- **Document Settings…**, with tabs:
  - *Layout*: `JDrawingSpecificationEditor`, plus orientation and direction (from
    today's File ▸ Format ▸) and Center small signs;
  - *Pages*: `JPageSpecificationEditor`;
  - *Defaults*: "Use as default for new documents" (today's Set as Model) and "Reset to
    defaults" (Use Model preferences).
- **Document Resources…**, with tabs:
  - *Signs*: `EmbeddedSignsDialog`, plus Import new Sign;
  - *Pictures*: `PicturesDialog` from `svg-include`;
  - *Sign Ids*: Number Signs, Remove Sign Ids.

  The two dialogs already have the same shape (Add, Insert, Replace/Edit, Remove,
  Export). The window stays modal, for the reason given in the developer journal (a
  floating window could keep showing a document the view no longer displays).

## 7. Transition for current users

- No keyboard shortcut changes. For long-time users, this is the main safety net.
- *Where did my menu go?*: a help page generated from the table of §9. The command
  finder uses the same table for its synonyms.
- At the first start after the update, a non-blocking banner: "Menus have been
  reorganised — Help ▸ Where did my menu go?". It can be closed, and doesn't come
  back.
- Labels in English and French, like the rest; other languages fall back to English.

## 8. New shortcuts (candidates)

Already used in JSesh (from the menus and the editor's key manager, Shift and Alt
variants included): N, O, W, S, Shift-S, Shift-B, Shift-F1, Z, Shift-Z, Y, X, C, V, A,
Shift-A, F, Shift-F, E, Shift-E, D, I, B, T, Shift-T, Alt-T, U, P, Shift-P, L, Shift-L,
Alt-L, J (Mac) / H (others), G, Shift-G, K, M, R, Shift-R, Shift-C, Shift-H (declared
on the Basic Hieroglyphs button, probably not bound). macOS system shortcuts checked:
Cmd-Shift-Space (input source), Cmd-M (minimize), Cmd-H (hide), Cmd-Q, Cmd-W.

| Command | Candidate | Remark |
|---|---|---|
| Find Command… | Mod-Shift-K | free in JSesh, no known macOS system use |
| Zoom In / Out / Actual Size | Mod-= / Mod-- / Mod-0 | free; the usual macOS convention |

To be checked again with a full grep of the action definitions at implementation time.

## 9. Old → new table

Commands not listed keep their place (Undo, Redo, Cut, Copy, Paste, Delete, Select
All, Deselect All, Find, Find Next, Find in Folder, New, New from Template, Open, Open
Recent, Close, Save, Save As, Exit, Import ▸, the Window and Help items, the Text
Library items moving into a *Text Library ▸* submenu).

| Today | Proposed |
|---|---|
| File ▸ Export ▸ Export as JPEG or PNG… | File ▸ Export… (JPEG/PNG) |
| File ▸ Export ▸ Export as WMF / EMF / MacPict / EPS / SVG / PDF / RTF / HTML | File ▸ Export… (format list) |
| File ▸ Export ▸ Export Text-Specific Signs as SVG… | File ▸ Document Resources… ▸ Signs ▸ Export |
| File ▸ Export ▸ Quick PDF Export | File ▸ Export Again |
| File ▸ Export ▸ Select Quick PDF Export Folder | File ▸ Export… ▸ PDF options |
| *(svg-include)* File ▸ Export ▸ Export Pictures as SVG… | File ▸ Document Resources… ▸ Pictures ▸ Export |
| File ▸ Set as Model | File ▸ Document Settings… ▸ Defaults |
| File ▸ Use Model preferences | File ▸ Document Settings… ▸ Defaults |
| File ▸ Document Properties | File ▸ Document Settings… ▸ Layout |
| File ▸ Pagination | File ▸ Document Settings… ▸ Pages |
| File ▸ Format ▸ Text in Lines / Columns | File ▸ Document Settings… ▸ Layout |
| File ▸ Format ▸ Left-to-Right / Right-to-Left | File ▸ Document Settings… ▸ Layout |
| File ▸ Format ▸ Center small signs | File ▸ Document Settings… ▸ Layout |
| File ▸ Number Signs / Remove Sign Ids | File ▸ Document Resources… ▸ Sign Ids |
| File ▸ Import new Sign | File ▸ Document Resources… ▸ Signs ▸ Import sign… |
| File ▸ Add Text-Specific Sign from SVG… | File ▸ Document Resources… ▸ Signs ▸ Add from SVG… |
| File ▸ Text-Specific Signs… | File ▸ Document Resources… ▸ Signs |
| Edit ▸ Edit Mode ▸ (7 modes) | Insert ▸ Input Mode ▸; toolbar |
| Edit ▸ Choose Sign from List… | Insert ▸ Choose Sign from List…; context menu |
| Edit ▸ Move Cursor Inside Quadrats | View ▸ Move Cursor Inside Quadrats |
| Edit ▸ Copy small / large / wysiwyg size | Edit ▸ Copy as ▸ (radios at the bottom) |
| View ▸ Show Kerning Marks / Line Breaks / Zone Limits / Tabs / Page Limits | View ▸ Show Marks ▸ |
| *(status bar)* Zoom combo box | View ▸ Zoom In / Out / Actual Size; status bar |
| *(toolbar)* Keyboard Arrows combo box | View ▸ Keyboard Arrows ▸; toolbar |
| Insert ▸ Red Point / Black Point | Insert ▸ Points ▸ |
| Insert ▸ Full / Horizontal / Vertical / Quarter Shading | Insert ▸ Shading Mark ▸ |
| Insert ▸ Horizontal / Vertical Kerning | Insert ▸ Kerning ▸ |
| Insert ▸ Tabs ▸ (7) | Insert ▸ Tab ▸ (unchanged content) |
| Text ▸ Group Horizontally / Vertically, Ligature, Stack groups, Explode, Center Vertically | Group ▸ (same names) |
| Text ▸ Legacy Ligatures ▸ | Group ▸ Legacy Ligatures ▸ |
| Text ▸ Edit Group | Group ▸ Edit Group… |
| Text ▸ Zone ▸ Insert Zone… | Insert ▸ Zone… |
| *(svg-include)* Text ▸ Zone ▸ Insert Free Zone | Insert ▸ Zone… ("Free placement" box) |
| Text ▸ Zone ▸ Unwrap / Edit Settings / Select / Move to Parent | Group ▸ (same names); context menu |
| *(svg-include)* Text ▸ Picture ▸ Insert Picture from SVG… | Insert ▸ Picture… |
| *(svg-include)* Text ▸ Picture ▸ Edit Picture… | Group ▸ Edit Picture…; double-click; context menu |
| *(svg-include)* Text ▸ Picture ▸ Pictures of the Document… | File ▸ Document Resources… ▸ Pictures |
| Text ▸ Shade / Unshade Selection | Format ▸ Shade / Unshade |
| Text ▸ Paint Selection in Red / Black | Format ▸ Paint in Red / Black |
| Text ▸ Shading ▸ (16) | Format ▸ Shading… (4×4 popup) |
| Text ▸ Cartouches ▸ Cartouche / Serekh / Hwt / Enclosure / Circular enclosure | Insert ▸ Cartouche ▸ |
| Text ▸ Cartouches ▸ Cartouche / Serekh / Hwt variants ▸ | Insert ▸ Cartouche ▸ *variants* ▸ |
| Text ▸ Cartouches ▸ Fill the tab cell | Format ▸ Fill the Tab Cell |
| Text ▸ Philological Markup ▸ *kind* ▸ Around the selection | Format ▸ Philology ▸ *kind* |
| Text ▸ Philological Markup ▸ *kind* ▸ Start / End | Format ▸ Philology ▸ Start/End Marker… |
| Text ▸ Philological Markup ▸ Arrows ▸ (5) | Format ▸ Philology ▸ Start/End Marker… |
| Text ▸ Add Selection to Glossary | Group ▸ Add Selection to Glossary |
| Sign ▸ Reverse Sign | Format ▸ Reverse Sign; context menu |
| Sign ▸ Size ▸ (10) | Format ▸ Size ▸; context menu |
| Sign ▸ Rotation ▸ (16) | Format ▸ Rotation… (popup grid); context menu |
| Sign ▸ Shading ▸ (16) | Format ▸ Shading… (same popup as for groups) |
| Sign ▸ Toggle Sign is Red / Wide / Ignored | Format ▸ Sign Flags ▸ |
| Sign ▸ Inside Word / End of Word / End of Sentence / Toggle Grammar | Format ▸ Word and Grammar ▸ |

Before implementation, this table must be checked against the actual action maps
(`JSeshApplicationModel.createActionMap`, `MDCEditorKeyManager`), so that no command is
forgotten.

## 10. Implementation phases

Each phase can be delivered on its own, and gets its entry in the developer journal.

1. **Menu reorganisation**, in `JSeshMenuBuilder` and the labels. No new action, no new
   component: the quickest and least risky gain. Fix on the way the double separator in
   Edit, the leading separator in Insert, and the trailing one in File on macOS.
   *Done (2026-11-29).* Since phase 1 only moves existing actions, the menus are
   an intermediate state, until the later phases:
   - File keeps Export ▸, Document Properties and Pagination, until the merged
     dialogs of phase 2.
     - *Document Format ▸* now also holds Set as Model and Use Model preferences.
     - *Document Resources ▸* is a submenu, not yet a window. It holds the
       text-specific signs, Import new Sign and the sign ids.
   - View has no Zoom, Toolbar or Inspector entries yet.
   - Rotation and the two shadings (sign and quadrat) are still submenus in Format.
   - Insert keeps the cartouche variants as submenus, until the inspector.
   - Insert is a bit longer than planned (17 entries). The lone philological
     markers are in *Insert ▸ Philological Markers ▸*. Format ▸ Philological Markup
     holds the 7 "around the selection" entries.
     - *Later (2026-11-29):* the flat list of the markers (7 starts, 7 ends, 5
       arrows, 19 entries) was too long. It is now one submenu per kind (Start,
       End), then *Arrows ▸*: 8 entries, the organisation of JSesh 7. With the
       cartouche variants, it is the only second level of submenus left, until
       the inspector.
   - The red and black points stay as two entries, because they are frequently
     used.
   - The view marks stay flat in View: a *Show Marks ▸* submenu is only worth it
     once Zoom and the panel toggles are there.
2. **Merged dialogs**: Export…, Export Again, Document Settings…, Document Resources…,
   built from the existing panels. `svg-include` plugs its pictures into Document
   Resources.
   *Done (2026-11-29).* File now reads: Import ▸, Export…, Export Again, Quick PDF
   Export, ─, Document Settings…, Document Resources…, ─, Text Library ▸. Differences
   with §6:
   - **Export…** is a first step only: the choice of the format, each with a line on
     what it's good for. The options and the file are then asked by the format's own
     dialog, as before. Turning each option dialog into a panel of one dialog means
     reworking the five exporter APIs of `jsesh.ui.export`; it's left for later.
   - **Export Again** reuses the last format chosen in Export… (remembered in the
     preferences), and its name says which ("Export Again as PDF"). It skips the
     choice of the format, but not the format's dialog, which opens filled with the
     previous values. A real "no question" re-export needs the same exporter work.
   - So **Quick PDF Export** stays, with Mod-Shift-F1: it's the only export with no
     dialog at all. Its folder is shown and changed in the Export dialog; *Select
     Quick PDF Export Folder* is no longer in the menus.
   - **Export as JPEG or PNG** keeps Mod-Shift-B. Since it's no longer a menu item,
     the shortcut is bound on the window (`JSeshApplicationModel#initView`).
   - **Document Settings…** has three tabs: *Layout* (lines or columns, direction,
     centring of small signs, then the drawing settings), *Pages*, *Model* ("Use
     These Settings for New Documents", "Reset to the Model"). Nothing changes in the
     document before Ok or Apply; "Reset to the Model" only fills the dialog.
     Switching between lines and columns, or the direction, now takes a dialog: the
     toolbar of phase 6 is meant to give them back as one click.
   - **Document Resources…** has two tabs: *Text-Specific Signs* (the old dialog,
     now `EmbeddedSignsPanel`, plus Import new Sign below a separator, since it
     adds the sign to the user's folder, not to the document) and *Sign Ids*.
     `DocumentResourcesDialog#addTab` is where `svg-include` adds its *Pictures* tab.
   - The old actions (Document Properties, Pagination, Set as Model, Use Model
     preferences, Text-Specific Signs, Add from SVG, Export as SVG, Number Signs,
     Remove Sign Ids, the export formats) are still in the action maps, out of the
     menus. Phase 3 (Find Command) lists some of them (see below); the others can
     then be removed.
3. **Find Command**, with synonyms, and the *Where did my menu go?* help page.
   *Done (2026-11-29).* Code in `jsesh.appli.commands`. Differences with §5 and §7:
   - Find Command lists the **items of the window's menu bar**, rather than the action
     map: the paths shown are then those the user sees, with the labels of the menus
     (some items have their own text, like the cartouche types), and a check box or
     radio item is run by a click on it. A few actions which left the menus are added,
     under the entry which now gives access to them: the export formats one by one,
     Select Quick PDF Export Folder, Add from SVG, Export Text-Specific Signs, Import
     new Sign, Number Signs, Remove Sign Ids.
   - The other actions which left the menus (Document Properties, Pagination, Set as
     Model, Use Model preferences, Text-Specific Signs…) are not listed: their former
     paths lead to the tab of Document Settings or Document Resources which replaces
     them. They have been removed, with their classes (`EditDocumentPreferencesAction`,
     `EditPaginationAction`, `UpdateNewDocumentStyleAction`, `ApplySavedStyleAction`,
     `EmbeddedSignsAction`).
   - The words typed can be in any order; case and accents are ignored. Label matches
     come first, then label + menu path, then former paths and keywords; a result found
     by its former path says so ("formerly: Sign ▸ Rotation").
   - The table of §9 is `MenuHistory`. Only the former paths are written (labels
     `menuHistory.*`, English and French); the current place is read from the menu
     bar, so the table can't get out of date. *Help ▸ Where Did My Menu Go?* shows it
     in a non-modal window. Without a document window (macOS), it asks to open one.
   - Keywords: a few `<action id>.keywords` labels (Export…, Document Settings…,
     Document Resources…, Choose Sign from List, Edit Group…, Insert Zone…).
   - Mod-Shift-K, as planned (§8). Checked again: no other Mod-Shift-K in the labels,
     the actions or the editor's key manager, and no macOS system use.
   - Not done: the banner at the first start (§7).
4. **Context menu**, with the right-click / Shift-click change in
   `MDCEditorMouseAndFocusController`.
   *Done (2026-11-29).* Differences with §5:
   - The entries depend on what the commands would act on (the selection, or the item
     before the cursor), not on what is under the mouse: a right-click outside the
     selection first moves the cursor there, a right-click inside keeps the selection.
   - On a sign: Size ▸, Rotation ▸ (a submenu, until the rotation grid), Reverse Sign,
     Choose Sign from List… (without a selection). On a group: Paint in Red, Group
     Horizontally / Vertically (with a selection), Explode, Edit Group…. In a zone:
     Edit Zone Settings…, Select Zone, Unwrap Zone. Always: Cut, Copy, Copy as ▸,
     Paste. At most 15 entries, usually fewer.
   - Also from the keyboard: Shift-F10 and the context menu key (checked: no other
     binding).
   - The editor (`jsesh`) only has a hook, `ContextMenuProvider`; the menu itself is
     in `jseshAppli` (`EditorContextMenu`), and uses the actions of the menu bar.
     Without a provider (embedders), the right-click still extends the selection.
   - With a provider, only the left button selects by dragging.
   - Pictures (`svg-include`): to add to `EditorContextMenu` when the branch is merged.
*Phase 5, and the docked palette of phase 6, were removed on 2026-11-30 (§4), as well
as some toolbar buttons (§5). The notes below are kept as history.*

5. **Inspector**, which means making the zone, picture, shading, rotation and cartouche
   panels reusable.
   *First version done (2026-11-29).* `InspectorPanel`, in a `JSplitPane` of
   `JSeshViewComponent`, toggled by *View ▸ Inspector* (Mod-Alt-I). Hidden at first;
   the last choice is kept in the preferences (`inspectorVisible`) for new windows.
   - Sections, shown only when they apply (the same test as the context menu):
     - *Sign*: the 10 sizes, a 4×4 rotation grid, the sign shading grid, Reverse /
       Red / Wide / Ignored, word end and grammar;
     - *Group*: red, black, shade, unshade, the 4×4 quadrat shading grid, Explode,
       Center Vertically, Edit Group…;
     - *Zone*: `ZoneParametersPanel` (new `stacked` option, for a narrow column), with
       Revert and Apply, then Select Zone, Unwrap Zone, Move to Parent Zone. The
       settings are reloaded when the cursor goes to another zone, or when the zone
       changes and the panel hasn't been edited;
     - *Cartouches*: a grid of all the cartouche icons (types and variants), and
       Fill the Tab Cell;
     - *Philological markup*: 7 lines (around / start / end) and the arrows.
   - A click on the title of a section folds it.
   - The buttons are the actions of the view's action map, and don't take the focus.
   - Differences with §4, left for later:
     - the buttons don't show the current state (size, rotation, flags of the sign):
       that's todo 00157's model, to do for each widget;
     - the cartouche section is an insertion grid, it doesn't show or change the type
       of an existing cartouche;
     - no *Line* section (the alignment is in the toolbar), no *Picture* section (to
       add with `svg-include`), no palette or glossary tabs (phase 6);
     - the cartouche variants and the lone philological markers are still in the
       menus too: they can leave them once the inspector has been tried.
6. **Compact toolbar** and **dockable palette**.
   *Done (2026-11-29).*
   - **Toolbar** (`DocumentToolBar`), around the line alignment and arrow key controls
     already there: the input modes (toggle buttons which follow the editor),
     Group H / V, Ligature, Explode, Red, Shade, Cartouche, Zone, then the layout of the
     whole document (Right to Left, In Columns: the one-click access lost in phase 2),
     zoom − / +, Inspector, Hieroglyphs. MdC icons where they are clear, short texts
     elsewhere, the full name and the shortcut in the tooltips; no button takes the
     focus. *View ▸ Toolbar* hides it; the choice is kept (`toolBarVisible`).
   - **View** now reads: Zoom In (Mod-=), Zoom Out (Mod--), Actual Size (Mod-0, 100 %),
     ─, Toolbar, Inspector, ─, *Show Marks ▸* (the five marks), Wrap Lines, ─, Move
     Cursor Inside Quadrats. Checked: no other binding of Mod-=, Mod-- or Mod-0 (the
     `VK_0` of the shading actions are mnemonics, without modifier).
   - **Docked palette** (`PaletteDock`, `InspectorContainer`): *Window ▸ Dock the
     Palette in the Inspector* puts the palette in a *Signs* tab of the inspector, next
     to *Properties*. There is still one palette for the application: it moves to the
     inspector of the active window. *Window ▸ Hieroglyphs* then shows that tab. The
     choice is kept (`paletteDocked`); the floating window stays the default.
   - Not done: the overflow "»" button for narrow windows (the toolbar is cut off on
     the right), the glossary as a tab, and the toolbar buttons for Picture
     (`svg-include`).

### The `svg-include` merge

*Done (2026-11-30).* As in §3: *Insert ▸ Insert Picture…*, *Group ▸ Edit Picture…* (also
by double-click), a *Pictures* tab in Document Resources (`PicturesPanel`), and on a
picture *Edit Picture…* and *Replace SVG…* in the context menu. Free zones are made by
the *Free placement* box of the zone dialog, which also asks for `x` and `y` when the
new zone goes into a free zone. Details:

- *Insert Free Zone* and *Pictures of the Document* are removed, with their classes
  (`InsertFreeZoneAction`, `PicturesAction`).
- Find Command lists *Export Pictures as SVG* under Document Resources, and has keywords
  for the picture commands. `MenuHistory` is unchanged: pictures weren't in the menus of
  JSesh 7.
- *Replace SVG* is not in the menu bar: there, it is a button of the *Pictures* tab.
- A right-click or a double-click on a picture selects it first, since the cursor alone
  doesn't tell which picture is meant.
- No toolbar button, and no new shortcut.

Each UI phase ends with the manual test checklist of `CLAUDE.md`: first window and a
window opened with Cmd-N, left-to-right, right-to-left and vertical texts, an empty
document, the menus of the palette window on macOS, and a 1366×768 screen with a large
interface size.
