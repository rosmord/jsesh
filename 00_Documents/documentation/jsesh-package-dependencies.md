# Package dependencies inside the `jsesh` module

All three diagrams below are generated from the actual `import` statements found
in `jsesh/src/main/java` (2026-12-20). Edge labels = number of import
statements (static imports included, javadoc and fully qualified names not
counted).

- The **first** diagram is the detailed one: `jsesh.ui` is broken down into its
  four sub-packages.
- The **second** is the bird's-eye view: only top-level `jsesh.*` packages,
  with the whole UI collapsed into a single `jsesh.ui` node.
- The **third** is the second one with all transitive edges removed — the
  architecture's skeleton, useful for seeing the layering at a glance rather
  than for looking up who imports what.

Convention: all arrows are dependencies going *downwards* (the intended
direction). An *upward* edge — a lower layer depending on a higher one — would
be drawn as a dotted red arrow; there is none at the moment.

## 1. Detailed view

```mermaid
%%{init: {"flowchart": {"htmlLabels": true}} }%%
flowchart TD
    %% Generated from the import statements, state of 2026-12-20.

    classDef base fill:#EEF6FF,stroke:#666,color:#000;
    classDef core fill:#E9F7E9,stroke:#666,color:#000;
    classDef docLayer fill:#E4F1E4,stroke:#666,color:#000;
    classDef mid fill:#FFF6E0,stroke:#666,color:#000;
    classDef conf fill:#FFF0F8,stroke:#666,color:#000;
    classDef uiStyle fill:#FDECEC,stroke:#666,color:#000;
    classDef ext fill:#F0F0F0,stroke:#666,color:#000,stroke-dasharray: 3 3;

    subgraph Base[base]
        utils[jsesh.utils]
        platform[jsesh.platform]
    end

    subgraph Core[core]
        signcodes[jsesh.signcodes]
        shared[jsesh.sharedvocabulary]
        model[jsesh.model]
        parser[jsesh.parser]
        glyphs[jsesh.glyphs]
    end

    subgraph Reader[reader]
        mdc[jsesh.mdcreader]
    end

    subgraph Document[document]
        doc[jsesh.document]
    end

    subgraph Middle[middle]
        io[jsesh.io]
        render[jsesh.render]
    end

    subgraph Config[config]
        gloss[jsesh.glossary]
        defaults[jsesh.defaults]
    end

    subgraph UILayer[UI]
        widgets[jsesh.ui.widgets]
        clip[jsesh.ui.clipboard]
        export[jsesh.ui.export]
        editor[jsesh.ui.editor]
    end

    res[jsesh.resources]

    utils -->|1| res
    model -->|13| shared
    model -->|4| signcodes
    model -->|2| utils
    parser -->|12| shared
    parser -->|2| signcodes
    glyphs -->|17| signcodes
    glyphs -->|10| utils
    glyphs -->|1| platform
    mdc -->|46| model
    mdc -->|44| parser
    mdc -->|1| shared
    doc -->|58| model
    doc -->|11| glyphs
    doc -->|4| signcodes
    doc -->|3| parser
    doc -->|1| utils
    doc -->|1| shared
    doc -->|1| mdc
    io -->|63| model
    io -->|16| doc
    io -->|6| utils
    io -->|5| shared
    io -->|4| parser
    io -->|2| mdc
    io -->|1| signcodes
    render -->|252| model
    render -->|32| shared
    render -->|14| glyphs
    render -->|6| utils
    render -->|6| doc
    render -->|4| signcodes
    render -->|3| platform
    render -->|2| parser
    render -->|1| mdc
    gloss -->|3| model
    gloss -->|2| utils
    gloss -->|2| glyphs
    gloss -->|1| parser
    gloss -->|1| mdc
    defaults -->|20| glyphs
    defaults -->|5| utils
    defaults -->|3| gloss
    defaults -->|1| signcodes
    widgets -->|16| model
    widgets -->|16| render
    widgets -->|15| glyphs
    widgets -->|14| doc
    widgets -->|10| utils
    widgets -->|6| res
    widgets -->|4| signcodes
    widgets -->|2| platform
    clip -->|10| doc
    clip -->|7| model
    clip -->|7| render
    clip -->|5| export
    clip -->|1| io
    export -->|60| render
    export -->|53| model
    export -->|18| utils
    export -->|8| res
    export -->|5| doc
    export -->|5| io
    export -->|3| widgets
    export -->|2| glyphs
    editor -->|163| model
    editor -->|49| doc
    editor -->|36| render
    editor -->|9| shared
    editor -->|9| glyphs
    editor -->|7| clip
    editor -->|6| utils
    editor -->|4| parser
    editor -->|4| io
    editor -->|4| defaults
    editor -->|1| widgets
    editor -->|1| export
    editor -->|1| res
    res -.- resNote["Lives in the jseshLabels<br/>module, not in jsesh"]

    class utils,platform base;
    class signcodes,shared,model,parser,glyphs core;
    class mdc,doc docLayer;
    class io,render mid;
    class gloss,defaults conf;
    class widgets,clip,export,editor uiStyle;
    class res,resNote ext;
```

