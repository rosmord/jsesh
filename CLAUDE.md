# CLAUDE.md

@CLAUDE.local.md

## Project Overview

JSesh is a Java hieroglyphic editor for Egyptian texts, using the Manuel de Codage (MDC) encoding standard.

- it can be used as a standalone application (in `jseshAppli`),
- but it's also a library which can be embbeded in other applications.

Developer reflections and a daily log are written in `00_Documents/journal/DevelopperJournal.md`; open todos live under `00_Documents/tracking/TODO/` (`01_easy`, `02_important`, `03_longterm`).

For the `jsesh` module's internal package layering (which package may depend on which, generated from actual imports), see `00_Documents/documentation/jsesh-package-dependencies.md`. For how to *use* the library from outside code, see `00_Documents/documentation/programmer_documentation.md`. The vocabulary which is easy to misunderstand (hard line break vs soft wrap, quadrat, scope, ligature, glossary...) is defined in `00_Documents/documentation/technical_glossary.md`: check it before naming something, and add the terms you introduce.

## Various notes

- The current development is moving towards an improved and more logical API. API compatibility with older code is not a goal.

- older code may contain latin-1 characters (mostly in comments and javadoc). We are currently using UTF-8 everywhere, so if you meet a latin-1 character in a comment, place replace it with its UTF-8 equivalent. You should also signal it.

- Helper classes (classes with only static methods, attached to a actual class) should have a name ending with `Helper`. E.g. `HwtSquareHelper`. In some specific cases, other names might be relevant, but Helper is easier to spot than using the plural, for instance.



## jsesh-todos branch

The management of TODOS and their tracking has been moved to a specific branch, `jsesh-todos`. the `master` branch and other branches won't contain TODOS (if they still do, it's temporary).

## Build Commands

```bash
./gradlew clean build
```

The `jsesh` module's MDC lexer is hand-written (`jsesh.parser.lexer`,
built on the generic scanner framework in the separate `mdwlexer` module) —
no generated sources or codegen step remain for it. The JFlex-generated
`MDCLexAux` and its spec (`jsesh/src/jlex/MDCLexAux.l`) were retired in favour
of `jsesh.parser.lexer.MdcLexer`/`MdcLexicon`.

## Module Structure

Modules are listed in `settings.gradle.kts`. Entry points: `jsesh.appli.Main` (`jseshAppli`), `jsesh.utilitysoftwares.signinfoeditor.Main` (`signInfoAppli`). `mdwlexer` is the generic scanner framework `jsesh.parser.lexer` is built on. `jseshTests` holds demo programs, not unit tests. `jseshJsExport` exports fixtures for `jsesh-js/` (`./gradlew :jseshJsExport:exportAll`). `jseshUnicodeCatalogue` writes a PDF comparing JSesh signs with their Unicode equivalents, to check the MdC → Unicode table (`./gradlew :jseshUnicodeCatalogue:run`, option `-Pfont=`).

## JavaScript port (`jsesh-js/`)

TypeScript port (npm workspaces; `cd jsesh-js && npm test`, `npm run dev` for the examples). `packages/core` mirrors the Java parser, model, writer, layout (`jsesh.render.layout`, `jsesh.render.view`) and drawing (to SVG), keeping Java names; `packages/glyphs` loads the font data exported from Java; `packages/elements` holds the Web Components. Tests compare the port with fixtures exported by `jseshJsExport` (ASTs, written MdC, view trees). When changing the Java layout or drawing, re-run `./gradlew :jseshJsExport:exportAll` and the JS tests. See `jsesh-js/README.md` (build), and `jsesh-js/documentation/` (`user-guide.md`, `customisation.md`, and `maintainer-guide.md` for the architecture).

**ONLY PROCEED TO JSESH-JS PORT IN A SEPARATE PHASE.** You may suggest it, but it should be done in a second time. Mostly because leftovers from existing branches may keep incorrect data in the JS test files.

## Architecture

### Package roots (`jsesh` module)

The module is organised domain-first, bottom to top: base → core → document →
middle → config → UI. Dependencies run downwards; nothing below `jsesh.ui.*`
may import it. Full generated dependency diagrams (with edge counts, and a
running log of layering fixes) live in
`00_Documents/documentation/jsesh-package-dependencies.md` — treat that file
as the source of truth for which package may depend on which.