**Legend**

| layer | packages |
|---|---|
| base | utils, platform |
| core | signcodes, sharedvocabulary, model, parser, glyphs |
| reader | mdcreader |
| document | document |
| middle | io, render |
| config | glossary, defaults |
| UI | ui.widgets, ui.clipboard, ui.export, ui.editor |

**No** red edge. `model` and `parser` do not depend on each other in either
direction: the parser only builds a literal AST, and `jsesh.mdcreader` is the one
package that turns that AST into the model.
`jsesh.signcodes`, `jsesh.sharedvocabulary` and `jsesh.platform` are all clean:
no outgoing edge. `jsesh.glyphs` is clean too: it only reaches down to
signcodes, utils and platform.
`jsesh.model` does not serialise itself (no `model -> io`) and does not know the
sign database (no `model <-> glyphs`); both go through `jsesh.signcodes`.
The whole UI lives under `jsesh.ui.*`, and nothing below it imports it.

The sign palette and the glossary editor are not part of the `jsesh` module any
more: they have their own Gradle modules, `jseshPalette` and
`jseshGlossaryEditor`, which depend on `jsesh` (never the other way round). The
glossary itself (`jsesh.glossary`) stays in `jsesh`.

## 2. Top-level view

```mermaid
flowchart TD
    %% Same data, but only top-level jsesh.* packages: the four jsesh.ui.*
    %% sub-packages are collapsed into a single jsesh.ui node.

    classDef base fill:#EEF6FF,stroke:#666,color:#000;
    classDef core fill:#E9F7E9,stroke:#666,color:#000;
    classDef docLayer fill:#E4F1E4,stroke:#666,color:#000;
    classDef mid fill:#FFF6E0,stroke:#666,color:#000;
    classDef conf fill:#FFF0F8,stroke:#666,color:#000;
    classDef uiStyle fill:#FDECEC,stroke:#666,color:#000;
    classDef ext fill:#F0F0F0,stroke:#666,color:#000,stroke-dasharray: 3 3;

    subgraph Base[base]
        utils[jsesh.utils]
        platform[jsesh.platform]
    end

    subgraph Core[core]
        signcodes[jsesh.signcodes]
        shared[jsesh.sharedvocabulary]
        model[jsesh.model]
        parser[jsesh.parser]
        glyphs[jsesh.glyphs]
    end

    subgraph Reader[reader]
        mdc[jsesh.mdcreader]
    end

    subgraph Document[document]
        doc[jsesh.document]
    end

    subgraph Middle[middle]
        io[jsesh.io]
        render[jsesh.render]
    end

    subgraph Config[config]
        gloss[jsesh.glossary]
        defaults[jsesh.defaults]
    end

    ui[jsesh.ui]:::uiStyle
    res[jsesh.resources]

    utils -->|1| res
    model -->|13| shared
    model -->|4| signcodes
    model -->|2| utils
    parser -->|12| shared
    parser -->|2| signcodes
    glyphs -->|17| signcodes
    glyphs -->|10| utils
    glyphs -->|1| platform
    mdc -->|46| model
    mdc -->|44| parser
    mdc -->|1| shared
    doc -->|58| model
    doc -->|11| glyphs
    doc -->|4| signcodes
    doc -->|3| parser
    doc -->|1| utils
    doc -->|1| shared
    doc -->|1| mdc
    io -->|63| model
    io -->|16| doc
    io -->|6| utils
    io -->|5| shared
    io -->|4| parser
    io -->|2| mdc
    io -->|1| signcodes
    render -->|252| model
    render -->|32| shared
    render -->|14| glyphs
    render -->|6| utils
    render -->|6| doc
    render -->|4| signcodes
    render -->|3| platform
    render -->|2| parser
    render -->|1| mdc
    gloss -->|3| model
    gloss -->|2| utils
    gloss -->|2| glyphs
    gloss -->|1| parser
    gloss -->|1| mdc
    defaults -->|20| glyphs
    defaults -->|5| utils
    defaults -->|3| gloss
    defaults -->|1| signcodes
    ui -->|239| model
    ui -->|119| render
    ui -->|78| doc
    ui -->|34| utils
    ui -->|26| glyphs
    ui -->|15| res
    ui -->|10| io
    ui -->|9| shared
    ui -->|4| signcodes
    ui -->|4| parser
    ui -->|4| defaults
    ui -->|2| platform
    res -.- resNote["Lives in the jseshLabels<br/>module, not in jsesh"]

    class utils,platform base;
    class signcodes,shared,model,parser,glyphs core;
    class mdc,doc docLayer;
    class io,render mid;
    class gloss,defaults conf;
    class res,resNote ext;
```