**Embedding note:** `jsesh.defaults.UserFontDirectoryManager` is the only class
in `jsesh.defaults` that touches `java.util.prefs`. A library embedder that
doesn't want JSesh's own preference tree can ignore it and call
`HieroglyphResourcesBuilder.buildFull(DirectoryReference, Glossary)` directly with
a bare `DirectoryReference`/`Glossary`. Conversely, `buildFullFromUserPreferences()`
is the one-line convenience for embedders who *do* want "use it like JSesh
itself" (reads the user's font directory and glossary from prefs for you). See
`00_Documents/documentation/programmer_documentation.md` §11.

### Document Model (`jsesh.model`)

The model is a tree (`HieroglyphicText` → `TopItem`s such as `Cadrat`, `Cartouche`, `LineBreak` → `HBox` → `HorizontalListElement`s: `Hieroglyph`, `InnerGroup`, `ComplexLigature`) with visitor and observer patterns. `Zone` (`%zone[...](...)`) is a `TopItem` with its own layout area; its `ZoneContent` is an item sequence of `TopItem`s, so zones can nest. `AbsoluteTab` (`?N`) and `Tab` (`%tab`, dynamic tab stops) are also `TopItem`s, as are `HRule` and `RunningAnnotation` (`%haplography`, `%lacuna`: a line along the text, possibly filling its tab cell).

- The interpreted model (`jsesh.model`) and the literal parse AST (`jsesh.parser.ast`) share no types, and neither package imports the other; `jsesh.mdcreader` bridges them.
- `ModelElement` is the abstract base; all elements support an observer pattern for change notification.

### MDC Parser (`jsesh` module)

- Grammar: hand-written recursive descent parser, `jsesh.parser.MDCParser`, which builds a literal AST (`jsesh.parser.ast.AstDocument`). It replaced an earlier CUP-generated parser (`jsesh/src/jcup/MDCParse.y`, retired once checked equivalent construct-by-construct).
- Lexer: hand-written, `jsesh.parser.lexer.MdcLexer`/`MdcLexicon`, built on the generic scanner framework in the `mdwlexer` module (replacement for the retired JFlex-generated `MDCLexAux`, formerly `jsesh/src/jlex/MDCLexAux.l`). `MDCParser` drives `MdcLexer` directly and switches on its `MdcSymbolCode` enum.
- `jsesh.parser` (lexer, parser, AST) does not depend on `jsesh.model`. The AST stores the lexer's own enums (`SignSubType`, `PhilologyKind`, `jsesh.parser.lexer.symbols.ToggleType`); their mapping to `jsesh.model.constants` codes lives in `jsesh.mdcreader.AstModelBuilder`. The enums of `jsesh.sharedvocabulary` (e.g. `WordEnding`) are used as is by both the AST and the model, with no mapping. Don't add `jsesh.model` imports to `jsesh.parser`.
- High-level entry point: `jsesh.mdcreader.MDCParserModelGenerator` (returns a `HieroglyphicText`)
- Lower-level entry point: `jsesh.parser.MDCParser` itself (returns the literal `AstDocument`, walkable with `jsesh.parser.ast.AstVisitor`)

### Sign/Glyph Database (`jsesh.glyphs`)

- `jsesh.glyphs.signdata.HieroglyphDatabase` — abstraction for querying ~6500 Egyptian signs
- `ManuelDeCodage` / `GardinerCode` (in `jsesh.signcodes`, a separate top-level package, not under `jsesh.glyphs`) — Gardiner sign code system (standard Egyptology codes like `A1`, `G17`)
- `jsesh.glyphs.fonts` — shape repositories (`PredefinedFonts`, `DirectoryHieroglyphShapeRepository`, `CompositeHieroglyphShapeRepository`, `ResourcesHieroglyphicShapeRepository`)
- `jsesh.glyphs.signsource` — importers reading sign shapes from SVG, TTF, BZR and TML

**Resources caveat:** `EmbeddedGlyphsPathResources` and `MdcUnicodeTable` load
their data with `getResourceAsStream("name")`, resolved *relative to the
class's package*. Moving those classes means moving the matching directory
under `src/main/resources` too, or sign loading breaks at runtime only.

**Genuine singletons:** `jsesh.model.unicode.MdcUnicodeTable`,
`jsesh.signcodes.ManuelDeCodage`, and
`jsesh.glyphs.fonts.GnutraceHieroglyphShapeRepository` are logical, not
accidental, singletons — each wraps one immutable, global piece of data (the
MDC↔Unicode table, the Manuel de Codage sign-code table, the Gnutrace shape
repository) that has exactly one valid instance for the whole JVM. Don't
"fix" their singleton pattern into instance-per-caller.