**Legend**

At this granularity the graph is a **DAG**.
`jsesh.ui` is a pure consumer: 12 outgoing edges, **zero incoming**. It no longer
imports `jsesh.glossary`.
`jsesh.platform` (3 incoming), `jsesh.signcodes` (8 incoming) and
`jsesh.sharedvocabulary` (6 incoming) are pure leaves.

## 3. Top-level view, transitively reduced

Same data as §2, with every **transitive** edge removed: if `a -> b` and
`b -> c` are present, the shortcut `a -> c` is dropped, since it tells us
nothing the two others didn't already. What is left is the *skeleton* of the
architecture — 21 edges instead of 56.

Two remarks on method:

- `model` and `parser` are independent: neither imports the other. Every
  package that needs both goes through `jsesh.mdcreader`, so `document`,
  `glossary` and the rest reach `model` and `parser` via that single edge.
- Edge labels are still the raw import counts, so a reduced edge carries the
  same number as in §2. Note how *large* some of the dropped shortcuts are:
  `render -> model` is 252 imports and `ui -> model` 239, yet both are
  redundant — `render` and `ui` already reach `model` through `document`.
  Transitivity says nothing about how heavily a package is used, only that a
  path already exists.

```mermaid
flowchart TD
    %% Transitive reduction of the top-level graph (state 2026-12-20).
    %% Dropped because a path already existed:
    %%   ui -> {utils, platform, signcodes, sharedvocabulary, model, parser, glyphs, document, resources}
    %%   defaults -> {utils, signcodes, glyphs}
    %%   glossary -> {utils, model, parser}
    %%   render -> {utils, platform, signcodes, sharedvocabulary, model, parser, glyphs, mdcreader}
    %%   io -> {utils, signcodes, sharedvocabulary, model, parser, mdcreader}
    %%   document -> {utils, signcodes, sharedvocabulary, model, parser}
    %%   mdcreader -> {sharedvocabulary}

    classDef base fill:#EEF6FF,stroke:#666,color:#000;
    classDef core fill:#E9F7E9,stroke:#666,color:#000;
    classDef docLayer fill:#E4F1E4,stroke:#666,color:#000;
    classDef mid fill:#FFF6E0,stroke:#666,color:#000;
    classDef conf fill:#FFF0F8,stroke:#666,color:#000;
    classDef uiStyle fill:#FDECEC,stroke:#666,color:#000;
    classDef ext fill:#F0F0F0,stroke:#666,color:#000,stroke-dasharray: 3 3;

    ui[jsesh.ui]:::uiStyle

    subgraph MidRow[" "]
        io[jsesh.io]
        render[jsesh.render]
        defaults[jsesh.defaults]
    end

    gloss[jsesh.glossary]
    doc[jsesh.document]
    mdc[jsesh.mdcreader]

    subgraph CoreRow[" "]
        model[jsesh.model]
        parser[jsesh.parser]
    end

    glyphs[jsesh.glyphs]

    subgraph BaseRow[" "]
        shared[jsesh.sharedvocabulary]
        signcodes[jsesh.signcodes]
        utils[jsesh.utils]
        platform[jsesh.platform]
    end

    res[jsesh.resources]

    utils -->|1| res
    model -->|13| shared
    model -->|4| signcodes
    model -->|2| utils
    parser -->|12| shared
    parser -->|2| signcodes
    glyphs -->|17| signcodes
    glyphs -->|10| utils
    glyphs -->|1| platform
    mdc -->|46| model
    mdc -->|44| parser
    doc -->|11| glyphs
    doc -->|1| mdc
    io -->|16| doc
    render -->|6| doc
    gloss -->|2| glyphs
    gloss -->|1| mdc
    defaults -->|3| gloss
    ui -->|119| render
    ui -->|10| io
    ui -->|4| defaults
    res -.- resNote["Lives in the jseshLabels<br/>module, not in jsesh"]

    class io,render mid;
    class defaults,gloss conf;
    class doc,mdc docLayer;
    class model,parser,glyphs core;
    class shared,signcodes,utils,platform base;
    class res,resNote ext;
```