### Rendering (`jsesh.render`)

- Specification-driven rendering via `jsesh.render.style.JSeshStyle`
- Custom device contexts support PDF (iText 2.1.5), RTF, SVG, and screen output
- Vector clipboard support via [JVectClipboard](https://github.com/rosmord/jvectclipboard) also by Serge Rosmorduc

### i18n

All user-visible strings live in `jseshLabels`. When adding UI text, add it there rather than inline.

## Logging

- Library code logs through `System.Logger` (`private static final System.Logger LOGGER = System.getLogger(X.class.getName());`), never `java.util.logging` directly, and never configures logging. Only the application (`jsesh.appli.logging.JSeshLogging`) configures the back-end (`java.util.logging`, log file always on). See `programmer_documentation.md` §17.
- No new `printStackTrace()` / `System.err.println`: convert the old ones when you rewrite the code around them (they still reach the log file meanwhile). `INFO` only for rare, session-level events; per-keystroke or per-repaint messages are `DEBUG`/`TRACE`.

## Documentation comments

- Write javadoc as Markdown documentation comments (`///`, JEP 467), not `/** ... */`. Existing `/** */` comments are being converted gradually: convert one when you rewrite it, but don't mass-convert unrelated files.
- Links in Markdown comments use reference syntax: `[Foo]`, `[Foo#bar(int)]`, `[text][jsesh.x.Foo]`.
- Link direction versus the package layering (see `00_Documents/documentation/jsesh-package-dependencies.md`):
  - **Downwards or same layer:** a short name is fine if the class is already imported for code.
  - **Upwards** (a lower package pointing to a higher one, e.g. `jsesh.parser` → `jsesh.mdcreader`): allowed, and useful as "see the high-level API", but always write the **fully qualified** name (`[jsesh.mdcreader.MDCParserModelGenerator]`). **Never add an `import` just for a comment**: it creates a real source dependency that the dependency diagrams count.
  - **Non-public targets:** link to a package-private (or private) class or member only from its own package. From another package, public javadoc can't resolve the link. Link to the nearest public entry point instead (e.g. `[jsesh.mdcreader.MDCParserModelGenerator]` rather than the package-private `AstModelBuilder`), or write the name as code.
  - **Outside the current Gradle module** (e.g. from `jsesh` to `jseshAppli` or `jseshSearch`): don't link. Write the name as code, `` `jsesh.search.SomeClass` ``, because javadoc can't resolve it when documenting this module.

## UI changes

Claude can't run the Swing app (or the web editor) interactively, and a green build doesn't show that a UI change works. So after any change to the UI (dialogs, popups, menus, shortcuts, focus, caret/keyboard navigation, clipboard, the web editor), end the answer with:

- a statement that the change was **not tried in the running app** (unless it really was), and
- a short **manual test checklist**: numbered steps, with the exact MdC to type, the keys or menu items to use, and the expected result. Include the edge cases that tend to differ: first window at startup vs a window opened with Cmd-N, left-to-right vs right-to-left and horizontal vs vertical text/zones, an empty document, and (for the web editor) resizing the page.

### Keyboard shortcuts

- Before proposing a menu or key shortcut, grep **all** the action and menu definitions for existing bindings (Shift and Alt variants included) ;
- check the macOS system shortcuts too (e.g. Cmd+Shift+Space is the input-source selector; Cmd+I is italic; Cmd+Shift+C is the cartouche command). 
- List the conflicts you checked in your answer. If every sensible binding clashes, say so and let me decide, rather than reshuffling existing ones.

## Bash commands

- note that we run on a mac.
- macOS sed doesn't support `\b`, so those substitutions silently no-op'd. Use python instead.
- This is macOS: BSD `sed` differs from GNU `sed`. Do not use `sed -i` for edits. Use the Edit tool, or Python for scripted multi-line or indentation-sensitive changes.

## git management

Git will be managed manually. **Never** commit or push. It's up to me. You can of course use git to look at history - temporary local worktrees are fine, but it should never impact the current archive.

## Testing

- Run the tests for ALL modules (the full Gradle build plus the JS port tests), not just the module you touched.
- Any change to Java layout or rendering (line wrapping, kerning, justification, zones, @insert) must be mirrored in the JS port. Run the JS fixture tests to confirm the view trees still match Java. If the JS port can't support a feature yet, say so explicitly.
- Before writing an MdC test fixture, check the MdC syntax in existing tests or the parser. Don't guess.