**Legend**

56 edges reduce to 21. The skeleton has a single source and four sinks:
`jsesh.ui` needs only **three** direct dependencies — `io`, `render` and
`defaults` — and reaches everything else through them;
`signcodes`, `sharedvocabulary`, `platform` and `resources` are the sinks.
There are two ways down from `jsesh.ui`: the *document* one
(ui → io/render → document → mdcreader → model, parser) and the *configuration* one
(ui → defaults → glossary → glyphs). They are no longer separate branches
meeting only at the bottom: `jsesh.document` now imports `jsesh.glyphs`
(11 imports, all from `jsesh.document.embeddedsigns`). `model` and `parser` still import nothing from `glyphs`, and
`glyphs` still imports nothing from the model.

## History of the clean-up

**Renamings / moves**

| before | after |
|---|---|
| `jsesh.swing` | `jsesh.ui.widgets` |
| `jsesh.editor` | `jsesh.ui.editor` |
| `jsesh.clipboard` | `jsesh.ui.clipboard` |
| `jsesh.graphics.export` | `jsesh.ui.export` |
| `jsesh.glossary` (mixed) | `jsesh.glossary` (model) + `jsesh.ui.glossary` (UI) |
| `jsesh.defaults.PredefinedFonts` | `jsesh.glyphs.fonts.PredefinedFonts` |
| Gardiner-code core (was under `jsesh.glyphs`) | `jsesh.signcodes` (GardinerCode, ManuelDeCodage, CanonicalCode, HieroglyphCodesSource) |
| `jsesh.graphics.glyphs` | merged into `jsesh.glyphs` (bzr fonts included) |
| `resources/jsesh/glyphs/resources/basicGardinerCodes.txt` | `resources/jsesh/signcodes/basicGardinerCodes.txt` |
| — | `jsesh.ui.palette` (new), later moved to the `jseshPalette` module (2026-12) |
| `jsesh.ui.glossary` | `jseshGlossaryEditor` module (2026-12) |
| `jsesh.parser.MDCParserModelGenerator`, `jsesh.parser.AstModelBuilder` | `jsesh.mdcreader` (new) |
| most commands of `jsesh.ui.editor.JMDCEditorWorkflow` (2026-12) | `jsesh.ui.editor.workflow` (new): one object per domain, `EditingSession` |
| typing state of `jsesh.ui.editor.JMDCEditorWorkflow` (2026-12) | `jsesh.ui.editor.Typing` (new; stays in `jsesh.ui.editor`, so that `jsesh.ui.editor.workflow` still imports no `jsesh.ui`) |

The diagrams draw `jsesh.ui.editor` as one node, sub-packages included.
Inside it, `jsesh.ui.editor.workflow` (December 2026) imports no `jsesh.ui`
package at all: it depends only on `document`, `model`, `render`, `io`,
`parser` and `sharedvocabulary`, so it sits *below* the rest of the editor,
which reaches it through `JMDCEditorWorkflow`. Keep it that way: a command
which needs Swing belongs in `JMDCEditor` (or `EditorPopups`), not there.

**Layering violations fixed** (edges that no longer exist)

- `parser -> model` (was 4; removed 2026-09-24). This one was not an upward
  edge, but it tied the syntax layer to the model. It had two causes.
  `MDCParserModelGenerator` and `AstModelBuilder`, which interpret the AST
  into the model, moved to the new `jsesh.mdcreader` package. The AST stored
  model constants (`SymbolCodes` ints, `WordEndingCode`, the model's
  `ToggleType`); it now stores the lexer's own enums (`SignSubType`,
  `PhilologyKind`, `jsesh.parser.lexer.ToggleType`, and a new
  `jsesh.parser.ast.WordEnding`), and the mapping to model constants moved
  from `MDCParser` to `AstModelBuilder`. Moving the bridge to `jsesh.io`
  was ruled out, because `jsesh.document` (`HieroglyphicTextModel`) needs it
  and `io -> document` already exists, which would create a cycle.
  Some AST javadoc still `{@link}`s model classes for comparison; those are
  documentation cross-references, not imports. (Since then, `ToggleType` has
  moved to `jsesh.parser.lexer.symbols` and `WordEnding` to
  `jsesh.sharedvocabulary`.)

- `model -> parser` (was 2, red; removed 2026-09-24) — two causes. The
  `jsesh.model.api` marker interfaces (`CadratInterface`, `HBoxInterface`…)
  were implemented by both the model classes and the `jsesh.parser.ast`
  nodes, but carried no methods and were never used as types, so the
  package was deleted outright. `jsesh.model.tools.MDCCodeExtractor`, which
  parses an MdC string and walks the AST, moved to `jsesh.parser`, where it
  belongs. `jsesh.model` no longer imports `jsesh.parser` in any form.

- `glyphs -> ui.widgets` (was 1, red) — a javadoc-only `{@link}` in
  `UserSignWriter`, and then the orphaned `import` that survived the `{@link}`'s
  removal. Both are gone; `jsesh.glyphs` no longer references the UI in any
  form, and `jsesh.ui` is once more a pure consumer.
- `signcodes -> glyphs` (was 1, red) — `ManuelDeCodage` read its Gardiner-code
  list through `jsesh.glyphs.resources.EmbeddedGlyphsPathResources`, which was
  the only thing keeping `signcodes` from being a leaf. The resource file moved
  to `src/main/resources/jsesh/signcodes/`, `ManuelDeCodage` opens it itself
  with a private `getBasicGardinerCodes()`, and the now-unused accessor was
  dropped from `EmbeddedGlyphsPathResources`. Note the resources caveat: the
  stream is resolved relative to the class's package, so the `.txt` had to
  move together with its reader.
- `model -> io` (was 3, red) — the document model no longer reaches up into
  serialisation. This was one of the two red edges left in the previous
  revision.
- `model <-> glyphs` (was `model -> glyphs` 6 and `glyphs -> model` 2) — the
  Gardiner-code identity classes moved out of `jsesh.glyphs` into the new
  `jsesh.signcodes` package, which both `model` and `glyphs` now depend on
  *downwards*. The two used to be a mutual pair; they no longer import each
  other at all.
- `glyphs <-> graphics.glyphs` — `jsesh.graphics.glyphs` was folded into
  `jsesh.glyphs`, so both directions of that pair vanished.
- `render -> editor`, `swing -> editor`, `swing -> defaults`,
  `defaults -> editor`, `export -> editor`, `utils -> platform`.
- `io -> ui.export` — `PDFExportConstants` moved to `jsesh.io.constants`, so
  the PDF exporter and the PDF importer both import it downwards.
- `glyphs -> render`.
- `glyphs -> defaults` — `ExternalSignImporterModel` used exactly one method
  of `UserFontDirectoryManager`, so that method became the one-method
  interface `jsesh.glyphs.signsource.UserSignWriter`, which
  `UserFontDirectoryManager` implements. `ui.widgets -> defaults` went away
  with it, and the application modules were untouched: they still pass a
  `UserFontDirectoryManager`, which simply satisfies the interface.
  This deliberately keeps the app-scoped, preference-touching class *out* of
  `jsesh.glyphs`: no file under `jsesh/glyphs/` references `java.util.prefs`,
  and embedders can supply their own writer.
- `render -> defaults` — `PredefinedFonts` was not app-scoped at all (it only
  wrapped four `jsesh.glyphs.fonts` classes), so it moved *down* into
  `jsesh.glyphs.fonts` rather than its caller moving up. `jsesh.defaults` is
  left holding only genuine app-scoped assembly.

**Watch out for javadoc-only imports.** Importing a class purely to shorten a
`{@link}` creates a real edge in this graph even though no code depends on it.
It happened twice. `PredefinedFonts` briefly reintroduced `glyphs -> defaults`
that way, and `jsesh.glyphs.signsource.UserSignWriter` then imported
`jsesh.ui.widgets.signimportdialog.ExternalSignImporterModel` solely for a
`{@link}` — reintroducing `glyphs -> ui.widgets`, the very edge the
`UserSignWriter` interface had been extracted to remove. There is a second
half to the lesson: deleting the `{@link}` is not enough, since the `import`
outlives it and keeps the edge alive. Both are now fully cleaned up.

- `document -> render` (was 1, red; appeared 2026-11-04, removed 2026-12-20) —
  `DocumentPreferences` imported `PageTextPosition` (page title and page
  number) from `jsesh.render.style`, which made a cycle, since `render` depends
  on `document`. The enum moved to `jsesh.sharedvocabulary`.

**Layering violations remaining**: none.

**`jsesh.sharedvocabulary`** (added 2026-10-30) is a pure leaf like `signcodes`: the constants that
the parser's AST and the model both need (insert direction, kerning axis, cartouche part/type, word ending),
and `PageTextPosition`, needed by the document preferences, their serialisation and the rendering.

**`jsesh.document.pictures`** (added 2026-11-27, SVG pictures and free zones): the pictures of a
document, their cleaning and their drawing (with the external library JSVG, `com.github.weisj:jsvg`).
It uses `jsesh.utils.io.SecureXml`, the hardened XML reader, factored out of `SVGSignSource`, which
uses it too. `jsesh.render` reaches down to it (`JSeshRenderContext.pictureSource()`, the layout and
the drawing). `jsesh.model.Picture` only knows the code of its picture, so `model` gains no edge.
