# JSesh developer journal

This journal should only be edited and modified in the Development branch.

🍰
: easy task

❗️
: important task

## Next pending steps

- [ ] use i18n for texts in the JSesh Palette

## Important decisions

- Use the handy list of abbreviations in https://tla.digital/listings/bibliography/ for the SignInfo editor.

- When a method **semantically** creates a new object (vs. a methods which gives lazy access to a field which is built on demand), it should be named `createXXX`. The only exception should be when using the **builder** pattern, where the method should be named `build()` (usually just `build()`).

### Format of the jseshGlyph.jar file

This file, which contains the fonts, is currently a jar file, containing the svg files for the font, and a file called `list.txt`. In older versions, it used to contain two columns, one with the code of the glyph, and the other with the name of the file. We have now simplified this, and we list only the name of the file. for instance, the group ḥnꜥ would not be rendered as V28*(N35:D36) but more like V28\130*(N35:D36) (in fact, "short" versions of ayin and n would be used).

## Daily log

## 2026-12-23

- **Copy as simple MdC.** New *Copy as > Simple Manuel de Codage Text* (`EditorClipboard#copyAsSimpleMdC`, `CopyAsSimpleMdCAction`, `ActionsID.COPY_AS_SIMPLE_MDC`). `jsesh.io.mdc.SimpleMdCConverter` first rewrites a copy of the text with basic constructs only (ligatures of at most 3 signs, other complex quadrats turned into one-sign quadrats, zones replaced by their content, tabs/rules/pictures dropped, embedded signs replaced by their Gardiner equivalent when declared), then writes it with `MdCModelWriter`. Not tried in the running app. No JS port (clipboard feature).

## 2026-12-20

- The Mac application did not run correctly, because the commit 0d44959a (2026/12/7) (« added an EventDispatchWatchdog to understand possible problems in the UI ») had introduced a dependency on the module `java.lang.management`. It now has been added to the embedded JRE.
- updated the search function so that it can point precisely to the text location, even in zones.

## 2026-12-17

- **Input modes in the web editor** (`jsesh-js/packages/editor`). `Typing` gets `InputMode` (same values as JSesh), `mode`, `setMode`, `typeLetter(letter, shift, capsLock)` and `followCaret()`; `state.mode`. Text modes: every character is a letter (Alt + ASCII letter/digit left to the browser; AltGr = Ctrl+Alt now types), Enter is a line break, `!` a letter; line numbers typed and erased letter by letter (also in JSesh). Transliteration: Caps-Lock capitals, Shift chooses the letter, `^` ignored, as in Java (`KeyInput.getModifierState`). The mode follows the text after a move (not when the selection grows) and after `setText`. **No keyboard shortcuts** (browsers keep Ctrl/Cmd-T...): `<jsesh-editor>.typingMode` (not `inputMode`, a standard `HTMLElement` property), `insertLineBreak()` forwarded; Vue: `setInputMode`, `insertLineBreak`, a mode selector in `JSeshEditorToolbar` (labels `mode`, `modes`); example page: a selector. Docs: user guide (Input modes, with a recipe for one's own keys), customisation, maintainer guide. Not tried in a browser.
- **JS port of `Typing`** (`jsesh-js/packages/editor`). New `typing.ts`: `Typing` (`session.typing`), seen by the session through `TypingHost`. `EditorSession.changed()` calls `typing.externalChange()` (unless `keepTyping`: options, reading errors, `refresh`); `Typing` marks its own changes (`asTyping`). Aligned with JSesh: moves and commands keep the code being typed (they used to put it in the text first); only `!` (new `insertLineBreak()`) and `insertTab()` commit it. `toggleRed`, `group`, `cartouche` now end the grouping too. Kept on purpose: a palette sign (`insertSign`) is typing in JS (`p:` + palette `t` gives `p:t`). API: `possibilities`, `typeCharacter`, `acceptSeparator`, `nextPossibility`, `escape`, `backspace`, `delete` moved to `session.typing`, no delegation. The undo + space bug never existed in JS (`changed()` already cleared the possibilities); now tested. Caps-Lock transliteration not ported: the web editor has no input modes. Docs: `customisation.md`, `maintainer-guide.md`, `user-guide.md`. Not tried in a browser.
- **Transliteration: Caps-Lock for capitals, `^` without effect.** As in the transliteration keyboards (https://jsesh.qenherkhopeshef.org/varia/transliteration), Shift chooses the letter (MdC: `x` ḫ, `X` ẖ) and Caps-Lock makes a capital (Ḫ, H̱). New `Typing.keyTyped(char, boolean shiftDown, boolean capsLock)`; `MDCEditorKeyManager` reads Caps-Lock with `Toolkit.getLockingKeyState` (false if unsupported). With Caps-Lock the letter is rebuilt from Shift, as macOS gives `X` with or without Shift.
  - Reason: `^` (next letter uppercase) is a dead key on the French keyboard: `^x` swallowed the first `x`, `^a` gave `â`. `^` now does nothing in transliteration. The *Uppercase Transliteration* mode (menu, Mod-Shift-T) is kept, for one letter.
  - Not a regression of the `Typing` extraction: same code before. Also checked: `A1:B1` then undo gives `A1` (the grouping replaces `A1` in one operation), as before.
  - Test `TypingTransliterationTest`. Not tried in the running app. JS web editor not changed (separate phase).
- **Typing extracted from the workflow, and its end made automatic** (points 1 and 2 of `rapport_architecture_editeur.md`; the TODO of 2004 at the top of `JMDCEditorWorkflow`: "we always clear the states, except in some particular transitions").
  - New `jsesh.ui.editor.Typing` (`workflow.typing()`): code being typed, separator, possibilities, input mode, typed keys, backspace/delete, listeners. Moved there, no delegation kept: `keyTyped`, `acceptSeparator`, `addToCode`, `addSign`, `nextPossibility`, `prepareChoiceOfPossibility`, `getPossibilityChoices`, `getSelectedPossibilityIndex`, `selectPossibility`, `getCurrentCode`, `getCurrentSeparator`, `getMode`/`setMode`, `doBackspace`, `doDelete`, `focusGained`/`focusLost`, `add/removeTypingListener`, `isCodeChar`, `isSeparatorChar`. `addSameLevel` (no caller) removed. The workflow is a facade: 466 lines (1 263 before), `Typing` 761 (mostly moved code and its comments).
  - **The end of the typing is observed, not called.** The workflow passes every caret and text event to `Typing` first; a change it didn't make itself (it marks its own changes, `asTyping`) ends the typing: possibilities forgotten, separator reset, code kept. Possible because the caret and the model notify synchronously.
  - `EditingSession`: `interruptTyping()`, `forgetPossibilities()` and `clearMark()` removed (75 calls in the domain objects down to 8: 3 `commitTyping`, 2 `keepingSeparator`, 3 `followCaret`; `clearMark()` → `getCaret().unsetMark()`). Left: `commitTyping()` (before a line break or a tab), the new `keepingSeparator(Runnable)` (sign changes without a selection, `shadeQuadrats`), and `followCaret()`.
  - **Changes of behaviour.** Cmd-Z then space no longer undoes a second time (bug: `nextPossibility` acted after an undo). A sign added from outside (`addSign`: palette, embedded signs, search form) now ends the grouping. Expanding the selection and `selectCurrentLine/Page` now reset the separator too. Any caret or text change, even a click or an undo, ends the typing.
  - New test `TypingResetTest` (4 of its 7 cases fail on the old code). Full Gradle build and JS tests pass; not tried in the running app. The JS port (`EditorSession`) is not changed: separate phase.
- **Editor listeners: text and typing separated.** `MDCModelEditionListener` now only reports the text (`textEdited`, `textChanged`) and the caret. The typing in progress (code, separator, input mode, focus) goes to a new `TypingListener` (`addTypingListener()`/`removeTypingListener()`), with default no-op methods; `codeChanged` takes a `String` and `separatorChanged` the separator. `deleteCodeChangeListener` (which removed a model listener) is renamed `removeMDCModelListener`. `getCurrentCode()` returns a `String`, no longer the workflow's own `StringBuffer`. Two silent changes of the code are now reported: `clear()` and the `,` shortcut for `Ff1` (the code field didn't follow). This prepares the extraction of the typing into its own object: its events can leave with it.

## 2026-12-16

- **Splitting `JMDCEditor`, step 2: display options.** New `EditorDisplayOptions` (`jsesh.ui.editor`), obtained with `JMDCEditor#getDisplayOptions()`: `showKerningMarks`, `showLineBreakMarks`, `showZoneLimits`, `showTabs`, `showPageLimits`, each with a property change event (`SHOW_..._PROPERTY`); the editor listens to it and repaints. `editor.setShowTabs(true)` becomes `editor.getDisplayOptions().setShowTabs(true)`; the five `Toggle...Action` of `jseshAppli` were updated. 10 methods less in `JMDCEditor`.
  - Removed `setDebug` and `setDrawLimits`, and their fields: they were set, but read nowhere (dead since the old drawing code).
  - Test: `EditorDisplayOptionsTest`. Full Gradle build and JS tests pass; not tried in the running app.
- **Splitting `JMDCEditorWorkflow`, step 3: zones and pictures.** `ZoneEditing` (`workflow.zones()`) and `PictureEditing` (`workflow.pictures()`), in `jsesh.ui.editor.workflow`. The workflow goes down to about 2 900 lines (3 632 at the start).
  - Renamed: `addZone` → `zones().add`, `addFreeZone` → `addFree`, `unwrapZone` → `unwrap`, `getCurrentZone` → `getCurrent`, `selectCurrentZone` → `selectCurrent`, `moveToParentZone` → `moveToParent`, `get/setZoneParametersAtCaret` → `get/setParametersAtCaret`, `isZoneAtCaretInFreeZone` → `isCurrentZoneInFreeZone`; margin notes, `isCaretInFreeZone`, `moveFreeItem` and `getTextOrientation/DirectionAtCaret(fallback)` keep their names in `zones()`. `insertPicture` → `pictures().insert`, `get/setPictureParametersAtCaret` → `get/setParametersAtCaret`, `isPictureAtCaretInFreeZone` → `isInFreeZone`. `JMDCEditor#getTextOrientationAtCaret()` (no argument) is still there.
  - **Trap:** `shadeZone`, `unshadeZone`, `paintZoneInRed/Black`, `redZone` are *not* about `%zone`: "zone" there is the old word for the selection. They stay in the workflow, and will go with `groups()`. Noted in the glossary.
  - **`DelegatingAction` no longer uses reflection.** `MDCEditorKeyManager` gave it method *names* (`"unwrapZone"`), looked up with `getMethod`: a renamed method only logged an error, and the menu item silently did nothing. It now takes a `Runnable`, and `addDelegateAction` a `Consumer<JMDCEditorWorkflow>` (`JMDCEditorWorkflow::doDelete`, `w -> w.zones().unwrap()`): the compiler checks the 36 actions. Needed for the next steps anyway. (Side note: `addDelegateAction` ignores its `enabler` argument, and always did.)
  - `EditingSession` got `followCaret()` and `selectedItems()`.
  - Small change of behaviour: the zone, margin note and picture commands now all call `interruptTyping()` (possibilities *and* separator cleared). Some only cleared the separator, so `nextPossibility` could still act after, e.g., `addZone`.
  - Full Gradle build and JS tests pass; not tried in the running app.
- **Splitting `JMDCEditorWorkflow`, step 4: cartouches.** `CartoucheEditing` (`workflow.cartouches()`): `addCartouche` → `cartouches().add`, `get/setCartoucheFillAtCaret` → `get/setFillAtCaret`, same for `Kern` and `HwtSquare`; `JMDCEditorWorkflow.HWT_SQUARE_NONE/MIXED` → `CartoucheEditing.HWT_SQUARE_NONE/MIXED`. `CartoucheFlagState` is no longer nested in the workflow: `jsesh.ui.editor.workflow.CartoucheFlagState`. Same `interruptTyping()` change as for zones. The workflow is down to about 2 700 lines.
  - Full Gradle build and JS tests pass; not tried in the running app.
- **Splitting `JMDCEditorWorkflow`, step 5: lines.** `LineEditing` (`workflow.lines()`): line and page breaks, alignment of lines, dynamic tabs, line numbers, MdC of the current line. Renamed: `insertNewLine` → `lines().insertLineBreak` (the glossary's *hard line break*), `get/setLineAlignment(AtCaret)` → `getAlignmentAtCaret`/`setAlignment`, `getCurrentLineAsString` → `getCurrentLineAsMdc`, `setCurrentLineTo` → `setCurrentLineFromMdc`; the tab commands keep their names (also those of the JS editor's API). `JMDCEditor#insertLineNumber` is still there. The workflow is down to about 2 350 lines.
  - `EditingSession#commitTyping()`: line breaks and tabs are inserted *after* the sign being typed, which becomes a sign first, as with a space (`acceptSeparator(' ')`). Different from `interruptTyping()`, which drops it. New test `JMDCEditorLinesTypingTest`.
  - Pitfall met when writing it: `-` is a *code* character for the workflow (`isCodeChar`), so typing `-B1` gives one illegal code. Signs typed in a row are separated by spaces.
  - Full Gradle build and JS tests pass; not tried in the running app.
- **Splitting `JMDCEditorWorkflow`, step 6: signs.** `SignEditing` (`workflow.signs()`), around the old `applySignLevelModifications`: `setAngle`, `resizeSign` → `resize`, `reverseSign` → `reverse`, `doShadeSign` → `shade`, `setSignIsAtSentenceEnd/AtWordEnd/InsideWord` → `setSentenceEnd/setWordEnd/setInsideWord`, `toggleRedSign/WideSign/IgnoredSign/DeterminativeSign` → `toggleRed/Wide/Ignored/Determinative`, `toggleGrammar`, `hasSignAtCaret`. The workflow is down to about 2 150 lines.
  - Kept as it was: without a selection, a sign command forgets the possibilities but **keeps the separator** (`A1:` then *reverse*: the next sign is still grouped with `:`); with a selection, the grouping ends. Hence `EditingSession#forgetPossibilities()`. Not sure it was meant, but it is now written down, and tested.
  - New test `JMDCEditorSignEditingTest` (last sign vs selection, one undo, shading, `hasSignAtCaret`, separator). The writer writes sign shading as `A1\shading14`, not `A1#14`.
  - Also fixed in `programmer_documentation.md` a mention of `getCurrentZone()` forgotten at step 3.
  - Full Gradle build and JS tests pass; not tried in the running app.
- **Splitting `JMDCEditorWorkflow`, step 7: groups.** `GroupEditing` (`workflow.groups()`): `groupHorizontally`, `groupVertically`, `groupAsStack`, `ligatureElements` → `ligature`, `ligatureHieroglyphWithGroup`, `ligatureGroupWithHieroglyph` (`doComplexLigature` is now private), `explodeGroup` → `explode`, `centerGroup` → `center`, `buildAbsoluteGroup`, `replaceSelectionByAbsoluteGroup`. The workflow is down to about 1 670 lines (3 632 at the start).
  - **The "zone" = selection commands are renamed**: `doShade(int)` → `groups().shadeQuadrats(int)`; `shadeZone()`/`unshadeZone()`/`shadeZone(boolean)` → `setShaded(boolean)`; `paintZoneInRed()`/`paintZoneInBlack()`/`redZone(boolean)` → `setRed(boolean)`. Five methods less, and no more "zone" for the selection in the API. The action IDs (`SHADE_ZONE`, `RED_ZONE`...) keep their names, as they are keys of the label bundles and of the user's shortcuts. Glossary updated.
  - `buildLigature` moved to `GroupingHelper`: typing `&` uses it too.
  - Same small change as before for `ligature` (it now clears the possibilities as well). The others keep exactly their old resets (`shadeQuadrats` and `setRed` keep the separator...).
  - New test `JMDCEditorGroupEditingTest` (ligature, red/black, in zones, shading, quadrat shading).
  - Full Gradle build and JS tests pass; not tried in the running app.
- **Splitting `JMDCEditorWorkflow`, step 8: caret moves.** `CaretMoves` (`workflow.moves()`), which also holds the caret granularity: `cursorNext`/`cursorPrevious`/`cursorUp`/`cursorDown` → `next`/`previous`/`up`/`down`, `cursorToBeginningOfLine`/`cursorToEndOfLine` → `toLineStart`/`toLineEnd`, `cursorNextWord`/`cursorPreviousWord` → `nextWord`/`previousWord`, `get/setCaretGranularity` → `get/setGranularity`; `expandSelection`, `expandSelectionByWord`, `selectAll`, `selectCurrentLine`, `selectCurrentPage`, `selectCurrentTextPage`, `clearSelection`, `setCursor`, `setMark`, `setMarkToCursor` keep their names. `verticalPosition` and the word computations moved with them.
  - The biggest renaming so far (336 call sites, most of them `setCursor` and `setMark` in the tests). Only calls on a workflow were renamed: `selectAll` or `setCursor` on Swing components and on `JSeshView` are other methods.
  - The resets are the same as before (a move removes the mark, clears the possibilities and the separator, then follows the caret; `expandSelection...` clears nothing).
  - The workflow is down to 1 342 lines and 60 public methods.
  - New test `JMDCEditorCaretMovesTest` (resets after a move, `clearSelection`, `expandSelection`, `selectAll`, granularity, line start/end).
  - Full Gradle build and JS tests pass; not tried in the running app.
- **Splitting `JMDCEditor`, step 9: clipboard.** `EditorClipboard` (`editor.clipboard()`, in `jsesh.ui.editor`, next to the broker interfaces): `copy()`, `copy(DataFlavor[])`, `copyAsUnicode()`, `copyAsUnicodeWithFormatControls()`, `cut()`, `paste()`; the broker moves there too (`setMdcModelTransferableBroker` → `clipboard().setTransferableBroker`, plus a getter). `JMDCEditor` is down to 1 541 lines (1 785 at the start).
  - The three `printStackTrace()` of `paste()` are now a `WARNING` in the log.
  - No new test: the code is a plain move, and a test would need the system clipboard, which isn't there in a headless build. `JSeshFragmentTest` still covers the renumbering of embedded signs.
  - Full Gradle build and JS tests pass; not tried in the running app.
- **Splitting `JMDCEditor`, step 10: popups.** `EditorPopups` (`editor.popups()`): `showShadingPopup()` → `showShading()`, `showPossibilitiesPopup()` → `showPossibilities()`, `groupAsInsertion()` (which may open the list of the ways of inserting, with the compass and its keys). The editor gives it its icon factory through a package-private getter. `JMDCEditor` is down to 1 318 lines.
  - `JMDCEditor.groupAsStack()` was dead code (the `GROUP_AS_STACK` action calls `groups().groupAsStack()` directly): removed. Note that it beeped when there was nothing to group, and the action doesn't.
  - No new test (Swing popups, and a plain move).
  - Full Gradle build and JS tests pass; not tried in the running app.
- **Splitting `JMDCEditor`, step 11: pure delegations removed.** `addCodeChangeListener`, `deleteCodeChangeListener`, `getCodeBuffer`, `getCurrentSeparator`, `insertLineNumber`, `mustSave`, `insert(String)` and `getSelection` are gone; the callers (`JSeshViewCore`, a few application actions, the search form) go through `getWorkflow()`. `JMDCEditor` is down to 1 265 lines and 57 public methods.
  - Kept, as shortcuts for embedders: `setMDCText`/`getMDCText`/`clearText` (the content of the field), `getHieroglyphicTextModel`, `hasSelection`, `get/setInsertPosition`.
  - Also kept: `getTextOrientationAtCaret`/`getTextDirectionAtCaret`. They are not pure delegations, as they give the workflow the document's own orientation and direction as fallback; `VisualArrowKeyPolicy` uses them.
  - Full Gradle build and JS tests pass; not tried in the running app.
- **Splitting the editor: documentation.** `programmer_documentation.md` §10 has an *Editing commands* table (accessor, class, what for), a short example, and the editor's own helpers (display options, clipboard, popups) and shortcuts. `jsesh-package-dependencies.md`: the new package in the history table, and a note that `jsesh.ui.editor.workflow` imports no `jsesh.ui` package, so it sits below the rest of the editor (the edge counts were not regenerated). Glossary: *workflow* updated, new entry *editing session*.
  - Summary of the whole split: `JMDCEditorWorkflow` went from 3 632 lines (about 190 public methods) to 1 342 (60); `JMDCEditor` from 1 785 lines (about 95 public methods) to 1 265 (57).
  - Still open: `addPhilologicalMarkup` (wraps the selection, like `cartouches().add`) and `insertSpace`/`insertHalfSpace` remain in the workflow.
- **Philology.** `addPhilologicalMarkup(int)` → `workflow.philology().add(int)` (`PhilologyEditing`). Not in `groups()`: in the default mode (philology as signs) the command groups nothing, it inserts two signs; and `GroupEditing` is about quadrats. The rule stays simple: a command is found under the name of what it creates in the text.
  - `type` is the *structure* code (`SymbolCodes.EDITORADDITION`...); the signs are `type * 2` and `type * 2 + 1`. The old test wrote `BEGINEDITORADDITION / 2`, which is the same value; it now uses `EDITORADDITION`. Documented in the javadoc. Using `PhilologyKind` instead of an `int` would bring the parser's enum into the UI API: not done.
  - The structure mode shares `GroupingHelper.wrapSelection(session, list -> ...)` with `cartouches().add`. In the old code, philology removed the mark *after* replacing the selection, and cartouches *before*; checked on both orders of the selection ends that the result is the same.
  - New test `JMDCEditorPhilologyTest`, whose expectations were taken from the old method before the move (signs or structure, with or without selection, separator). Note: with no selection, the structure mode creates an empty `Philology`; with a selection, the signs mode leaves a mark (as before, `JMDCEditorWorkflowPositionTest` checks it).
  - Insertion of spaces (`insertSpace`/`insertHalfSpace`) stays in the workflow, with `insertElement`/`insertMDC`: they insert an element at the cursor.
  - Full Gradle build and JS tests pass; not tried in the running app.
- **Decisions.** *Group as stack* doesn't beep when there is nothing to group (as the other grouping actions). A sign command without selection keeps the separator: typing `A1:`, reversing `A1`, then typing `B1` still gives `A1:B1`.
- **Read-only editors: the guard is in the actions.** The `Enabler` given to `addDelegateAction` was never installed (`setEnabler` was never called, already before the split): in a read-only `JMDCEditor` (e.g. the sign notice of the palette's `SignInfoPanel`), the delegated shortcuts (new line, grouping, shading, spaces...) still modified the text. Only typing and a dozen hand-written actions checked `isEditable()`, each in its own way.
  - New base class `EditingAction` (`actionsUtils`): its `actionPerformed` is final and calls `edit(e)` only if the editor is editable. The test is made each time, so an editor can switch between editable and read-only. `EditingAction.of(editor, w -> ...)` for the commands of the workflow; `MDCEditorKeyManager` now has `addEditingAction(ID, command)` (32 actions) and `addDelegateAction(ID, command)` (4: moves and selection).
  - The 17 hand-written actions which modify the text or the document extend it. Three of them had no guard at all: `CenterGroupAction`, `SetTabAlignmentAction`, `AddPhilologicalMarkupAction`. `CutAction` keeps its own test, as it extends `AbstractSelectionAction`.
  - `Enabler` is gone, and `DelegatingAction` no longer has one.
  - The actions of `jseshAppli` (zones, pictures, margin notes...) are not guarded: the editors of the application are always editable.
  - Noticed on the way: without a selection, *Delete* does nothing at quadrat level (`doDelete` only removes the selection, or an element inside a quadrat). Not changed.
  - New test `JMDCEditorReadOnlyTest` (8 actions of each kind: they change an editable text, and leave a read-only one unchanged; moves still work; switching back to editable).
  - Full Gradle build and JS tests pass; not tried in the running app.
- **`possibilities()`: not done.** The five methods of the choice among possibilities look like a domain, but they are part of typing: replacing a possibility undoes the last insertion and calls `addCodeAndThenGroup()` again, with the code, the separator, the mode and `innerRetryPosition`. A `PossibilityEditing` would need all that from `EditingSession`, which would then expose the internals of typing. The real step, if any, is the old TODO: a state-oriented representation of typing (code, separator, mode, possibilities), to be planned on its own.
- **`clearCode`, `clearMark`, `clearSeparator` are now private.** Low-level primitives, each resetting a part of the typing state (`clearMark` also resets the separator, which its name doesn't say); public, they let callers leave that state inconsistent. Only `clearMark` had outside callers: the click and the right-click, just after `moveCursorToMouse` (which calls `moves().setCursor`). They now use `moves().clearSelection()`; same result, as `setCursor` has already cleared the possibilities. The domain objects keep `EditingSession.clearMark()`.
  - `isReadWrite`/`setReadWrite` (never read) are gone too. The workflow has 55 public methods.
  - Full Gradle build and JS tests pass; not tried in the running app.

## 2026-12-15

- **Splitting `JMDCEditorWorkflow` (and later `JMDCEditor`)**, which had about 190 public methods. Each new feature (zones, tabs, cartouches, pictures, margin notes, insertions) added its own `xxxAtCaret` methods. Plan: one object per domain, obtained from the workflow (`workflow.insertions()`, later `zones()`, `cartouches()`, `lines()`, `signs()`, `groups()`, `moves()`), in the new package `jsesh.ui.editor.workflow`. They only see an `EditingSession` (text model, caret, `scope()`, `interruptTyping()`, `clearMark()`); the typing state (code, separator, possibilities, mode) stays in the workflow. On the `JMDCEditor` side: display options, clipboard and popups in their own objects, and the pure delegations to the workflow removed.
  - **Step 1 done: insertions.** `InsertionEditing` holds the `%insert` choice state machine and its 7 fields. Shorter names, since the domain is in the accessor: `groupAsInsertion(ranker)` → `insertions().group(ranker)`, `prepareChoiceOfInsertion` → `prepareChoice`, `selectInsertion` → `select`, `changeInsertionEnlargement` → `changeEnlargement`, `MAX_INSERTION_ENLARGEMENT` → `InsertionEditing.MAX_ENLARGEMENT`... `InsertionChoice` moved to the new package (else `jsesh.ui.editor` ↔ `.workflow` cycle). `GroupingHelper`: `selectionOrTwoPreviousItems` and `toSubCadrat`, shared with `groupAsStack`/`groupAsCadrat`, which stay in the workflow until `groups()`.
  - Breaking change for embedders (API compatibility is not a goal). Full Gradle build and JS tests pass; not tried in the running app.

- **Kerning of the hwt squares**: a hwt end with a small square (`<h1-H-bit-t:.-h2>`) lets the signs which stay clear of the square slip over it, up to the end line. The square is treated as filled. New `HwtSquares` (`jsesh.render.elements.cartouche`): the square of an end, and the obstacle (square + end line), in layout coordinates, where `SECOND` is the low side across the text (bottom in lines, left in columns), whatever the direction. `HwtSquaresTest` draws the hwt with `HwtDrawer` in the 8 combinations (lines/columns, ltr/rtl, `SECOND`/`THIRD`, start/end) and checks the squares are where the layout thinks they are. `Layout.kernCartoucheLoops` became `kernCartoucheEnds`, and handles both. Same `[kern=no]` and menu toggle (its label, now *Fit signs into the ends*, was reworded).
  - The margin is `hwtSmallMargin` + line width from the *outer* side, which is exactly the old content position: signs which reach the square (or have no square nearby) keep the previous layout.
  - **Spaces**: `t:.` is the way of lifting the `t`, so the space under it must not count as an obstacle, while a space of its own (`<h1-t-..-h2>`) is room the user asked for and still does. New `ViewOutlineExtractor.Spaces` (`IGNORED`, `ALL`, `STANDALONE`; the boolean constructors still work).
  - **Hwt square size** (`Cartouche.hwtSquarePercent`, MdC `[square=N]`, % of the cross dimension; 0 = style default): `Layout.visitCartouche` computes the cross dimension before the end lengths; `HwtSquares`/`CartoucheSizeHelper`/`HwtDrawer` take the size; workflow `get/setCartoucheHwtSquareAtCaret`; `SetCartoucheHwtSquareAction` (Format menu + context menu). JS port still to do (phase 2: `cartouches.ts`, `layout.ts`, builder, writer, `ParserCases` + fixtures).
  - **JS port** (second phase): `hwtSquare`/`hwtObstacle`/`hwtHasSquare` (`render/cartouches.ts`; the obstacle is one polygon instead of an `Area`), `Spaces` (`view-outline-extractor.ts`, accepted by `Kerner` and `Layout.kerner`, booleans still work), `kernCartoucheEnds` (`layout.ts`). 10 hwt cases added to `ParserCases`; fixtures regenerated, all layouts match Java; `cartouche-kerning.test.ts` has the property tests.
- **Kerning of the cartouche loops** (idea from Mark-Jan Nederhof's RES, where the ends of a cartouche act as if a `%hkern` were active): in `<-ra-wsr-s-C10->`, the `ra` now slips into the bulge of the loop, instead of stopping at its chord (the straight line where the body of the cartouche ends). Always on, for regular cartouches only (`CartoucheType.CARTOUCHE`); hwt, serekh, castle and circular enclosure are untouched (circular enclosures could follow, their ends are curves too).
  - The curve of a loop is now built in one place, `CartoucheLoops` (`jsesh.render.elements.cartouche`), and used both by `NormalCartoucheDrawer` and by the layout. The drawing did not change (checked on the coordinates).
  - `Kerner.shiftTowardsShape` kerns views against a shape, as `shift` does against views. `Layout.kernCartoucheLoops` (called from `visitCartouche`) moves the content towards the start loop, then towards the end loop, down to `cartoucheMargin` + half a line width from the curve, and shortens the cartouche accordingly. The chords can never cross. Drawers needed no change: they only use the size of the view.
  - Layout coordinates are used throughout: the start of the cartouche is always the low end, also in right-to-left text (the drawer swaps the sides on its own).
- **Pitfall: spaces.** `<-d-..->` put the cursor after the final loop: `ViewOutlineExtractor` ignores spaces (right for `%hkern`), so the loop entered the room of the `..` while the content view kept its width. For the cartouche, spaces now count as their box (`spacesCount`, off by default, so `%hkern` is unchanged). An explicit space at the start or the end of a cartouche is therefore respected, which is also the natural way of turning the kerning off on one side only.
- **Turning it off for one cartouche**: option `[kern=no]` after the cartouche (`<-ra->[kern=no]`, `[fill,kern=no]`), as `[fill]`: no new token, it is an attribute of the cartouche, not an item (a `%nokern` would have taken a cursor position and been confused with `%hkern`). Written only when off. `Cartouche.isKernLoops()`, on by default. In the Format menu: *Fit signs into the loops* (since renamed *Fit signs into the ends*, as it also concerns hwt squares), a toggle right after *Fill the tab cell* (`ToggleCartoucheKernAction`); checked = kerning on, a mixed selection becomes "on". To share the code, `CartoucheFillState` became `CartoucheFlagState` and `JMDCEditorWorkflow` has generic `cartoucheFlagAtCaret`/`setCartoucheFlagAtCaret` helpers. Like `fill`, the toggle only reaches cartouches alone in their quadrat; `[kern=no]` can always be typed.
- **JS port** (second phase): `Kerner.shiftTowardsShape`, `spacesCount`, `cartoucheLoopCurve`/`cartoucheLoopOutside` (`render/cartouches.ts`, shared with the drawing), `Layout.kernCartoucheLoops`, the `kern` option in the builder and the writer. 13 cases added to `ParserCases` (loops, `[kern=no]`, spaces, partial cartouches, `fill` with tabs); the fixtures were regenerated and all the layouts match Java, including rtl and columns. There is no switch in the web editor yet: the option can only be written in MdC.
- Tests: `CartoucheKerningLayoutTest`, `CartoucheLoopsTest`, `KernerTest` (shapes, spaces), `MdCModelWriterCartoucheTest`, `JMDCEditorCartoucheFillTest` (kern toggle), and `cartouche-kerning.test.ts` on the JS side. Full Gradle build and JS tests pass.
- **Not tried in the running app** (neither Swing nor the web editor). To check by hand: cursor after `..` in `<-d-..->`; the menu toggle and undo; rtl, columns, `[fill]` with tabs, copy-paste of a `[kern=no]` cartouche. The margin between the curve and the sign (`cartoucheMargin` + half a line) is a guess to be tuned by eye against RES.

## 2026-12-06

- **Fixed the `v.init()` vs `model.initView(this, v)` ordering problem**, noted on 2026/05/16: now that `MDIApplication`/`SDIApplication` are gone (2026-12-06, "only kept OSX-like versions of the application framework"), `AbstractApplication` is the single place managing view creation, so the fix no longer has to account for several `Application` implementations.
  - `View#init()` never did real work: `AbstractView#init()` was empty, and `JSeshView#init()` explicitly deferred everything to `initWithResources()`, called from `JSeshApplicationModel#initView`. The two-step `v.init(); model.initView(this, v);` was therefore dead weight suggesting an initialization the view never actually got from `init()`.
  - Removed `View#init()` entirely (interface, `AbstractView`, `JSeshView`) and the `v.init();` call in `AbstractApplication#add`. There is now exactly one place a view gets initialized: `ApplicationModel#initView(a, v)`, called after `setApplication(this)`. Updated the lifecycle javadoc in `View` and `Application#createView` accordingly.
  - Not tried in the running app; `./gradlew build` passes. All view-creation call sites already went through `Application#createView()` + `Application#add()`, so none needed changes.

## 2026-11-30

- **Simpler user interface.**
  - The inspector is removed: it didn't bring much, it was rather clumsy, and it looked needlessly intimidating. The docked palette, which was one of its tabs, goes with it. The palette is back to its own window only. Mod-Alt-I is free again.
  - Toolbar: Red, Shade, Cartouche, Zone, Right to Left and In Columns are removed. The first four are still in the menus; direction and orientation are in Document Settings ▸ Layout (`ToggleDocumentLayoutAction` is gone). Line alignment and the arrow key controls stay.
  - The *Hieroglyphs* toggle (toolbar and Window menu) is renamed *Palette*.
  - Not tried in the running app.

## 2026-11-29

- **UI redesign proposal**: `00_Documents/documentation/ui-design.md`. The menus were too long and too deep for small laptop screens, and `svg-include` would add five more entries. The proposal covers new menus, an inspector, a context menu, a command finder and merged dialogs, in six phases.
- **Phase 1 done: menu reorganisation** (`JSeshMenuBuilder`, existing actions only). The menu bar is now File, Edit, View, Insert, Format, Group, Window, Help.
  - The old "Text" menu (Group Manipulation) is split between **Insert** (cartouches, zone, lone philological markers), **Format** (red/black, shading, philological markup around the selection, fill the tab cell) and **Group** (grouping, ligatures, Edit Group, zone settings, glossary).
  - The "Sign" menu goes into Format, with its flags and its word/grammar items in two submenus.
  - Edit Mode (renamed *Input Mode*) and Choose Sign from List move to Insert, and Move Cursor Inside Quadrats moves to View.
  - The copy sizes (small/large/wysiwyg) move to the end of *Copy as*, and *Copy as* now comes right after Copy.
  - In File:
    - Document Format gets Set as Model / Use Model preferences;
    - the text-specific signs and the sign ids go into a *Document Resources* submenu;
    - the text library goes into a submenu.
  - Philological markup:
    - the 7 × 3 submenus become Format ▸ Philological Markup (7 entries, around the selection);
    - the lone start and end symbols and the arrows go to Insert ▸ Philological Markers, one level only.
  - Fixed on the way: the double separator in Edit, the leading separator in Insert, and the trailing one in File on macOS (`QenherOSXApplication`).
  - No shortcut changed.
  - Still two levels deep: the cartouche variants, until the inspector exists.
  - New labels in English and French only. In other languages, the new submenus fall back to English.
  - Not tried in the running app.
- **Phase 2 done: merged dialogs.** File is now Import ▸, Export…, Export Again, Quick PDF Export, Document Settings…, Document Resources…, Text Library ▸.
  - *Export…* (`ExportDialogAction`, `ExportFormatChooser`, `ExportFormat`): the user chooses a format from a list, where each format has a line saying what it's good for; then the format's own dialog opens, as before. The folder of Quick PDF Export is shown and changed there.
  - *Export Again* (`ExportAgainAction`): the last format, remembered in the preferences (`lastExportFormat`), and shown in the name of the entry. The options are still asked: exporting without any dialog would mean reworking the five exporter APIs. For the same reason, Quick PDF Export stays as it is.
  - Export as JPEG or PNG leaves the menus, but Mod-Shift-B is now bound on the window (`JSeshApplicationModel#bindShortcutInWindow`).
  - *Document Settings…* (`DocumentSettingsAction`, `DocumentSettingsPresenter`): three tabs, Layout, Pages and Model, built from the two existing presenters (which now expose `getPanel()`). It replaces Document Properties, Pagination, the Document Format submenu, Set as Model and Use Model preferences. "Reset to the Model" only fills the dialog, so nothing changes before Ok or Apply. `JSeshView#setJSeshStyle` fires `DOCUMENT_INFO_PROPERTY`, like the old direction and orientation setters.
  - *Document Resources…* (`DocumentResourcesAction`, `DocumentResourcesDialog`): two tabs, Text-Specific Signs and Sign Ids. The list of the old dialog is now `EmbeddedSignsPanel` (in `jsesh`); `EmbeddedSignsDialog` keeps its API and wraps it. `addTab` is there for the pictures of `svg-include`.
  - The old actions are still in the action maps, out of the menus. To sort out with Find Command (phase 3).
  - Not tried in the running app.
- **Phase 3 done: Find Command and "Where Did My Menu Go?"** (`jsesh.jhotdraw.commands`).
  - *Edit ▸ Find Command…* (Mod-Shift-K): a field and a list. Up/Down, Enter, Escape; the last query comes back, selected.
  - The commands are read from the menu bar of the window (`CommandCollector`), not from the action map. So the paths are the ones the user sees, and a check box item is clicked rather than called. A few actions which left the menus are added under the entry which leads to them (the export formats, the sign ids, Import new Sign...).
  - `MenuHistory` is the old → new table of `ui-design.md` §9. Only the former paths are written (labels `menuHistory.*`); the current places come from the menu bar. Find Command searches them, and *Help ▸ Where Did My Menu Go?* lists them.
  - Matching (`CommandMatcher`): words in any order, no case, no accents; label first, then label and path, then former paths and keywords.
  - Document Properties, Pagination, Set as Model, Use Model preferences and Text-Specific Signs are removed (actions and classes): Document Settings and Document Resources replace them, and their former paths lead there.
  - Tests: `CommandsTest`, on a small menu bar built in the test.
  - Not tried in the running app.
- **Insert ▸ Philological Markers** was too long (19 entries in one column). Now one submenu per kind of markup, with Start and End, then an Arrows submenu: 8 entries, as in JSesh 7. It's a second level of submenus, like the cartouche variants, until the inspector. The labels `insert.philologicalMarkers.start/end` are gone.
- **Phase 4 done: context menu.**
  - `jsesh`: new `ContextMenuProvider`, `JMDCEditor#setContextMenuProvider`, `JMDCEditorWorkflow#hasSignAtCaret`. `MDCEditorMouseAndFocusController` opens the menu on the popup trigger (press on macOS/Linux, release on Windows) when there is a provider; otherwise the right-click extends the selection, as before. Shift-click extends the selection in both cases. Shift-F10 and the context menu key open it at the cursor.
  - A right-click outside the selection moves the cursor first; inside, the selection is kept, so that the commands act on it.
  - `jseshAppli`: `EditorContextMenu`, installed in `JSeshApplicationModel#initView`. Sections: sign, group, zone, clipboard; all are actions of the menu bar.
  - Tests: `JMDCEditorContextMenuTest` (provider returning null, so no screen is needed).
  - Fixed: a right-click inside a selection *in a zone* (or a cartouche) cleared it. The test compared the click with the top-level ends of the selection, which are both the zone's position; it now works in the scope of the selection (`MDCCaret#getScope`, local positions).
- **Phase 5, first version: the inspector** (`InspectorPanel`, View ▸ Inspector, Mod-Alt-I).
  - On the right of the editor, in a split pane (`JSeshViewComponent#setInspector`/`setInspectorVisible`). Hidden at first; the last choice is kept in the preferences for new windows.
  - Sections Sign, Group, Zone (only when they apply), Cartouches and Philological markup (always). Each title folds its section.
  - Every button is an action of the view's action map; the buttons don't take the focus.
  - Zone: `ZoneParametersPanel` gets a `stacked` layout, and is edited in place, with Revert and Apply (`setZoneParametersAtCaret`, undoable).
  - Not yet: the current state on the buttons (todo 00157), changing the type of an existing cartouche, the Line and Picture sections, the palette and glossary tabs.
  - Tests: `InspectorPanelTest`, with the editor's own action map.
  - Not tried in the running app.
- **Phase 6 done: toolbar and docked palette.**
  - `DocumentToolBar`: input modes (follow the editor), grouping, red and shade, cartouche, zone, document direction and orientation (`ToggleDocumentLayoutAction`, new: one click again), zoom, inspector and palette. View ▸ Toolbar (`ToggleToolbarAction`), kept in the preferences.
  - View: Zoom In / Out / Actual Size (`ZoomAction`, Mod-= / Mod-- / Mod-0), Toolbar, Inspector, *Show Marks ▸* (the five marks are now a submenu), Wrap Lines, inner cursor.
  - `PaletteDock`: the palette window's content moves to a *Signs* tab of the active window's inspector (`InspectorContainer`), when Window ▸ Dock the Palette in the Inspector is checked. One palette for the application, as before.
  - Find Command lists the two layout toggles (under Document Settings), and `MenuHistory` has the old View marks.
  - Not done: the overflow button of the toolbar, the glossary tab.
  - Tests: `ToolBarAndDockTest`.
  - Not tried in the running app.
  - Not tried in the running app.
- **Approximate Unicode equivalents.** `A1B` was exported as U+13000 (`A1`). It wasn't a bug in the production of `namemdc.csv`, which agrees with Nederhof's PDF ("JSesh 7.9 to Unicode 18 conversion") for every single sign, but the PDF marks this conversion in green: an approximation. The CSV had lost the colours.
  - New `namemdc-status.csv` (`confirmed`/`approximate`/`composite`/`unknown`), generated from the PDF by `00_Documents/tools/extract_nederhof_status.py` (labels' colours read with `pdftohtml -xml`). 4029 confirmed, 564 approximate, 935 compositions, 6 not in the PDF (treated as approximate).
  - `MdcUnicodeTable` keeps the approximations apart: `getUnicodeFor`/`hasUnicode` use exact equivalents only; `getUnicodeFor(code, true)`, `hasUnicode(code, true)`, `isApproximate(code)`.
  - Compositions are no longer loaded at all. The filter on format controls let 73 sign + variation selector entries through (`D52A`, `A105`, `Z31`...). 41 of them are standardized rotations, and could be generated from `rotation-variants.txt` later.
  - New option `MdCToUnicodeConverter.setIncludeApproximations`, and clipboard preference "Use approximate equivalents..." (off by default), used by the Unicode plain text flavour and by "Copy as Unicode" (through `MDCModelTransferableBroker.isUnicodeApproximationsWanted()`).
  - The Unicode catalogue shows the approximations in green.

## 2026-11-24

- **Unicode export updated to Unicode 17** (`MdCToUnicodeConverter` with format controls): `%insert` (container, control, inserted sign, whatever the reading order), `##` as overlay (`OVERLAY MIDDLE`), mirror, rotation (variation sequences), sign and quadrat shading (damage modifiers), minimal segments by control precedence. New: `UnicodeHieroglyphControls`, `UnikemetData`, `UnicodeFormatRenderer`; data extracted from the UCD by `00_Documents/tools/extract_unikemet.py`.
- **Overlay order.** UAX #57 rev. 7 says overlaid signs follow `kEH_Cat`, but Unikemet 17's own `kEH_AltSeq` breaks the rule 10 times out of 30, and so does `namemdc.csv` (219 of 312). The converter keeps the graphical order (last sign on top, as in MdC `##`) and no longer uses `kEH_Cat` at all. To be reconsidered when `%overlay` is added.
- Not done: cartouches/enclosures (U+1343C-1343F), blanks and lost signs, `kEH_AltSeq` equivalences, the Unicode 16 signs made of controls in `namemdc.csv` (still ignored by `MdcUnicodeTable`).

## 2026-11-10

- replaced the single option for scaling in quadrat by two options.

- **Retrograde writing** (new layout setting `retrograde`: document, or zone with `yes`/`no`/inherit; default no).

  - All the signs are mirrored, as if they carried `\`, **and so is the content of every quadrat** (`A1*B1` is drawn `B1*A1`). The order of the quadrats along the line is unchanged: it still follows `dir`, which is independent. A `\` in a retrograde text mirrors the sign back.
  - `LayoutOptions` gets a `retrograde` flag and `quadratDirection()` (the text direction, reversed when retrograde). `Layout.commonLayoutHook` gives the *quadrat direction* to the views whose model element says `followsQuadratDirection()` (new `ModelElement` predicate, true by default), while zones and their content, tabs, rules, running annotations and breaks override it to false and keep the text direction. The kerner and `InsertionRanker` use the quadrat direction too.
    - The predicate replaced a list of `instanceof` (a variable called `structural`) in `Layout` and in the JS port. Names discussed: "content direction" and "text direction" were not clear enough, and "local direction" clashes with the direction of a zone (`%zone[dir=rl]`), which is a text direction.
  - New `LayoutSetting.RETROGRADE` (`LayoutSettingsApplier` updated), with labels in `labels.properties` / `labels_fr.properties`. New test `RetrogradeLayoutTest`.
  - `jsesh-js`: same option (`layout-settings.ts`, `style.ts` with `quadratDirection`, `model.ts` with `followsQuadratDirection()`, `layout.ts`); two new layout variants (`retrograde`, `retrogradeRtl`) and two parser cases (`%zone[retrograde=yes](...)`, `%zone[retrograde=no](...)`) added to the fixtures export.
  - Glossary: new entry "Retrograde writing".


## 2026-11-09

- renamed HieroglyphPictureBuilder to HieroglyphIconBuilder

**The rendering pipeline now uses `double`** (it was half `float`, half `double`, with about a hundred narrowing casts).

- Converted: `ViewBox`/`MDCView`, `GeometrySpecification`, `PageSpecification`, `StandardPageSize`, `Layout` and the other layouts, `JSeshRenderContext`, the cartouche and symbol drawers (`Path2D.Double` instead of `GeneralPath`), `DefaultElementDrawer`, the export drawers. `Float.NaN` sentinels became `Double.NaN`; `Hieroglyph.getFLoatScale()` is now `getScaleFactor()`.
- Still `float`, on purpose: the glyph outlines (`SVGSignSource`, `BzrDefaultFontBuilder`, `TmlSignsImporter`, `ShapeChar`, stored in `GeneralPath`), and the `float`-only APIs at the output boundary (`BasicStroke`, `Graphics2D.drawString`, `Font.deriveFont`, `TextLayout`, iText). JVectClipboard needed no change.
- The persistence workarounds for float noise (`Float.toString` in `DocumentPreferencesStyleConverter` and `LayoutSettingsApplier`) are gone. The rounding of page sizes (595.28) and of header values stays, for readability.
- `jsesh-js`: all the `Math.fround` calls are removed; fixtures re-exported. Java and JS still differ by about 1e-5 on view sizes, mainly because the exported glyph data is rounded (3 decimals for outlines, 4 for sizes; the Java glyphs being `float` plays a smaller part): `compareViews` keeps its 1e-3 relative tolerance.
- Old documents may be laid out with very slight differences (line breaks at the limit, kerning); this is accepted.
- Clean-up: `ShapeChar` no longer narrows its (`double`) outline to `float` (`clone`, `getSignArea`, `fixShape`, `writeSVGPath`; `DoubleFormatter.outputNumbers` takes `double[]`); `f` suffixes removed from literals given to `double` parameters (`PDFExporter`, `SelectionExporter`, `LineAccumulator`, `PositionLocator`); dead `case Float` removed from the JS export `Json`. The glyph outlines kept by `ShapeChar` were already `Path2D.Double` (`fixShape` transforms them): measured 34 MB for all 6961 signs, so converting the loaders (`SVGSignSource`, `BzrDefaultFontBuilder`, `TmlSignsImporter`) would cost no retained memory; left as is, they only parse the source files.
- Not tried in the running app.

## 2026-11-06

**Dynamic tabs, step 1: syntax and model** (todo 0131, moved to `02_important`; the spec was reviewed and rewritten).

- New `%tab[n=K,align=A]` (`AstTab`, `jsesh.model.Tab`): `n` is an absolute tab stop index (no `skip`), `align` the alignment of the cell *before* the tab; the last cell takes the alignment of the line. New `%zone[tabgap=N]` (`ZoneParameters.tabGap`; kept, but not editable yet, in the zone dialog).
- The Winglyph `?N` is renamed `AbsoluteTab` (`AstAbsoluteTab`, token `ABSOLUTE_TAB`), in Java and in `jsesh-js`; fixtures re-exported. `AbsoluteTab` now compares its position in `equalsIgnoreId`.
- `%tab` is not laid out yet, and the JS port doesn't read it yet.
- Step 4, editor: View > Show Tabs (blue marks with the stop index), Text > Tabs (insert with `shortcut alt T`; move to the next or previous stop, menus only). `jsesh.model.TabLine` resolves stop indexes (shared rule `Tab.resolveIndex`, also used by the layout) and moves tabs.
- Step 2, Java layout: `TabLayout` computes the stops and places the cells as blocks, at the end of `LineLayout`/`ColumnLayout`, before line alignment (which leaves tabbed lines alone). Empty cells don't push stops. A `?N` after a `%tab` is ignored. Mirrored in `jsesh-js` (see step 3).
- Decisions: tabs are active in zones only; in a soft-wrapped line, only the tabs before the first wrap count, wraps being computed on natural widths (overflow accepted).
- Step 3, `jsesh-js`: `%tab` is now parsed, modelled (`Tab`, `ZoneParameters.tabGap`), written back, and laid out (`TabLayout`, in `layout.ts`, same algorithm as Java, lines and columns). Fixtures: 18 new `ParserCases` (alignments, `n=`, `tabgap`, columns, rtl, wrap, `?N` after a tab, text cells), all view trees identical to Java. The "show tabs" marks are an editor feature: not drawn by the JS SVG output.

**Line and column alignment** (todo 0155, closed).

- Each line or column has its own alignment, *start*, *end*, *center* or *justify*, written as `align=` on the line break (`-![align=center]`, `-!![align=...]`). It replaces the global `LayoutOptions.justified`, which is gone. Model: `LineEnd`, `LineAlignment`; layout in `LineLayout`/`ColumnLayout` (Java and `jsesh-js`), with fixtures.
- Editor: toolbar combobox (label "Line" or "Column", icons depending on direction and orientation), "mixed" state for a multi-line selection, one undo step. "Wrap to component width" ignores the alignment of lines, but not of columns.
- The last part of a soft-wrapped justified line always stays at the start, whatever its length.
- Decisions: no Format menu and no shortcuts (the toolbar is enough); no `%zone[align=...]` (selecting lines and choosing an alignment is enough); web editor UI postponed (0158); MVC for the widget not wanted for now (0157). Tab stops, zone `fill` and sizes imposed by the parent remain separate mechanisms.

## 2026-10-30

Mostly a cleaning day, plus several small user-facing todos. Closed todos are in `00_Documents/tracking/DONE`.

Editor and application:

- **Home and End** move the cursor to the start and end of the current line (todo 0120, issue #71).
- **Warning when typing Manuel de Codage** in the MdC field: a red message in the message bar of the window, pointing to the tutorial (todo 0110, issue #57). New Help > Tutorials action (`JSeshTutorialsAction`).
- **Unicode copy can be the default** clipboard format, selectable in the clipboard preferences (todo 0121, issue #72).
- **Keyboard shortcuts changed**: the insertion command (the "modern ligature") is now Cmd-L, the old ligature is Cmd-Alt-L, and "insert next line number" is Cmd-Shift-L.
- **Menus**: the old ligature operators moved to a "legacy ligatures" submenu of the Text menu, and the zone actions are in a Text > Zone submenu (insert a zone with options, unwrap, edit settings). View > Show Zone Limits. Menu labels updated in all languages.
- **"Move cursor inside quadrats" is no longer saved** in the preferences (it was remembered since 2026-10-19): each editor starts in top-level mode.
- "directory" became "folder" in all user-visible labels (todo 0041). Users see folders, developers see directories.
- Opening a recent file which no longer exists no longer opens an empty window that fought with the error sheet for the focus (`OpenRecentFileAction`). Also, the jhotdrawfw dialogs printed "null" in their message with FlatLaf (`OptionPane.css` was not defined); it is now set to an empty string in `JSeshStartup`.

Fixes:

- **Next line number** (`InsertNextLineNumberAction`) did not find the previous number when the text was in columns (and in zones, which hold their own lines). `HieroglyphicText` now searches backwards in document order and enters zones: first the earlier line numbers of the zone containing the cursor, then those before the zone, including those of previous zones. `HieroglyphicTextPositionTest` covers it.
- **Serialization of zones** caused stack overflows. The parent and sibling links of `EmbeddedModelElement` were serialized, which recursed once per sibling (and dragged the whole document along with any subtree). They are now `transient` and `ModelElement.readObject` rebuilds them. `ZoneSerializationTest` covers it.
- `` ` `` (backquote) is read as the sign `Ff1`.
- Superscript text (`|...`): a backslash always escapes the next character, so `|a\\-` is the superscript `a\`. Fixed in the Java lexer and the TypeScript one, with writer tests.
- `\R-10` (old rotation scheme with a negative angle) is checked and covered by `MDCParserOldRotationTest` (todo 0124). `ModifiersListTest` was added (210 lines), and the javadoc of the flag setter fixed.
- Some test texts renamed (the `Stela Louvre C…` files now have a space before the number), and `A_demonstration_of_the_mdc.gly` revised.

Cleanups:

- **Shared vocabulary** (todo 0127): the new package `jsesh.sharedvocabulary` holds the constants which were duplicated in the parser and the model: `InsertionDirection`, `KerningAxis`, `CartouchePart`, `CartoucheType` and `WordEnding`. Cartouche types `HOUT` and `HWT` are unified as `HWT`. Left alone: `ToggleType` and `SignSubType`/`SymbolCodes`, whose representations really differ. This could be a follow-up.
- **Parser and lexer cleanup** (todo 0137): constructs which were never supported are gone: `Tabbing`, `TabbingClear` (and their AST, tokens and writer code), `TabbingJustification`, `WordEndingCode`, the old `@clear`. About 500 lines less. The tests and the JS export cases were adapted.
- **`ViewDrawer` is no longer a field of `JMDCEditor`/`JMDCField`**; it is created when needed (todo 0048).
- The notion of **view depth** was removed from the layout (`Layout`, `ViewBuilder`, and `layout.ts`). It meant how deeply a view was embedded, not a z-order, and nothing needed it any more.
- The **scale** of `JSeshTechRenderContext` is documented (todo 0045).

Zones and the JS port:

- The JS port now has zones (`Zone`, `ZoneContent`, `ZoneParameters`, layout, SVG drawing, writer), the `target` option of `%insert`, and the "no crossing" rule for insertions (see 2026-10-29). The fixtures and tests were extended (`wrap.test.ts`, `insert.test.ts`, `writer.test.ts`).
- Text > Zone > Unwrap Zone (details at the end of the file).
- A new reference document, `00_Documents/documentation/manuel-de-codage.md` (about 980 lines), describes the Manuel de Codage as JSesh reads and writes it in version 9, including `%zone`, `%insert` and the kerning operators.
- Version bumped to `9.0.0-SNAPSHOT`.

## 2026-10-29

- **`%insert` gets a `target` option**: `%insert[dir=bs,target=2](B,A)` says that the *second* argument is the target. Arguments can now be written in reading order, whatever the target (todo 0151). `target=1` is the default and is not written back. `dir`, `dw` and `dh` always apply to the target. Values are numbers because `left`/`right` and `before`/`after` depend on the writing direction. Done in the parser, `Insert`, `MdCModelWriter`, layout, the editor actions, and the JS port.
- **Insertions no longer cross the target** (todo 0150). For an insertion from a side (`t`, `b`, `s`, `e`), once the inserted element touches the target, the positions further from the edge are not tried at this scale. Before, the group could pass through the target and land in free space behind it. Done in `InsertionFitter` and in the JS port, with tests.
- Zones accept `quadratwidth` and `quadratheight`: the maximum size of the quadrats of the zone (for columns, the width of the columns). To be continued.
- Several todos were reorganised in `tracking`: the new ones for zones and the JS port are in `00_wip`, some moved between "easy", "important" and "longterm".

## 2026-10-28

Zones (`%zone[options](content)`), first implementation, in Java:

- New model classes `Zone`, `ZoneContent` (an editing scope) and `ZoneParameters` (a record; all settings optional and inherited: layout, direction, width, height, line and column skip, separator, quadrat size, frame). Lengths are in percent of the height of a quadrat, as for `%insert`. The old `ZoneStart` is removed, and `jsesh.render.layout.Zone` was renamed `LineAccumulator` to free the name.
- Layout: the content of a zone is laid out with its own render context (`Layout.zoneRenderContext`), saved and restored around it. A zone with a width wraps its lines at that width.
- Editor: navigation inside zones (up and down follow the zone's lines, arrows follow the screen at the border of a zone with another direction), selection, wrapping a selection in a zone, editing the settings of the enclosing zone, typing and clicking inside zones. First Text menu entries for zones (badly placed at first).
- Fixes of the day: copy of a zone, default values of the line and column separators, line and column separators, clicks in columns, and the loop of the cartouche drawing.

Since the last release:

- operators for insertion (RES-like), kerning (still RES-like). **Important note**: the original name of the operators used '@' as prefix (e.g. `@insert`), but `@` is supposed to be usable for names of user-specific glyphs (we don't use it, but it's in the *Manuel*). Hence, we finaly use `%` as prefix.
  
  Note that there might be a problem with `%` too. It's used in the *Manuel* after end-of-line, to indicate inter-line spacing. In theory, we might have a text with: `-!=400%A1`, with A1 being the first sign of the next line. However, this is dealt with in the lexical analyser. The whole sequence `!=400%` is seen as a single token.
- line wrapping
- Javascript port of JSesh

## 2026-10-19

Cursor and editing *inside* quadrats, cartouches and sub-quadrats (todo 0072; the design notes are at the end of
this file: "MDCPosition is now a path" and the sections after it).

- `MDCPosition` is now a path (a list of ints: child indices down the model tree, then a gap index), built with
  `MDCPosition.of(1,0,1)`; `new MDCPosition(int)` still gives a top-level position. Added `MDCRange`. Nested
  positions are not yet accepted by copy/removal/range export (`getIndex()` throws).
- Caret granularity: `CaretGranularity.QUADRAT` (default) / `INNER`, toggled by the "Move Cursor Inside Quadrats"
  action (Edit menu, remembered in preferences). Navigation is computed by the new `PositionNavigator`. It enters
  quadrats, cartouches, sub-quadrats, complex ligatures and absolute groups. Pending change in the working copy: the
  shortcut moves from `shortcut shift Q` to `shortcut shift A` (`labels.properties`, French line removed).
- Cursor drawing moved out of `ViewDrawer` into `CursorLocator` (geometry from the view tree, unit-tested without
  `Graphics2D`) and `CursorPainter`. Top-level rendering checked pixel-identical on 156 variants. The cursor is a
  single line between two quadrats, and is also drawn in absolute groups.
- Editing inside quadrats (`InnerEdit`, works on a copy of the top item, then replaces it): typing, Backspace and a
  new forward Delete act at the exact position. `ComplexLigature` and `AbsoluteGroup` containers are not editable yet.
- Editing scopes: `ItemSequence`, `TextScope`, scoped `InsertCommand`/`RemoveCommand`; `MDCMark` follows nested
  edits (undo/redo keeps the caret in the cartouche); `jsesh.document.EditingScope` lets `JMDCEditorWorkflow` work
  in a cartouche as in a whole text (grouping, paste, glossary, modifiers...). Up/Down, Select All and the MdC line
  field stay top-level.
- Selections inside cartouches are drawn precisely (`SelectionLocator`). Known limit: the "same row" merge ignores
  the text orientation (matters for future multi-line zones).
- Parser: zones are parsed (`AstZone` replaces `AstZoneStart`), sealed interfaces `AstTopItem`/`AstBasicItem` (an
  `AstTopItemList` is now a list of `AstTopItem`), `AstOptionValue` introduced. Actual zones in the model are still
  to be done.
- `JSeshMenuBuilder`: "Add to glossary" added to the Text menu; some reformatting. `gradle.properties` is at
  version 8.1 (uncommitted).

## 2026-10-18

- Small fixes before release: workflow renamed `release.yml`, README and `CITATION.cff` updated, new notes
  `property-naming.md` and `undo_redo_swing.md`, demo text `A_demonstration_of_the_mdc.gly` revised, new sign
  icons for `signInfoAppli` packaging (replacing the duck), version 8.0.8.

## 2026-10-02

- `PortableToolKit` (qenherkhopeshefUtils) is now used wherever `Toolkit.getDefaultToolkit()` was (importers, palette,
  splash screens, key utils, `BundledActionFiller`), so JSesh can be tested headless. The `jsesh` tests run with
  `java.awt.headless=true`, and `JMDCEditorHeadlessTest` checks that `JMDCEditor` can be created.

## 2026-09-29

- `TopItemList` renamed `HieroglyphicText` (it *is* the text: the root of the model tree). `HieroglyphicTextModel`
  keeps its name: it's the editable (undo, events) model of that text, in the Swing sense of `…Model`. Reusing
  `HieroglyphicTextModel` for the text was considered and rejected: the old name would have silently changed meaning
  in every older note. The AST keeps `AstTopItemList` (it names the grammar rule).
- breaking change for embedders: `TopItemList` → `HieroglyphicText`; `ModelElementVisitor.visitTopItemList` →
  `visitHieroglyphicText`; `HieroglyphicTextModel.getModel()` → `getHieroglyphicText()`;
  `get/set/readTopItemList` → `get/set/readHieroglyphicText` (on `MDCDocument`, `HieroglyphicTextModel`...);
  `getTopItemListBetween` → `getTopItemsBetween`.
- `MDCPosition` is now a plain immutable value (an index, `equals`/`hashCode`), with no reference to its text (todo
  0086). Operations which need the text moved to `HieroglyphicText` and take the position as argument:
  `getPositionAt(int)` (clamped to the text's bounds), `getLastPosition()`, `getNextPosition(pos, delta)`,
  `getElementAfter/Before(pos)`, `hasNext(pos)`, `getLineFirstPosition/getLineLastPosition(pos)`,
  `getUpPosition/getDownPosition(pos)`. `MDCMark` keeps the reference to its text itself.
  Breaking change for embedders: navigation from a position now goes through the text (or an `MDCMark`).
- `MDCPosition` replaces `int` wherever an int meant a text position (todo 0086; the todo now lists the ints which
  stay: factories, offsets, element indexes, and code working on any `ModelElement`). Breaking changes:
  `HieroglyphicText.getTopItemsBetween/removeTopItems/addAllAt/addTopItemAt/shade/setRed/getOriginalDocumentCoordinates`
  take positions, `getLine/PageLimitsAround(pos)` return `List<MDCPosition>`; `HieroglyphicTextModel.insertMDCText`
  and `replaceWithMDCText` take positions, and its `int` overloads of `insertElementAt`/`getTopItemsBetween` are gone;
  `MDCCaret.getMin/getMax/moveInsertTo/setMarkAt/advanceInsertBy` → `getMinPosition/getMaxPosition/setInsertPosition/
  setMarkPosition/moveInsertBy`; `MDCMark.getIndex()` → `getPosition()`; `MdCModelWriter.toMdC/write` ranges take
  positions; `JMDCEditor.getInsertPositiont()` → `getInsertPosition()` (and `setInsertPosition(MDCPosition)`);
  `CorpusSearchHit.getPosition()` returns an `MDCPosition`.
- parser: `MDCParserAstGenerator` merged into `MDCParser`, which now returns the `AstDocument` itself (breaking change
  for embedders who used `MDCParserAstGenerator`). The lexer's symbol types (`MdcSymbol`, `MdcSymbolCode`,
  `ToggleType`, `PhilologyKind`, `SignSubType`...) moved to `jsesh.parser.lexer.symbols`. CeCILL-C headers added.
- `@quadrat`: the options now come before the group: `@quadrat(x)[foo]` → `@quadrat[foo](x)`.
- build: VS Code complained about the missing `build/classes/java/main` of `jseshGlyphs` (no Java sources), which is
  now created. `signInfoAppli` gets a native installer (jpackage, `JSeshSignInfo`), with its icons and packaging files.

## 2026-09-26

- `AlphabeticText` replaced by `AlphabeticCharacter`: one model element per character, so the caret can go inside
  alphabetic text and it can be edited in the main window. `^x` (uppercase transliteration) is *one* character.
  The script is now an enum, `ScriptCode` (`ScriptCodes` is gone; it had `CYRILLIC == COPTIC == 'c'`). Unknown
  script letters (`+f...`) are kept for round-trip, and displayed in latin.
- `++...+s` comments are now `MdcComment`s (not displayed, but kept when saving).
- rendering: each character has its own view, but runs of characters are measured together, with kerning
  (`TextRun`), and placed as a block. In right-to-left documents, latin text still reads left to right; in columns,
  a run stays on one line. `Zone` justification moves runs rigidly.
- `MdCModelWriter` gathers characters back into `+x...+s` blocks. It now also escapes backslashes (the old
  `replaceAll("\\\\", "\\\\")` was a no-op).
- editor: `InputMode` enum instead of the `char` mode, shown in the bottom bar. The mode follows the caret when it
  moves (after a word → its script; after hieroglyphs → hieroglyphs). Alt+arrows (mac) / Ctrl+arrows move by
  word. Typed text is undone word by word (`MDCCommand.absorb`). Pasted plain text uses the current script.
- small bugs fixed on the way: `TopItemState.equals` assigned instead of comparing; `VerticalGrouper` never added
  the box built for text; `BundledActionFiller` ignored `[mac]` accelerators not starting with `shortcut`.
- the baseline of alphabetic text is now a style parameter, `GeometrySpecification.alphabeticTextBaseline`: height
  above the quadrats' bottom line, in points (saved as `JSesh_alphabetic_text_baseline`, editable in the drawing
  preferences). Default 4pt, to be tuned (see todo 0125).
- breaking change for embedders: `ModelElementVisitor.visitAlphabeticText` → `visitAlphabeticCharacter` +
  `visitComment`; `FontSpecification.getFont(char)` → `getFont(ScriptCode)`.
- cartouches: the `int` codes became enums in `jsesh.model.constants`: `CartoucheType` (`CARTOUCHE`, `SEREKH`, `HWT`,
  `CASTLE`, `CIRCULAR_ENCLOSURE`, keyed by their MdC letter) and `CartouchePart` (`NONE`...`THIRD`, keyed by the MdC
  digit), with twins in `jsesh.parser.ast`. The list-like AST nodes (`AstHBox`, `AstLigature`, `AstTopItemList`...)
  are now records. Breaking change for embedders: `Cartouche`'s constructor and `get/setType`,
  `get/setStartPart`, `get/setEndPart` use the enums.
- i18n: `BundledActionFiller` extends yesterday's lowerCamelCase suffixes to its own properties (`.preconditions`,
  `.tearOff`, `.groupProperty`, `.booleanProperty`, `.argument`, `.isLabelled`, `.proxyMethod`, `.numberOfColumns`);
  the PascalCase ones still work. The leftover `jsesh/jhotdraw/labels_es.properties` in `jseshAppli` was removed.
- ecdotic marks moved into submenus, to declutter the interface.
- new version of jvectclipboard (8.1.2): fixes a rounding bug in EMF output.
- GitHub workflow updated.

## 2026-09-25

- `JSimplePalette` (which is not a simple palette at all) renamed `JHieroglyphicPalette` (todo 0005). Breaking change
  for embedders; `PalettePresenter.getSimplePalette()` keeps its name, but returns a `JHieroglyphicPalette`.
- issue #41 (an uppercase transliteration letter typed at the start of a text got its `^` after it) was fixed on the
  24th; today, the rather ugly fix in `JMDCEditorWorkflow` was cleaned up.
- new tests for the lexer (`MdcLexerTest`) and the parser (`MDCParserParserTest`).
- action property names: `BundledActionFiller` (`qenherkhopeshefUtils`) now reads the lowerCamelCase suffixes of
  JHotDraw's `ResourceBundleUtil` (`.text`, `.toolTipText`, `.accelerator`, `.mnemonic`, `.icon`), and prefers them to
  the PascalCase ones (`.Name`, `.ShortDescription`, `.AcceleratorKey`...), which still work (todo 0087). New helper:
  `AppDefaults.firstDefinedKey`.
- `edit.copyAsBitmap` had two different labels (`.text`: "Copy as Low-resolution picture"; `.Name`: "Copy as JPEG or
  PNG"). Only `.text` remains, now "Copy as JPEG or PNG", in all languages.

## 2026-09-24

- continued work on lexer/parser. Now cleaning up.
- slowly converting javadoc comments to [Markdown](https://docs.oracle.com/en/java/javase/25/javadoc/using-markdown-documentation-comments.html#GUID-0E4D6135-AAE9-4641-8427-CEE7F65E4F6E)
- removed the `jsesh.parser -> jsesh.model` dependency. `MDCParserModelGenerator` and `AstModelBuilder` moved to a new
  `jsesh.mdcreader` package (not `jsesh.io`: `io -> document` already exists, and `HieroglyphicTextModel` needs the
  generator, so that would have created a cycle). The AST now uses the lexer's enums (`SignSubType`, `PhilologyKind`,
  lexer `ToggleType`, new `WordEnding`) instead of model constants, so no shared "constants" package was needed.
  Breaking change for embedders: `MDCParserModelGenerator` changed package.

## 2026-09-23

Both very practical and terrifying. Claude has built just the lexer system I wanted it to create, and a handmade parser. I ensured both system gave the same result on the existing files.

I still need to integrate the new lexer...

It has generated a very nice test suite in `JseshTextsParsingTest`, which produces a test for each text in the repository.


## 2026-09-16

- developping the circular enclosure `<G-n-h-r:y-n:xAst->`
  - an actual example from Karnak (I guess dated from Tuthmosis III) is a bit too complex, with a wavy line ;
  - an example from Kom Ombo, featuring Kheta (!) is much simpler, with square bastions, but I'd rather have something more New Kingdom ;
  - the rendering by Lepsius (Denkmäler, III Bl. 87) from Soleb gives a good compromise.

## 2026-08-23

- la base de textes est maintenant intégrée à JSesh, et exportée à la demande dans un dossier choisi par l'utilisateur.

## 2026-08-21

- work on programmer documentation;
- renamed `DirectoryHolder` into `DirectoryReference` to be consistent with `StyleReference`. added `get/set` to accessors for clarity.
- added copyright to linux distribution.

## 2026-08-20

- fixed a number of problems with Linux and Windows distributions ;
- fixed problems with FlatLaF

### 2026-07-27

- worked on the jseshDemos archive. It shows some points which can be improved in the current API. 
  - [x] improved `MDCDrawingFacade`
  - [x] add a constructor to `DirectoryHieroglyphShapeRepository` which takes a `File` as argument. write a full documentation.
  - [x] improve `HieroglyphResourcesBuilder` to ease the creation of shape repositories without having to create them directly.
  - [ ] fix bug found with the glossary.

### 2026-07-26

- reorganised the `00_Documents` folder
- moved all *todos* to `00_Documents/TODO`

### 2026-07-25

- added supplementary material to `jpackage` generated distributions (mac version)
- moved the code from `jsesh-appli-installer` to `jsesh-installer`

### 2026-07-23

- [x] fix error for SVG output of rotated brackets. The bug: the text `[[\R90:a:]]\R90` is not correctly exported to SVG when the text orientation is right-to-left. The bracket disappear. For left-to-right text, the export is fine. The problem occurs only with ecdotic marks.
  - for PDF export, there is a problem in "normal" pdf export, but otherwize it works fine.
  - EMF export works correctly
  - **TODO**
    - [x] understand why we have the problem with SVG and not with EMF (for instance) ;
    - [x] fix it. We had the problem with rotated signs, but not with non rotated ones, because the non rotated used `fill` and not `draw`.
  
  Explanation:

  There are two problems: the code used is not the same when the sign is modified by a transform and when it is not. Untransformed signs were drawn with `fill`, while transformed signs were drawn with `draw`. The problem is that there is a bug with `draw` in the svg export. Using `fill` for both cases solves the problem.

  However, there is still a problem with `draw`, which is a bug in `jvectclipboard`. The reason for the bug is that the computation of the stroke width makes it *negative* in some cases, and then zero.

  Compare the l2r and r2l export of the bracket in this case (using draw):

  ~~~xml
  <?xml version='1.0' encoding='UTF-8'?><svg xmlns='http://www.w3.org/2000/svg' width='8.0' height='18.0' version='1.1' >
    <path d='M 2.625 0.375 L 0.375 0.375 L 0.375 17.625 L 2.625 17.625 ' style='fill:none;stroke:#000000;stroke-width:1' />
    <path d='M 5.375 0.375 L 7.625 0.375 L 7.625 17.625 L 5.375 17.625 ' style='fill:none;stroke:#000000;stroke-width:1' />
  </svg>
  ~~~

  vs. r2l (stroke width is 0 !).

  ~~~xml
  <?xml version='1.0' encoding='UTF-8'?><svg xmlns='http://www.w3.org/2000/svg' width='8.0' height='18.0' version='1.1' >
    <path d='M 5.375 0.375 L 7.625 0.375 L 7.625 17.625 L 5.375 17.625 ' style='fill:none;stroke:#000000;stroke-width:0' />
    <path d='M 2.625 0.375 L 0.375 0.375 L 0.375 17.625 L 2.625 17.625 ' style='fill:none;stroke:#000000;stroke-width:0' />
  </svg>
  ~~~

  **Fixed code works both with fill and draw**. We have decided to keep using **fill** to ease SVG manipulation, but **draw** would have its own advantages; it gives simpler svg code.

### 2026-07-21

- [x] move the resources used by the `ManuelDeCodage` class in the corresponding package.
- [x] remove link to ui in `jsesh.glyphs.signsource.UserSignWriter` javadoc.

### 2026-07-20


- [x] remove cycles (except those related with the parser)
  - Introduce sub-packages for glyphs:
    - shape
    - fonts
    - signdata
  - [x] remove dependency on `TopItemList` from `Possibility` (cleans up dependencies a lot)
  - [ ] move `HieroglyphDatabaseFactory` to `jsesh.default` ;
  - [x] introduce a top-level `signcode` package (or `coremdc`)
  - [x] glyphs should have sub-packages shape, fonts, signdata

glyphs has currently three internal cycles:

| cycle              | cause                                                                     |
| ------------------ | ------------------------------------------------------------------------- |
| data ↔ io          | only HieroglyphDatabaseFactory imports io                                 |
| data ↔ fonts       | HieroglyphShapeRepository needs the small HieroglyphCodesSource interface |
| fonts ↔ signsource | ExternalSignImporterModel needs HieroglyphShapeRepository to size A1      |


### 2026-07-19

- still trying to clean up packages dependencies in module jsesh. Lots of semi-automatic reorganisation. Will now:
  - [x] move back jsesh.ui.defaults to jsesh.defaults : it's not ui ;
  - [x] move glossary package
  - [ ] perhaps introduce an interface for `PossibilityRepository` 

### 2026-07-18

LLM-assisted reorganisation of packages in the `jsesh` module, documented in [[package_refactoring]].

### 2026-07-15

### Arabic localization

> **almost done**

I have integrated the localisation proposed by our colleague Hany ZARIF. However, some part of it don't work very well with the Swing library, especially changing the whole application layout from left-to-right to right-to-left.

Plan:

1. [x] allow changes in the JSesh local from **user choice** (e.g. in preferences); we might survive if it requires a restart of the application;
2. [x] integrate arabic localization in the application
   1. [x] add arabic localization files from the localization branch;
   2. [x] change the occurrences of text which did not render correctly in right-to-left orientation (e.g. in the search window);


- [x] For correct arabic localization, we need rtol support for components layout;
  - look at [Swing on steroids](https://www.javacodegeeks.com/2025/05/swing-on-steroids-modernizing-java-desktop-apps-with-flatlaf-and-jreleaser.html)

- I don't remember when I introduced the following: the `jseshLabels` module now has a `update-labels` target which will automatically update the localized files by adding missing entries (it won't translate them, of course, but it will copy the english text, plus a warning comment asking for translation).

### 2026-07-13

- possible syntax error problem in MdC. Some texts produced by the ramses corpus contains strings such as `S38\\R`

### 2026-07-12

- [x] fixed bug in method `HieroglyphResourcesBuilder.buildFull(...)`
- [x] fix memory leak due to listeners when building the fonts for the search engine (the problem lies in `WildcardFont.addToFont(...)`, and somehow in the logic of `CompositeHieroglyphShapeRepository`, which has no method to release the listeners it holds.
- [x] TODO : while testing the search function, it occurred to us that some searched texts had "syntax error" (MdC syntax errors, not Egyptian Grammar ones!). We should write a small utility to find them easily and see whence the problem comes.

### 2026-07-10

- decide how we save the preferences about external hieroglyphic font source. It used to be done **twice**, which was not a good idea. (done).
- This being said, if we don't use JSesh defaults, but need the user folder, separate code for saving/loading it from preferences should be written.
- [x] Tests
  - [x] check that changing the hieroglyph font source works
  - [x] check that sign import works
  - [x] check that search works (with the extra codes and signs) **BUG/FIXED** (the `list.txt` was using the old format).
  - [x] ensure that the sofware can run if the user fonts points to a non-existing folder or to a file.

### 2026-07-09

- modified sign import and its relationship with `HieroglyphShapeRepository`. Now, `DirectoryHieroglyphShapeRepository` uses an observable reference to a folder, called `DirectoryHolder`. Thus, one can modify the `DirectoryHieroglyphShapeRepository` without touching it directly, just by acting on the `DirectoryHolder`. It separates nicely the responsabilities. We don't need specific modifications of `HieroglyphShapeRepository` anymore. 
- the modification of the default user defined `DirectoryHieroglyphShapeRepository` is managed by `UserFontDirectoryManager`.

- **TODO** : rename `Constants` to `HieroglyphFontConstants` ;
- still pending: where to use `CanonicalCode`;
- work on resources factories: how can be get the `HieroglyphShapeRepository` and other resources in a **simple** way, while keeping the ability to add new sources of glyphs if we want to.

### 2026-07-03

- [x] temporary fix: canonical Gardiner codes with a "H" ending should be normalized with a "h" ending. e.g. A23H should be normalized A23h. **Wrote test for this.**

- [x] add use of `jpackage` (through the `org.beryx.runtime` plugin) to produce the JSesh distribution. As a side note, it will be difficult to incorporate the text library in all distributions. We might consider providing a way to **download it from JSesh** itself.

- [ ] consider whether or not we replace strings by `CanonicalCode` in search engine.
- [ ] decide if `HieroglyphCodesSource.getCodes()`returns strings or canonical codes.
- [ ] todo: check that _BOLD signs can be used.
- [ ] look closely at the responsabilities of `ManuelDeCodage` and `GardinerCode`.
- [x] checked jpackage on windows (we still need to add a few things though)

- [x] solve the problem of signs canonization.
  - instead of Strings as codes, the `HieroglyphShapeRepository` we use a specific class, `CanonicalCode`. It's in fact an interface hiding a record.

### 2026-07-02

- lost lots of time because of [this bug](https://bugs.openjdk.org/browse/JDK-8372753).
  - file associations don't seem to work on Mac (with my current environment)
    - I had to provide my own `Info.plist`
    - and to add code to copy the needed resources in the JSesh.app folder.
- work on jpackage
  - [x] check that the binary is able to handle very large files ;
  - [x] add auto-open for mac 
- [ ] maybe try to package more than one laucher.
- [ ] do the same for SignInfo editor.

### 2026-07-01

- [x] first generation of binary through jpackage for JSesh.

 
### 2026-06-27

- [x] **Renamed `HieroglyphDatabaseInterface` → `HieroglyphDatabase`** and `SimpleHieroglyphDatabase` → `DefaultHieroglyphDatabase` 

### 2026-06-24

A bit of cleanup: removed the old `utils/copyData.xml` **Ant script** and replaced it by the gradle `prepareResources` task.

### 2026-06-23

#### Problem with gradle build

- finished the handling of observable fonts; improved the architecture of the system (LLM are quite useful here) ;
- added tests for module `qenherkhopeshefUtils` (in the simple cases). Another LLM-assisted refactoring;
- The *cup* and *lex* tasks were running randomly when we ran `./gradlew build`, even when nothing had changed.
In fact, it was due to alternating between command line build and IDE build. The system recognized changes in the environment, and re-ran the `buildSrc` construction.

### 2026-06-22

- started working on the problem of observable fonts.

- In Swing components, prefer the use of `addNotify()` and `removeNotify()` to register and unregister listeners, rather than doing it in the constructor and in a `dispose()` method. 

- hand made test :
  - when changing the hieroglyphic font:
    - the editor is correctly updated;
    - the JMDCFields are correctly updated;
    - so is the hieroglyphic palette;
    - the "Gardiner" menu is not updated (it's made of icons, which are not recomputed) ;
    - the texts in the glossary are built **once**, using the current font, and then kept as icons.
- problem: the lex and cup tasks run every time we run `./gradlew build`. Needs fixing.

- **todo** : remove the frame in `JGlossaryEditor`. It should not be there.
  
### 2026/06/20

- created a branch (not pushed) to use an AST (Abstract Syntax Tree) for MDC parsing, separated from the editing model, and do away with the convoluted (and useless) use of interfaces for the builder.

- small cleanup.

### 2026/06/19

- [ ] **TODO** ? move back to gradle/groovy. Gradle Kotlin is a pain without IDE support - and I don't want to depend on IntelliJ.
- [x] ensure `nn` and `nTrw` are correctly processed as phonetic codes for `M22B` and `R8A` respectively. 
- [x] checked it's the case for the legacy fonts.
- [x] moved to Junit 5 for tests.
- [x] check import in various IDE
  - [x] VSCode (**ok**, it's the one I use).
  - [x] Netbeans 30: **ok**
    - be sure gradle is activated in Netbeans (simply open the netbeans preferences, look for java and then gradle; il will activate its support)
    - needs to run gradle build once first.
  - [x] Eclipse
    - first run `./gradlew build` and `./gradlew eclipse` to generate the eclipse project files.
    - then, in eclipse, use “import gradle project”
    - [x] problem with the file `version.properties` which is produced by gradle, and which is not found by eclipse.
  - [x] IntelliJ **ok**

- [ ] move `FileButtonMapper` to static method style.
- [ ] make `HieroglyphShapeRepositories` observable.
Here's the summary of what I found and recommended:


- [ ] FileButtonMapper refactor (~30 min): Convert to static methods — a self-contained cleanup with no architectural ripple.

- [ ] Start the observable HieroglyphShapeRepository (the top-priority item from the journal header): Add a listener interface, wire it into JSeshFullHieroglyphShapeRepository and JSeshApplicationModel.setFontInfo. This directly fixes the long-standing issue where changing the font folder requires clicking in windows to refresh.



### 2026/06/18

- added descriptions to gradle files
- simplified the `jseshGlyphs` module
- removed `nn` and `nTrw` as special cases. The codes are now processed just like any other phonetic code.
- removed the need for `prepareJSeshRelease`.
  
### 2026/06/17

Added file [[gradle-migration]] about the gradle migration built by **kyaneticblue**.

- [x] deal with deprecation in `BundledActionFiller` (later)
- [x] moved to gradle (done)
- [x] ~~still need to integrate the replacement of `prepareJSeshRelease` by gradle code~~
- [x] try to remove **nanoXML** which is probably not used (removed everything linked to xml in this jhotdraw fork).
- [x] 🍰 added generic type parameters to all raw collections in `cupAndlex/src/main/java/JLex/Main.java`:
  - `CSpec`: `Hashtable<String,Integer> m_states`, `Hashtable<String,String> m_macros`, `Vector<CNfa> m_nfa_states`, `Vector<CNfa>[] m_state_rules`, `Vector<CDfa> m_dfa_states`, `Hashtable<SparseBitSet,CDfa> m_dfa_sets`, `Vector<CAccept> m_accept_vector`, `Vector<CDTrans> m_dtrans_vector`
  - `CBunch`, `CDfa`: `Vector<CNfa> m_nfa_set`
  - `CMinimize`: `Vector<Vector<CDTrans>> m_group`
  - `CLexGen`: `Hashtable<Character,Integer> m_tokens`
  - all local `Vector`, `Stack`, `Enumeration`, `Hashtable` variables and method parameters parameterized accordingly
  - all resulting redundant casts on collection element access removed
  - `SparseBitSet.elements()` now returns `Enumeration<Integer>`
  - two `(Vector<CNfa>)` casts on `.clone()` calls kept (unavoidable — `clone()` returns `Object`)

### 2026/06/12

- [x] **regarding lists**: introduce a generic adapter class, `ListItem<G>` or something like that, which could hold either :
  - a particular object of class `G`
  - or a label, typically something like "choose a town", etc... which would be used mainly for the first item.
  - applied to the palette and sign families.∏
  - done, but not yet applied.

- [x] fix the hyphen in transliteration problem.
- [x] renamed `JSeshGlossary` which was misleading (could suggest it was a Swing component) into `Glossary`.
- [x] enlarge the hieroglyphic search field
- [x] enlarge the hieroglyphic field in the glossary editor
- [x] see how the glyph rendering in the basic Gardiner list menu is performed, and possibly unify this (leave as is for now)
- [x] improve the handling of padding in the `HieroglyphPictureBuilder`. We tend to reduce the size of the icon according to the padding, but we also pass the padding as argument to the drawing method. It's not logical.
- [x] first draft of icon generation fix. Now we pass a dimension (w x h) to the icon builder, and not an icon height;
  - sign display is correct in the sign info editor main label
  - [x] **FIXED** but it's truncated in the palette (it was simply a copy/paste induced bug problem, where I used the height instead of the width for the dimension).
- [x] FIXME : the menu entry for the documentation has an empty text
- [x] added tests for R8A and M22B.

### 2026/06/09

- [x] fix icon building ;
- [x] unify icon production (sort of);

Note: it might be useful to design a `WithFolder` interface for some kinds of `HieroglyhShapeRepositories`, in order to have a consistent way to run and test our code.

### 2026/06/08

Plan for the next days:

- [x] check that a code is added when defining a variant or a "part of".
- [x] fix bug in sign import (and added a test);
- [x] fix bug when starting signinfo ;
- [x] menu-based SVG sign import result in a black square instead of the sign. 

### 2026/06/04

- **note** we have multiple classes for creating pictures: `HieroglyphPictureBuilder`, `MDCIconFactory` and `MDCDrawingFacade`. We should either document this or rationalise it.

  we should certainly move them to the same package.

  - `jsesh.hieroglyphs.utils.HieroglyphPictureBuilder`;
  - `jsesh.swing.utils.MDCIconFactory`;
  - `jsesh.mdcDisplayer.draw.MDCDrawingFacade`.
  
  Note that `HieroglyphPictureBuilder` does **not** analyse MDC. It draws signs directly from the font. 

- [x] **TODO** replace the size argument of `IconRenderOptions` by a dimension object (or something like that, read-only).

- some warnings in starting mvn:

  ~~~bash
  $./mvnw package
  
  WARNING: A restricted method in java.lang.System has been called
  WARNING: java.lang.System::load has been called by org.fusesource.jansi.internal.JansiLoader in an unnamed module (file:/Users/rosmord/.m2/wrapper/dists/apache-maven-3.9.9/3477a4f1/lib/jansi-2.4.1.jar)
  WARNING: Use --enable-native-access=ALL-UNNAMED to avoid a warning for callers in this module
  WARNING: Restricted methods will be blocked in a future release unless native access is enabled
  
  WARNING: A terminally deprecated method in sun.misc.Unsafe has been called
  WARNING: sun.misc.Unsafe::objectFieldOffset has been called by com.google.common.util.concurrent.AbstractFuture$UnsafeAtomicHelper (file:/Users/rosmord/.m2/wrapper/dists/apache-maven-3.9.9/3477a4f1/lib/guava-33.2.1-jre.jar)
  WARNING: Please consider reporting this to the maintainers of class com.google.common.util.concurrent.AbstractFuture$UnsafeAtomicHelper
  WARNING: sun.misc.Unsafe::objectFieldOffset will be removed in a future release
  [INFO] Scanning for projects...
  ~~~

  Linked to modules and maven code (not JSesh code). It's supposed to be fixed in maven 4. But we might also move to gradle at some point...

- [x] check the SignInfo app.
- [x]❗️ icons content should either be downscaled if it doesn't fit in the icon, or the icon should be resized.
- [x] fix the sign palette display.
- [x] backport the support of hyphens in transliteration which was used in the former master branch, but deleted when merging with the development branch. 

### 2026/06/03

- SimplePalette : 
  - (modified to use MigLayout)
    - the starting height of the palette is too large ;
    - the area for displaying the current sign is too small
- [x] Merge with master branch
  - removal of font-related utilities (moved elsewhere). Removed file `MdC2Unicode-table.txt`. We need to keep track of this if we want to reuse the file (but more sophisticated Unicode integration is planned).


- [x] changing the hieroglyphic font source doesn't update the display of the windows, until we click in them. It should not be the case.

  ok. The problem is that we process the font information change in two steps.

  ~~~java
  public class JSeshApplicationModel ... {

   public void setFontInfo(FontInfo fontInfo) {
        jseshApplicationCore.setFontInfo(fontInfo); // a) change globally
        for (View v : application.views()) {
            JSeshView view = (JSeshView) v;
            view.setFontInfo(fontInfo); // change locally
        }
    }
  ~~~

  But the local change ends up modifying the `jseshStyle`, which doesn't know about the hieroglyphic font at all. In fact, formally, the hieroglyphic font is the same; **one** of its fields has been modified.

  The correct solution would be to make `HieroglyphShapeRepository` an observable. Each object using a `HieroglyphShapeRepository` could listen to it, and be notified when changes occur.


- [x] file encoding problem for labels in the search window.  **Encoding is now UTF-8 by default.**

#### Todo at the end of the merge:

- Classes to check in both branches:
  - `EventSupport`
  - `GlossaryEntry`
  - `JSeshGlossary`
  - `TranslitterationUtilities`
  - `TranslitterationUtilitiesTest`

- fix back so that transliterated values with hyphens (and dots...) are searchable (neglecting the hyphens/dots...)
- fix "translitteration" -> "transliteration"


### 2026/06/02

- TODO: by default, **if the standard JSesh font is available**, it should be used. Programmers will be disapointed to get the embedded font instead.


### 2026/05/29

- fixed the problem of document preferences. We need to check, however, that if we share jseshStyleReferences between document, document preferences are correctly handled.
- wrote an ADR about the previous problem.
- pass style and font kit to the glossary editor;
- finding one's way between `HieroglyphToolkit` and similar classes is painful. 
  - TODO:
    - make a list of those classes and of their uses;
    - rationalise their use and simplify the architecture.
    - document.
- In order to generate icons, we may use the icon generation system, or generate icons on the fly. In any case, we need to be able to configure the fonts for the generation system.
- renamed `ImageIconFactory` into `MDCIconFactory`

### 2026/05/28

- [x] when changing document properties, the change is visible in rendering, but is not saved in the document.
- [x] the glossary uses the basic font, not the actual one.
- [ ] currently, changing the hieroglyphic font folder changes a mere *field* of `JSeshFullHieroglyphShapeRepository`, and `JSeshFullHieroglyphShapeRepository` is not observable. Hence the lack of updates when it's changed.

  ~~~java
   /**
     * Apply the hieroglyphic font information to a shape repository.
     * @param shapeRepository
     */
    public void applyToShapeRepository(JSeshFullHieroglyphShapeRepository shapeRepository) {
        if (hieroglyphsFolder != null) {
            shapeRepository.setDirectory(hieroglyphsFolder);
        }
    }
  ~~~

  - possible solutions : make it observable, being careful about memory leaks;
  - add ad-hoc methods to force re-computation.

- [x] checked changing JSesh settings: the fonts changes are visible in all windows, and are correctly saved ;
- [x] copy/paste and copy/paste preferences seems ok.

### 2026/05/26

Checking the software:

- [x] when closing document properties, one gets

  ~~~java
  java.lang.ClassCastException: class java.lang.Float cannot be cast to class java.lang.Double (java.lang.Float and java.lang.Double are in module java.base of loader 'bootstrap')
    at jsesh.jhotdraw.preferences.document.ui.DrawingSpecificationsPresenter.updatePreferences(DrawingSpecificationsPresenter.java:119)
  ~~~

  **TODO** : either try to use double everywhere (which will be the best choice in the long run), or fix to use floats there. As the short-term goal is to get the software up and running, it's probably the best choice.

  fixed by replacing `Double` by `Float` in cast.

- [x] added call to `loadPreferences()` in `JSeshApplicationCore` constructor.

- [x] `JSeshApplicationCore.loadPreferences` is not called, hence the `this.exportPreferences` is null exception. It was called in the class constructor.

- [x] “gray” shading is not transparent; (fix: add transparency back)

- [x] when quitting JSesh, one gets:

  ~~~java
  java.lang.NullPointerException: Cannot invoke "jsesh.jhotdraw.preferences.application.model.ExportPreferences.saveToPrefs(java.util.prefs.Preferences)" because "this.exportPreferences" is null
    at jsesh.jhotdraw.JSeshApplicationCore.savePreferences(JSeshApplicationCore.java:223)
    at jsesh.jhotdraw.JSeshApplicationModel.destroyApplication(JSeshApplicationModel.java:540)
  ~~~

- [x] when opening "preferences" one gets the exception:

  ~~~java
  java.lang.NullPointerException: Cannot invoke "jsesh.jhotdraw.preferences.application.model.ExportPreferences.getGranularity()" because "exportPreferences" is null
    at jsesh.jhotdraw.preferences.application.ui.JExportPreferences.setExportPreferences(JExportPreferences.java:110)
  ~~~

  (fixed by calling `loadPreferences()` in the constructor of `JSeshApplicationCore`)

- [ ] on the mac (at least), iconified window are not deiconified easily. After using **command-M** (menu Window/reduce), the window is iconified, but clicking on the app icon on the deck doesn't do anything. One needs to select the iconified window in the Window list, or to right-click on it on the JSesh icon. 

### 2026/05/18

- [x] Problem with actionMap creation. We have moved `v.setActionMap(createViewActionMap(v));` *after* `model.initView(this, v);`, because we wanted to have a fully initialized view when creating the action map. But if the view itself creates its own actions, this will erase them. The solutions would be either to add a view-specific step *after* `v.setActionMap(createViewActionMap(v));` (which is in this case badly named), to replace creation with **update**, or to revert to the original organization. Currently, the only problematic entry is `EditorAction` which needs an editor as argument. It's placed in the application model mainly because we probably thought it had nothing to do in the view itself, and was too "application-level", as it opened a dialog. **Fixed by reverting to the original organization and making *edit group action* an AbstractViewAction**

- Note that the previous problem would not exist if we had a factory method for creating the view instead of using introspection. 


- `GnutraceHieroglyphShapeRepository` worked with biliteral signs and not with uniliteral signs: at some point, I started removing phonetic codes from the map, but I stopped before it was complete. Hence, some signs had phonetic codes built-in the `GnutraceHieroglyphShapeRepository` and other did not.

- When running the `MDCEditorDemo`, using only the old font, unilitary signs are not correctly displayed. In the old version, we had the following code:

  ~~~java
  public class DefaultHieroglyphicFontManager implements HieroglyphicFontManager {}
  
    ...
  
  	@Override
  	public ShapeChar get(String code) {
  		String newCode = code;
  		// TODO Awful patch for now. This should move to another class. The
  		// font manager should
  		// associate glyphs codes to drawings ;
  		// a code manager should associate mdc codes to glyphs codes.
  		if (!GardinerCode.isCanonicalCode(code))
  			newCode = HieroglyphDatabaseRepository.getHieroglyphDatabase()
  					.getCanonicalCode(code);
  		return composite.get(newCode);
  	}
  }
  ~~~
  
  The corresponding code is now in `JSeshFullHieroglyphShapeRepository`:
  
  ~~~java
  @Override
  	public ShapeChar get(String code) {
  		String canonicalCode = ManuelDeCodage.getInstance().getCanonicalCode(code);
  		return composite.get(canonicalCode);
  	}
  ~~~
  
  But the new system does not install this repository as the default one, hence the problem.
  
  In all cases, there is a logical problem here, as the function of `HieroglyphicFontManager` is ill defined. Some of its implementation expect canonical codes, other can perform the canonicalization themselves. 
  
### 2026/05/16

- [x] fixed NPE when creating a `JMDCField` and `JMDCEditor`. It was basically a problem with preferredSize not being set.

Identified a problem with the current approach in `JHotDraw`.

Currently, we have:

~~~java
class AbstractApplication ... {
  public final View createView() {
    View v = basicCreateView();
    v.setActionMap(createViewActionMap(v));
    return v;
  }

  protected View basicCreateView() {
    return model.createView();
  }
    
  public void add(View v) {
      if (v.getApplication() != this) {
          int oldCount = views.size();
          views.add(v);
          v.setApplication(this);
          v.init();
          model.initView(this, v);
          firePropertyChange(VIEW_COUNT_PROPERTY, oldCount, views.size());
      }
  }

~~~

And a typical example of view creation is:

~~~java
p = app.createView();
app.add(p);
app.show(p);
~~~

Now, the existence of both `v.init()` and `model.initView(this, v)` suggest that the view is not complete when `createView` returns. In this respect, calling `v.setActionMap(createViewActionMap(v));` might be problematic. We can move it *after* calling `model.initView(this, v)`, but it remains that the view creation sequence is fragile and left to the programmer to manage.

More recent versions of JHotdraw improve the system, using a factory instead of introspection, but the ordering problem remains. Our current solution is somehow a patch, but not perfect. The right thing to do would be to improve the life cycle and simplify it for the programmer. Basically, a creation method which would take a the application and the view as arguments would be reasonnable. Another point is that `Application` and `View` could be generic, with a parameter which would be their respective models.

### 2026/05/15

- The whole software compiles.
- I have had a discussion with Claude about the design of some parts, which might lead to some changes.
- running the software is a bit more complex than anticipated. The singletons did hide some initialization problems, and I have a few NullPointerExceptions to solve.
- [ ] I have tried to create a `JMDCEditor` and interact with it, but it seems to have problems passed the first steps. codes like `A1`, `mn` or `nfr` work, but not unilitary values like `n`.
- [ ] `MDCFieldDemo` creates a `JMDCField` and displays it. But it throws a NullPointerException.

### 2026/04/27

TODO next: see how I handle the opening of sign info file in normal and expert mode in the original app, and get sure the behaviour is the same.

- In the sign info property, we use `XMLInfoProperty` and `SignInfoProperty`, which is a subclass of the first, with a `sign` attribute. The problem is that the code we wrote initialy is old and sometimes ignored the actual class of the elements (collections were pre-java 1.5).

- Rethink `JSeshFontKit`. In particular :

  USes of `JSeshUserSignLibraryConfiguration` and of some implementations of `JSeshFontKit` uses intersect. In fact, we could consider having `JSeshUserSignLibraryConfiguration` as an implementation of `JSeshFontKit`.

- **Once everything compiles,** review uses of `SimpleFontKit` methods and see what constructors are actually used, and remove the others.

**historical reminder** : for a long time, Mac OS X used to provide its own version of Java. In theory, it was nice, but those version tended to lag behind the official java version. And old mac did not get updates if they didn't upgrade to newer Mac OS X version. A consequence of this was that JSesh could not use java 1.5 generic collection until a very late date.

#### About XMLInfoProperty and SignInfoProperty

`XMLInfoProperty`
: a class which represent data which will be serialized as an XML element, with a simple string value, and various attributes. It's used as such to describe  tag lables (see `TagEditorPresenter`) and tag categories (`<tagCategory>`), see `SignInfoModel`.

`SignInfoProperty`
: a subclass of `XMLInfoProperty` which has a `sign` attribute, which is the sign code of the sign described by the property.


Currently, `SignPropertyTableModel` has methods which refer to `XMLInfoProperty`, but in fact, all implementations use `SignInfoProperty`. In the worst case, the type of the element could be a generic parameter.




### 2026/04/25

- [ ] **TODO** working on the sign info editor. I notice that there are two classes used for producing sign icons:
  - `ImageIconFactory`
  - `HieroglyphPictureBuilder`
  
  sort this out and find if both are needed. Well, the `ImageIconFactory` is not a factory, it's a repository/cache. It should probably use `HieroglyphPictureBuilder` and not contain its own icon building code.


### 2026/04/24

- **TODO** : urgent and simple. The `GlossaryManager` instance will always load the user glossary. If we want an empty glossary, we need either to create other implementations, or to remove the call to `read()` from the constructor. 
- moving back to java 21. Currently, the m2e plugin in vscode uses java 21, so maven plugin compiled with java 25 don't work. The `jseshGlyphs` modules depends on java code which knows how to normalize the sign codes. This code is domain code, and part of the application. We could move it to a specific module, but it's a weird solution to solve a technical problem. We might solve this with Gradle, or simply by waiting until m2e uses java 25. Meanwhile, we move the code back to java 21. We had used *flexible constructors*, we need to revert to standard ones. We had also used the anonymous variable `_`.
- working of `jsesh.jhotdraw.actions`
- important point about the JHotdraw framework. The JHotdraw views handle the `uri` properties of the documents. If we want to move code to JSeshViewCore, we need either to propose a backward link with the JHotdraw view, which kinds of defeats the purpose of the refactoring, or to explicitly pass the URI to the core when needed.

  hence most methods linked with file names and file saving should stay in `JSeshView`;
- the class `GenericExportAction` has a call to `getURI` which is a bit suspect. We can probably do better, see the other exporters. We have added a `getURI` method to `AbstractCoreViewAction` just for that case, but we should remove it if we fix it.

### 2026/04/23

- making ViewCore visible can be problematic in some cases. For instance:

  ~~~java
  @Override
  public void setEnabled(boolean enabled) {
        viewCore.setEnabled(enabled);
        super.setEnabled(enabled);
  }
  ~~~

  is supposed to can `setEnabled` both on viewCore and on the JHotDraw view component. Making viewCore visible makes the code more difficult to read, as we might forget to call the method on the JHotDraw component.

- problem with the "core" model. In some cases, we need access to the **active view**. This is managed by the application.
  - so, for the moment, we move the search panel back into the application model.
- instead of delegating methods and having a heavy interface in `JSeshApplicationModel`, we could decide to forward what should be forwarded to the **core** components. It would transform the action into:

~~~java
public class ApplySavedStyleAction extends AbstractViewAction {

	public static final String ID="file.applyModel";

	public ApplySavedStyleAction(Application app, View view) {
		super(app, view);
		BundleHelper.getInstance().configure(this);
	}

        @Override
	public void actionPerformed(ActionEvent e) {
    // Standard JHotdraw stuff
		JSeshView view= (JSeshView) getActiveView();
		JSeshApplicationModel app = (JSeshApplicationModel) getApplication().getModel();
    // out stuff
		app.core().applyNewDocumentStyleTo(view.core());	
	}
	
}
~~~

Nice suggestion from whatever LLM vscode is using right now:

Replace:

~~~java
JSeshView view= (JSeshView) getActiveView();
JSeshApplicationModel app = (JSeshApplicationModel) getApplication().getModel();
view.setJseshStyle(app.getNewDocumentStyle());
~~~

by:

~~~java
JSeshView view= (JSeshView) getActiveView();
JSeshApplicationModel app = (JSeshApplicationModel) getApplication().getModel();
app.applyNewDocumentStyleTo(view);
~~~

Which is more **responsability** focused.

- [x] renamed `JSeshApplicationBase` into `JSeshApplicationCore`, because `Base` in java suggests inheritance;
- [x] renamed `JSeshViewModel` into `JSeshViewCore`, to clarify the structure of the application.
- [ ] in `PdfExportPreferences`, the `drawingSpecifications` where... not used!
- [ ] We have added a chain of `getJseshStyle` methods in the view part of the application in `MyTransferableBroker`. But is it needed? The information needed might be available in the `JSeshApplicationModel`. 
- [ ] we have removed the method `setClipboardPreferences` from `MDCModelTransferable` : clipboardPreferences were **not** used at that point!
- [ ] **TODO**  `JSeshView` should not have a `setMDCModelTransferableBroker` method. the broker comes from the application. It should either be passed in the constructor or set at init time. No need to have a **public** setter for it!
- [ ] as a matter of fact, the method:
  ~~~java
  @Override
      public void initView(Application a, View v) {
          super.initView(a, v);
          JSeshView jSeshView = (JSeshView) v;
          jSeshView.initWithResources(jseshApplicationBase);
          jSeshView.setMDCModelTransferableBroker(transferableBroker); // Might be performed by initWithResources
          jSeshView.setFontInfo(getFontInfo());
      }
  ~~~

  should probably be:

  ~~~java
  @Override
      public void initView(Application a, View v) {
          super.initView(a, v);
          JSeshView jSeshView = (JSeshView) v;
          jSeshView.initWithResources(jseshApplicationBase);          
      }
  ~~~

  with both the `transferableBroker` and the `fontInfo` being held by `jseshApplicationBase`. Actually, fontInfo is already there.

### 2026/04/22

Work on  `JSeshAppli`.

#### Code structure
A bit of structure. In the following diagram, the stereotype `<<jhotdraw>>` is used to mark classes which instantiate elements of the `jhotdraw` framework.

```mermaid
classDiagram
    class Main {
        main(String[] args)
    }
    note for Main "Starts the application.<br/>Loads resources and instanciate the main panel elements.<br/>implements AppStartup from<br/>org.qenherkhopeshef.guiFramework"

    Main --> JSeshApplicationModel
    Main ..> JSeshApplicationStartingData

    note for JSeshApplicationStartingData "Data passed from the main thread to the EDT thread.<br/>Purely technical and should be hidden.<br/>Which means we should probably have a Main class the programmmer can see, and a non public one which implements AppStartup and is called by the true main method."

    class JSeshApplicationModel {
        <<jhotdraw>>
    }

    class JSeshApplicationCore {
        jseshStyle JSeshStyle
    }

    JSeshApplicationModel --> JSeshApplicationCore

    class JSeshMenuBuilder {
        <<jhotdraw>>
    }

    JSeshApplicationModel --> JSeshMenuBuilder

    namespace documentview {
        class JSeshView {
            <<jhotdraw>>
        }
        class JSeshViewComponent
        class JSeshViewController
    }

    note for JSeshViewController "Presenter/controller<br/>for the JSeshViewComponent"
    note for JSeshViewComponent "gui JPanel for the JSeshView"

    JSeshView --> JSeshViewController
    JSeshViewController --> JSeshViewComponent
    JSeshViewComponent --> JMDCEditor
    JSeshApplicationModel ..> JSeshView

    note for JSeshApplicationCore "Everything which is application-level and non specific to JHotdraw is delegated to JSeshApplicationCore.<br/>It knows about all defaults, and currently holds the whole hieroglyphic font system."
```

Currently, the class `JSeshStyleHelper` is in the `jsesh.utils` package. Logically, it's part of `jsesh.jhotdraw` (the main application), but it's relatively likely that some library users will want to use the JSesh **application** preferences for some of their own softwares.

#### Work log

- consider adding logging to the application, to improve debugging;
- we have added the boolean property `useEmbeddedTransliterationFont` to `JSeshApplicationBase`. It looks like a hack, and we should try to improve it.

### 2026/04/21

- Problem with JSeshFontKit and SimpleFontKit. We want to have only **one** glossary, **one** possibilityRepository, etc. The constructors of SimpleFontKit may lead to the creation of multiple instances of those objects.
- [ ] **TODO** improve naming. The `JSeshApplicationBase` uses both `RTFExportPreferences` which are used by the actual graphical layer, and `exportType` and `ExportPreferences` which come from preference dialogs. `RTFExportPreferences` is built using both `exportType` and `ExportPreferences`, but the naming scheme is not very good.

- [ ] **TODO** find why `getCurrentDirectory` is synchronized. Choose between the names `getCurrentDirectory` and `getWorkingDirectory`.
`
- [ ] **TODO** (very soon) rename `selectCopyPasteConfiguration` into `setCopyPasteConfiguration` or something like that. 

- [x] **TODO** introduce the following packages :

  ~~~mermaid
  flowchart TD
      subgraph jsesh
          subgraph jhotdraw
              subgraph preferences
                  application
                  document
              end
          end
      end
  ~~~

- working on `JSeshAppli`
  - look at the way the glossary is initialized in the old system.
  - it's the GlossaryManager, which is originaly a singleton. It's relatively standalone, being referenced then by `GlossaryTableModel` and `PossibilityRepository`.
  - we need to decide how to manage `FontInfo` **and** `JSeshFullHieroglyphShapeRepository` (BTW, we might add an interface to differentiate using the font and changing it). 
    `FontInfo` is in a way a glorified **DTO**, a model for the font preferences dialog. We should probably keep it, but use another class to manage the fonts themselves (actually, we have such a class in JSeshStyle).

- [ ] have a closer look at the problem of keeping both fontKit (even with a new name) and an instance of `JSeshFullHieroglyphShapeRepository`. It's somehow redundant, but `JSeshFullHieroglyphShapeRepository` has methods to add news signs, wereas you can't do it through fontKit. 

- [x] the `jseshSearch` module compiles. It still needs to pass the tests;
- [x] tests of `jseshSearch` ok.
- [x] `pom.xml/vscode` problem: fixed by running `mvn install` can be a good idea.


### 2026/04/20

- removed `codeDumper`, and moved it to the [jseshUtils](https://github.com/rosmord/jseshUtils) project.
- [x] ensure the tests of the `jsesh` module pass;
  - but we removed two tests about `nTrw` and `nn`. See the **Mandatory TODO** section for replacing them.
- rename module `prepareJSeshRelease` to comply with maven modules naming conventions.
- Working on `jseshSearch`.
  - we have a problem here. We need to pass a `JseshFontKit` to the `JMDCField` constructor, because the font repository is expanded with specific glyphs which render the search language operators. However, we need to pass the standard possibilityRepository (those glyphs should not be accessible for completion) and `hieroglyphDatabase`.
  - ok, now we pass everything. See suggestions for naming in **Simple TODO**.

### 2026/04/18

- [x] remove codeDumper. It should go in another project;

### 2026/04/17

- [x] work on `JMDCField`.
  - add constructors. See their Javadoc for the decisions which were taken.
  - why do I call setScale() in the constructor of `JMDCField` ? 
- [x] work on actions (goright, etc.)
- the whole `editor` package compiles!
- `JGlossaryEditor` : removed some dead code.
- the whole `jsesh` module compiles!

### 2026/04/15

- [x] work on JMDCEditor.
  - About style : currently, style contains data which is not very compatible with the idea of sharing style. For instance, it contains textOrientation.
  - ... some boring stuff
  - mostly replacing drawingSpecifications by `getStyle()` ;
  - [x] TODO : rename `getPointerRectangle` to `getCursorRectangle` or something like that.
  
### 2026/04/14

 
### The method `scaleFromFontToStyle` (FIXED)

In JSesh 7, we have things like:

~~~java
case SymbolCodes.REDPOINT: {
    Color col = g.getColor();
    g.setColor(drawingSpecifications.getRedColor());
    g.scale(drawingSpecifications.getSignScale(), drawingSpecifications
            .getSignScale());
    drawingSpecifications.getHieroglyphsDrawer().draw(g, h.getCode(),
            0, currentView);
    g.setColor(col);
}
~~~

Which are replaced in the current code by:

~~~java
case SymbolCodes.REDPOINT: {
Graphics2D tempG = (Graphics2D) g.create();
float scale = hieroglyphsDrawer.scaleFromFontToStyle(jseshStyle);
tempG.setColor(jseshStyle.painting().redColor());
tempG.scale(scale, scale);
hieroglyphsDrawer.draw(tempG, h.getCode(), 0, currentView, HieroglyphBodySize.STANDARD);
tempG.dispose();
}
~~~

So, the method replaces `drawingSpecifications.getSignScale()`, whose original code was:

~~~java
public float getSignScale() {
  return (float) (getStandardSignHeight() / getHieroglyphsDrawer()
          .getHeightOfA1());
}
~~~


### 2026/04/10

**TODO**: 

- [ ] ensure that `ViewDrawer` is created only when we need it - or make it stateless. In particular, it's created in the constructor of `JMDCEditor`.
- [x] fix the problem of `float baseSignScale = hieroglyphsDrawer.scaleFromFontToStyle(jseshStyle);`.

**Note**: in JSesh 7.x,  `HieroglyphsDrawer` is simply created by calling its default constructor, which will automatically use the user preferences. 

The name of the class `HieroglyphsDrawer` is not very good. 

- [x] we want to hide most of the content of the `jsesh.mdcDisplayer.drawingElements` package. We are currently annoyed by `symbolDrawers` being visible. After considering moving everything to the parent package, we resort as a dirty trick to renaming. The package will be  moved `jsesh.mdcDisplayer.drawingElements.internal`. When (if!) we introduce **modules**, a clean solution will be available.
- [x] currently, some methods of `HieroglyphsDrawer` have only a meaning for hieroglyphs. The symbol font does not handle them. We could split the interface.

### 2026/04/09

**Decision** : don't pass `HieroglyphsDrawer`, pass `HieroglyphicFontManager` instead. 

The problem we are going to face is the following. A `JMDCEDitor` draws the data it needs from a variety of sources.

- `HieroglyphsDrawer` for hieroglyphic fonts (as far as geometry is concerned) ;
- `JSeshStyle` for the way we want to draw things (e.g. size of quadrats, etc.) ;
- `PossibilityRepository` which links translitteration and codes.

The question are : who creates those objects, are they shared, and what are good default values for them? Concerning `JMDCEditor`, it would be nice to have a default constructor with reasonnable default values. It would also be nice to have a **Factory** for creating editors with more advanced values.

Logically, the default constructor should build an instance:

- which uses the standard JSesh font if possible (not the old limited tksesh font) ;
- should be independant of the preferences of the user for JSesh itself.

Specific factories should allow one to create editors using either the user's preference, or to specify what they want.

The current view of the system is available in to file [jsesh.hieroglyphs-V1.md](../UML/jsesh/jsesh.hieroglyphs-V1.md). 

Basically:

- `HieroglyphicFontManager` is the source for glyph shapes; the `DefaultHieroglyphicFontManager` currently uses all possible sources.
- `HieroglyphsDrawer` is in fact used to 
  1. draw signs from a `HieroglyphicFontManager` ;
  2. draw ecdotic symbols ;
  3. choose the size of signs.

In the case of HieroglyphsDrawer we have a composite, actual implementation. The only real parameter is the `HieroglyphicFontManager` it uses. Hence, the parameter to pass in the constructor should be a `HieroglyphicFontManager`.

The `JSeshRenderContext` should also hold a `HieroglyphicFontManager`, not a `HieroglyphsDrawer`.

- in `MDCViewUpdater` : should we use a scale which is not $1.0$ for the TechRenderContext? 

### 2026/04/08

####‡ TODO

- TODO: introduce a class for Combobox and lists elements which would allow:
  - stand-in, label only elements (for the first entry)
  - active elements, holding a “true” object. 

### 2026/04/01

- Renamed package `jsesh.hieroglyphs.graphics` into `jsesh.hieroglyphs.fonts`, which is much adequate. 


The changes in the `jsesh` module are almost done. A few new problem appears. We had foreseen them at some point:

~~~java
    // FIXME : choose a reasonable method to share drawing specifications.    
    // Remark : once the drawing specifications are set here, we copy them so only us change them.
    // Think about that.
~~~

The `FIXME` remark was already there in 2012, when we moved the archive from sourceforge to git!

What should we do?

- Introduce a JSeshPreferenceHolder?
- use the MDCEditorKit?

A real problem is that we might want to **share** preferences in some cases, and not in others.

After thinking about this:

- sharing should probably be done mostly when the editors are **created**. Having a default set of preferences, which can be individualy modified afterwards;
- for hieroglyphic fonts, it's a bit more complicated.

We would like:

- in some cases, to have a generic, all-encompassing change.
- for instance, when a user-defined sign is **modified** or **added**, we would like to hear about it;
- in other cases, we could be happy to have two different font sets.

### How are font changes handled in the current system?

Currently, when the preferences dialog is modified, the following code is executed:

~~~java
 /**
     * Sets the application preferences.
     * @param app
     */
    public void updatePreferences(JSeshApplicationModel app) {
        clipboardFormatSelector.updatePreferences(app);
        exportPreferences.updatePreferences(app);
        app.setFontInfo(fontPreferences.getFontInfo());
        otherPreferences.savePreferences();
    }
~~~

Then, `app.setFontInfo` will do :

~~~java
/**
 * Change the fonts used by JSesh.
 *
 * @param fontInfo
 */
public void setFontInfo(FontInfo fontInfo) {
    jseshApplicationBase.setFontInfo(fontInfo);
    for (View v : application.views()) {
        JSeshView view = (JSeshView) v;
        view.setFontInfo(fontInfo);
    }
}
~~~

It will tell each view that its font has been modified.

Finally,  each `JSeshView` (a class in the `jseshAppli`) module, will call:

~~~java
public void setDrawingSpecifications(
        PaintingSpecifications drawingSpecifications) {
    getEditor().setJseshStyle(drawingSpecifications);
    getMdcDocument().setDocumentPreferences(drawingSpecifications.extractDocumentPreferences());
}
~~~

It could be done in an MVC way.

### Current system for characters updates in `DirectoryHieroglyphicFontManager`

Currently, nothing is really done. Modern Java/IO would allow us to watch for file changes.


### 2026/03/24

Regarding the editor part: continue the great hunt for singletons, and pass the objects we need as parameters. 

I consider doing some renaming **(probably after everything compiles), not now**

- The current `JSeshRenderContext` could be renamed to `JSeshProperties` or something like that - in a way, `JSeshStyle` would be a good name ;
- `JSeshRenderContext` would then contain both those information and the `JSeshTechRenderContext`.

The most problematic part is `HieroglyphsDrawer`, because this class is not immutable.

In some cases (for short-lived objects), it's not a problem. For others, notably the editor, we do need to keep track of changes.

### 2026/03/19

- reread what we do with graphicsDeviceScale from TechRenderContext. It might be important when we draw on 4K screens for instance.

Regarding `JSeshRenderContext` and `JSeshTechRenderContext`. Using `JSeshRenderContext`  tends to violate the Demeter principle quite a lot. It's convenient when we need to modify something, but for **reading**, it's somehow cumbersome.

### 2026/03/18

We should avoid letting the code alone for too long. We forgot what we were doing.

updated `ViewDrawer` with `JTechRenderContext`. Some further refactoring would be nice :

- either create records to group most arguments of `drawViewAndCursor` (all of them, in a `DrawRequest` record, simpler groupings.)
- it could also be a good idea to avoid using instance variables of `ViewDrawer` to store what is really function arguments. Grouping them in a record would allow one to pass the easily, and make everything much more explicit.

**What** is `getPointForPosition` doing in `ViewDrawer`? It should somehow be a method of `View`? **Edit**: it's the case in the current system, but in fact, it's brittle, as we depend on position and subviews to be aligned.

- We start working on `GroupEditor`;
- why is `JSeshTechRenderContext` outside of `JSeshRenderContext`? 

### 2025/12/03

I definitly don't like the current structure of `JSeshRenderContext`. For instance, the component for `GroupEditor` needs it. But it's not logical at all. Technically, it can be done, by passing mock or default values for `fontRenderContext` and `graphicDeviceScale`, but it's not very nice.

We could consider splitting `JSeshRenderContext` into two parts:
- `JSeshConfiguration`, containing `jseshStyle` and `hieroglyphDrawer`;
- `JSeshRenderContext`, containing `fontRenderContext` and `graphicDeviceScale`.

- regarding the `GroupEditor` : a new `GroupEditor` is created each time a user edits a group. It's fine, but on the architectural level, it's a bit dangerous, as programmers might think that the `GroupEditor` can be long-lived object. We could change its interface to allow reuse. 

**Trying to split JSeshRenderContext**

- in a number of places, we know the `Graphics` object (for instance, in the drawer). Hence, the `FontRenderContext` should be available without too much trouble. Currently, we pass it. We will not change this immediately, but we must remember to perform an update if possible later. 

### 2025/11/28

Currently, the class JSeshRenderContext has the following structure:

~~~mermaid
classDiagram
    class JSeshRenderContext {
        fontRenderContext
        graphicDeviceScale
        jseshStyle
        hieroglyphDrawer
    }
~~~

- fontRenderContext: depends on the rendering context, Swing specific, but needed **even for layout,** as text measurement depends on it;
- graphicDeviceScale: depends on the ultimate output;
- jseshStyle: options and the like;
- hieroglyphDrawer: hieroglyphic font source.

In the **external** API, the first two make little sense. It's quite likely that the system will be able to provide them. 

Should we modify the API of `EmbeddableMacPictSimpleDrawer` for instance ?

- Working on `MDCModelTransferable`: lots of parameters if we avoid creating stuff with `new`. We need to figure a cleaner way to use them ;
- `AbtractExportDrawer` : `MDCModelTransferable`, which is in `mdcDisplayer`, depends on it (for copy/paste). In turn, `AbtractExportDrawer` depends on `mdcDisplayer` (because of views). We should do something here (maybe at the level of packages)

- added `setRenderContext` to `AbstractRTFEmbeddableDrawer`, because we need to recompute it at some point. It's not very nice. We should probably have a shorter-lived object for this.
- still about `EmbeddableWMFSimpleDrawer` : the drawing workflow is somehow weird. We should probably polish it to make it stateless ;
- same problem with `RTFExporter` (in this case, the modified rendercontext should be passed to the visitor)
- move `ensureCMYKColorSpace` to JSeshStyle.colors ???

### 2025/11/06

Done : replaced `LigatureManager` by code in `SVGFontHieroglyphicDrawer`. Simplified the system by using JSesh-based coordinates, not the old Tksesh system (which had a different reference system altogether)

Actual use of `LigatureManager` :

only in `Layout`; used in `visitLigature`; calls only one method, which is `ligatureManager.getPositions(codes)`;

- the `LigatureManager` needs the `HieroglyphicFontManager`;
- the `Layout` knows reasonably well the `HieroglyphsDrawer`.

### Inheritance hierarchies of HieroglyphsDrawer and HieroglyphicFontManager

~~~mermaid
classDiagram
    class HieroglyphsDrawer {
        <<interface>>
        draw(Graphics2D g,...)
        getBBox(String code, int angle, boolean fixed)
        getShape(String code)
        getSignArea(...)
        isKnown(String code)
        getLigatureZone(...)
        getHeightOfA1()
        signScale(...)
        scaleFromFontToStyle(...)
        getGroupUnitLength()
    }
    note for HieroglyphsDrawer "This class is responsible for everything<br/>which concerns the graphical<br/>appearance of symbols<br/>(hieroglyphs, editorial markup...)"

    class HieroglyphicFontManager {
        <<interface>>
        hasCode(String code)
        getCodes()
        get(String code) ShapeChar
        getSmallBody(String code) ShapeChar
        hasNewSigns()
    }
    note for HieroglyphicFontManager "HieroglyphicFontManager associates<br/>glyphs with codes."

    HieroglyphsDrawer <|.. HieroglyphicDrawerDispatcher
    HieroglyphsDrawer <|.. SVGFontHieroglyphicDrawer
    HieroglyphsDrawer <|.. SpecialSymbolDrawer
    HieroglyphicDrawerDispatcher --> SVGFontHieroglyphicDrawer
    HieroglyphicDrawerDispatcher ..> SpecialSymbolDrawer

    class HieroglyphCodesSource {
        <<interface>>
        hasCode(String code) boolean
        getCodes() Set~String~
    }

    HieroglyphCodesSource <|-- HieroglyphicFontManager

    HieroglyphicFontManager <|.. CompositeHieroglyphicFontManager
    HieroglyphicFontManager <|.. DefaultHieroglyphicFontManager
    HieroglyphicFontManager <|.. DirectoryHieroglyphicFontManager
    HieroglyphicFontManager <|.. MemoryHieroglyphicFontManager
    HieroglyphicFontManager <|.. ResourcesHieroglyphicFontManager

    note for DefaultHieroglyphicFontManager "Could perhaps be a Composite manager.<br/>knows of the three sources used by JSesh:<br/>- user-defined signs<br/>- jsesh sign library<br/>- old tksesh Gardiner-like signs"
~~~

The class `SVGFontHieroglyphicDrawer` draws its signs from a `HieroglyphicFontManager`.

In fact:

- `HieroglyphicFontManager` could be called **ShapeCatalog** ;
- `HieroglyphsDrawer` has a reasonable name.


A note about bounding box returned by `HieroglyphsDrawer`: the `getBBox` methods can handle both fixed a stretchable signs. The current interface is:

~~~java
getBBox(String code, int angle, boolean fixed);
~~~

But it would be more logical if the possible quality of the bbox would be stored in the return value itself.

### 2025/11/05


### Done

- written some tests;

### to consider

- simplify HieroglyphsManager, HieroglyphsDrawer, etc.

### Notes

- bug with ligatures as ligatureManager is null in layout. **It was originally a singleton**
- Consider removing "depth" in layout ?

Concerning the **LigatureManager**: its only use is currently to deal with the **old** tksesh-based ligature (i.e. predefined ligatures like `stp&n&ra`).
It reads a specific file, and is more a dinosaur than anything else. Can it be a singleton? It uses the `HieroglyphicFontManager` to know the sign's bounding boxes. Hence it's linked to the font manager. 

### 2025/11/04

- renamed `RenderContext` as `JSeshRenderContext` to avoid importing wrong class;
- it seems that we **always** need `RenderContext` (there are fonts), `HieroglyphsDrawer` and `JSeshStyle` after all. The simplest solution is to move all of them in `JSeshRenderContext`.

#### Notes about `JSeshRenderContext`

- `superScriptDimensions` and `textDimensions` returns respectively a `Rectangle2D` and `Dimensions2D`. This is **not** logical. Think about it.
- I'm not fully convinced of the interest of `PhilologyHelper`.

We have to fit `graphicDeviceScale` somewhere. In the original `DrawingPreferences`, we described it as:

~~~java
 /**
     * Returns the scale of the graphic device, in graphic units per
     * typographical point. This is the scale used by the device if
     * g.getXScale() returns 1.0, not the current scale. Note that we could be
     * lying. In the case of a screen zoom, for instance, we will still provide
     * the original scale.
     * @return 
     */
~~~

Basically, it's the size of a typographical point (`pt`) unit in a *Graphics2D* space whose base scale is 1.0f.

Its **only** use is to decide if we use the **small font** shapes or the **normal shape**, as it depends on the actual rendered size. Its logical place is in the root of the `RenderContext` Object, along with the `FontRenderContext`.

### 2025/11/03

- TODO : look more closely at the uses of `groupUnitLength`, and consider expressing it in the model space, not the inner font space.

- renamed `ColorSpecifications` to `PaintingSpecifications` (see next entry);
- moved `shadingStyle` to `PaintingSpecifications` (more logical);
- in `HieroglyphsDrawer`, `smallBodyUsed` makes the class stateful. It can be removed safely if we add an argument to `HieroglyphsDrawer.draw`.

- **TODO** (cleanup): remove `depth` in Layout. It's not used.
- pass `HieroglyphsDrawer` **and** `RenderingContext` ?
- the `reset()` method in layout is used to set up the JSeshStyle to use. It seems the style could be set elsewhere.

- **check**: what is the best place to apply tag colors ?
- **check if the following code is correct** : 
  
  ~~~java
  if (subView.getHeight() > jseshStyle.geometry().largeSignSizeRatio()
         * hieroglyphsDrawer.getHeightOfA1()) {
  ~~~

  I think we should use `jseshStyle.geometry().standardSignHeight()` instead of `hieroglyphsDrawer.getHeightOfA1`

Note:

- `getGroupUnitLength` in `HieroglyphsDrawer` is not very logical, as signs are scaled to fit the Geometry;



### 2025/10/13

- When updating `QuadratLayout`, we have a problem as `HieroglyphsDrawer` is no longer part of the specifications.
  we need to solve this.

- If we introduce `RenderingContext`, we will need to decide how we pass it, and what it contains.
- I don't see the hieroglyphic fonts being a part of rendering context.

In `Layout`, for small text, we had:

~~~java
	Dimension2D r = drawingSpecification.getSuperScriptDimensions(smallText);
~~~

Now, I'm not sure that the new JSeshStyle class is the right place to have this method, whose old implementation was:

~~~java
public Dimension2D getSuperScriptDimensions(String text) {
    Rectangle2D r = superScriptFont.getStringBounds(text,
            fontRenderContext);
    return new DoubleDimensions(r.getWidth(), r.getHeight());
}
~~~

Technically, it might be done, if we pass the `FontRenderContext` as parameter. But `records` are mostly *pure data holders,* and adding behaviour in records is not a very good idea.


~~~java
record FontSpecification .... {
  public Dimension2D getSuperScriptDimensions(FontRenderContext fontRender, String text) {
    Rectangle2D r = superScriptFont.getStringBounds(text,
            fontRender);
    return new DoubleDimensions(r.getWidth(), r.getHeight());
  }
}
~~~

### Current problems

When fixing the classes in the `layout` package, we find the following problems:

- hieroglyphic font related problem: the method `getHeightOfA1` returns the actual size of the `A1` sign in the current font; this is not supported by `JSeshStyle`;
- we need the `FontRenderContext`;
- we need to compile text size (e.g. getSuperScriptDimensions)
- we need to compile `signScale()`, which depends on the current font **and** on the target size we want in `JSeshStyle`;
- we need the `HieroglyphsDrawer` to find `ligatureZones`, `heightOfA1`;
- we need to compute the bounding boxes of hieroglyphs: `getBBox`;
- we need to compute the width of ecdotic symbols: `getPhilologyWidth`;
- we have `getGroupUnitLength()` which is 1/1000f of the size of `A1`. Currently, it's a bit weird, as it's in `HieroglyphicDrawer`, but if it appears in the `MdC` code, it should probably be computed from `JSeshStyle` and be independant of the font.

### 2025/10/10

TODO : add a RenderingContext parameter, which should **not** be part of JSeshStyle.

- `JSeshStyle` : the way you want the text to be drawn;
- `RenderingContext` : the technical constraints you meet.

- (cleaned up master branch), probably not the good time to do this; merged both.
- how to proceed now:
  - start with `mdcDisplayer`
    - fix `layout`, `draw` and `drawingElements`
      - LineLayout and ColumnLayout
      - QuadratLayout
      - anxnb
      - 
    - then move to components and clipboard
  - then fix the rest of jsesh module
  - then the rest of the world.

### 2025/10/08

The current organisation of drawingspecification was not really helpful. It's not obvious to find a given information.
We have made larger groups.

- we keep drawingSpecifications as a name until everything compiles, then it will be jseshStyle.
- we need to replace the lines:

  ~~~java
  drawingSpecifications.getHieroglyphsDrawer().getGroupUnitLength();
  ~~~

  Basically, HieroglyphsDrawer should not be stored in drawingSpecifications (or should they)?


- we have to solve the problem of FontRenderContext. Originaly, it's stored in drawingspecification:

~~~java
FontRenderContext fontRenderContext = drawingSpecifications.getFontRenderContext();
~~~

Now :

- it's initialized with :

~~~java
fontRenderContext = new FontRenderContext(null, true, true);
~~~

So all FontRenderContexts are currently the same.

We **might** want to change it, but it's not probably not correctly placed in drawingSpecifications.

Generally, it's requested from the `Graphics2D` object.

### 2025/10/07

Problem to solve: should the drawing specifications depend on Swing? or should they be stand alone?

- in the first case, some things are easier to write and probably more efficient.
- in the second case, we can more easily move to non-swing rendering if needed later.
- we keep the newEdit package for now. It will probably move to a branch of its own once we have finished this update.
- our new architecture for specification doesn't play very well with DocumentPreferences. It might be interesting to try to fit the two. Currently, it's a blatant violation of the Demeter principle.

### 2025/10/06

- We freeze the structure of the display preferences (`RenderingParameters`) ;
- we will then proceed to write the code ;
- and then, we will refactor them if needed.
- we have removed computed data from the drawingspecifications. They will be provided by helper functions when needed.
- In the current version, the defaults for pagespec are computed from the other specifications. The whole specification system should be rethought to use independent values.
- DocumentPreferences are using an outdated architecture. We should move to a record based one.

### 2023/06/07

### 2023/06/06

Analysis and classification of current problem. Planning. See TODO about removing singletons.

### 2023/05/19

We might introduce the notion of BasicMdC codes for codes :

- which appear in Gardiner's grammar ;
- or which have an official phonetic code.

### 2023/05/15

Back to JSesh. Considering :

- simplifying HieroglyphFontManager (which might be a simple code to shape repository), to remove its possible dependency on HieroglyphDatabase ?
- think of introducing a Facade to the whole hieroglyph system in this case.

### 2023/04/25

Well, the mess of singleton is also linked to the question of preferences (not preference files, but in-memory preferences) in the software. 

- investigate variants of Observable and Reactive patterns outside of Swing
- look how it's done in other softwares...

The current question is the granularity of preferences. Should it be large (say, setPreferences/getPreferences, with an immutable 
preferenceValue object, and possibly a preferenceProperty which could be shared), or fine-grained (with a mutable preference object).

**anyway, the first step will be to make everything explicit at constructor level**. We will only use `new` when absolutely mandatory.

### 2023/04/20

Working on cleaning up the mess of Singletons. 

### Hieroglyphic fonts and database

Currently, we have the following system :

~~~mermaid
classDiagram
    class HieroglyphDatabaseInterface {
        <<interface>>
        getCanonicalCode(code)
        getCodesForFamily(family, includeVariants)
        getDescriptionFor(String code)
        getFamilies()
        getPossibilityFor(phoneticValue, level)
        getSignsContaining(code)
        getSignsIn(code)
        getSignsWithTagInFamily(currentTag, familyName)
        getSignsWithoutTagInFamily(familyName)
        getTagsForFamily(familyName)
        getTagsForSign(gardinerCode)
        getValuesFor(gardinerCode)
        getVariants(String code)
        getVariants(String code, variantTypeForSearches)
        getTransitiveVariants(String code, variantTypeForSearches)
        isAlwaysDisplayed(code)
        getCodesStartingWith(code)
        getSuitableSignsForCode(code)
    }

    class ManuelDeCodage {
        <<singleton>>
        getTallNarrowSigns()
        getLowBroadSigns()
        getLowNarrowSigns()
        getCanonicalCode(code)
        isKnownCode(code)
        getBasicGardinerCodesForFamily(familyCode)
    }

    class SimpleHieroglyphDatabase {
        SimpleHieroglyphDatabase(HieroglyphicFontManager, ManuelDeCodage)
    }
    HieroglyphDatabaseInterface <|-- SimpleHieroglyphDatabase

    SimpleHieroglyphDatabase --> HieroglyphicFontManager
    SimpleHieroglyphDatabase --> ManuelDeCodage

    class HieroglyphicFontManager {
        <<interface>>
        get(code) ShapeChar
        getSmallBody(code) ShapeChar
        getCodes()
        hasNewSigns()
    }

    HieroglyphicFontManager <|-- DefaultHieroglyphicFontManager
    HieroglyphicFontManager <|-- DirectoryHieroglyphicFontManager
    HieroglyphicFontManager <|-- CompositeHieroglyphicFontManager
    HieroglyphicFontManager <|-- ResourcesHieroglyphicFontManager

    class DefaultHieroglyphicFontManager {
        <<singleton>>
    }
~~~

Possible changes :

- replace `SimpleHieroglyphicDatabase`, or hide it behind a factory method  ;
- it seems that `SimpleHieroglyphicDatabase` only uses `HieroglyphicFontManager` for its list of codes ; create an interface `CodeRepository` and implement it ?

Make code a class :

~~~mermaid
classDiagram
    class Code {
        <<abstract>>
        buildCode(string)$
        accept(visitor)*
    }

    class GardinerCode
    class PhoneticCode
    class NumericCode
    class OtherCode

    Code <|-- GardinerCode
    Code <|-- PhoneticCode
    Code <|-- NumericCode
    Code <|-- OtherCode
~~~

### 2020/02/14

- Note for the future : the current package organization of JSesh is illogical.   
   For future versions, we could have :
  - a package for the model (mdc and sundries)
  - a "component" package, with all components
  - each component having its own package.
  - functions which communicate with jhotdraw should do so through a neutral interface
  - "heavy" functions, like "advanced searches", should take advantage of 
  
### 2019/02/22

The git archive is a bit of a mess, as I performed changes on an old version.

- remove dead or unused branches (production and development)
- do more granular changes
- save often (possibly in local archives)
- I'm trying to understand what changes I have done in the fork. I seem 
  to have set the scale to 1.0 systematically. I need to investigate it.
  Some renaming was also involved, but with a very wrong timing. Don't 
  rename outside of the master. I think it had something to do with scaling not working properly.
  
  The temporary branch has many (relatively logical) renames :
  - BaseGraphics2DFactory -> Graphics2DFactoryIF as it is indeed an interface. 
  - TopItemSimpleDrawer -> TopItemDrawer

### 2018/10/17

Classes dealt with in our modifications :

### Originaly

- SelectionExporter : uses ExportData and Graphics2DFactoryIF to
export a selection.

- TopItemDrawer: used in RTFDrawer, for RTF export

- MdCDrawerTemplate (and subclasses): generic copy class, very similar (if not equals to)
   TopItemDrawer. Has a slightly better name though.

### 2018/10/16

I'm trying to clean the graphical export system.
Many things (like quadrat sizes) are computed 
in various places, and it hurts. 

Now, I was looking at the classes in RTFSimpleExporter (which I'm probably going to rename RTFExporter. Simple does not give any information here.)

A class like EMFSimpleDrawer seems to be a good candidate to encapsulate decisions.
However, it's currently linked to RTF, and with good reasons:
when we output the EMF content in the RTF stream, the way of encoding it will definitly be different if  it's EMF and if it's, say, WMF.

- we need an "embedded picture" system
- in which we want to extract the non-RTF part for reuse.

After some reading, the current architecture is not so bad. The names of classes need to be updated to fit their actual use. Also, the scaling/sizing system is flawed. We have two things called CadratHeight which behave differently : an "inner" height, which is a question of proportion between signs and quadrat height, and the actual height in the resulting file.

While renaming, I guess I should rename setShadeAfter, which is difficult to understand, as, setDrawShadeOnTop() or something like that. Not done at the moment.

## MDCPosition is now a path

`MDCPosition` holds a list of ints: child indices down the model tree, then a final gap index in the element reached. In `m-p*t:pt`, `(1)` is after the `m` and `(1,0,1)` is just after the `p`. Build with `MDCPosition.of(1,0,1)`; `new MDCPosition(int)` still gives a top-level position. Positions compare in document order. For now copy, removal, insertion and range export only accept top-level positions: `getIndex()` throws `UnsupportedOperationException` on nested ones. `HieroglyphicText.isValidPosition` checks a nested position against the tree. `MDCMark` still follows edits at top level only.

## Cursor inside quadrats

Two caret granularities, `CaretGranularity.QUADRAT` (default) and `INNER`, set on `JMDCEditorWorkflow` and toggled in the Edit menu ("Move Cursor Inside Quadrats", `shortcut shift Q`, remembered in preferences).

In `INNER` mode, `cursorNext`/`cursorPrevious` (hence the arrow keys along the text) visit the stops computed by `PositionNavigator`: all top-level gaps, plus the interior gaps of quadrats (between rows `(q,h)`, between elements of a row `(q,h,e)`, between the signs of a ligature). Edge gaps of a container are *not* stops (they coincide with the enclosing gap), so a one-sign quadrat is still atomic.

Design choices:

- `MDCMark` keeps its top-level anchor, followed by the usual mark updater, plus an optional "inner tail" (rest of the path) and the top item it belongs to. The tail is dropped as soon as it stops being valid (any top-level insertion/deletion, or a change in the quadrat), so no nested mark tracking is needed yet.
- `MDCCaret.getInsertPosition()`/`getMarkPosition()`/`getMin/MaxPosition()` return the *top-level* position (just before the quadrat containing the cursor), so all editing code is unchanged and works on that position. `getInsertExactPosition()` gives the nested one. So, with the caret inside a quadrat, typing inserts *before* that quadrat, and the caret then goes back to top level.
- Drawing: `CursorLocator` (formerly `ViewDrawer.testAndDrawInnerCursor`) gives a thin line between two subviews of the container view (vertical in an `HBox`, horizontal between rows or signs of a ligature); the usual cursor is not drawn when the caret is inner.
- Mouse clicks still give top-level positions; scrolling follows the enclosing quadrat.

See todo 0072 for what remains (editing and selection inside quadrats, mouse, up/down between rows...).

## Cursor inside cartouches, sub-quadrats and complex ligatures

`PositionNavigator` now enters `Cartouche` and `SubCadrat` (through their `BasicItemList`), and `ComplexLigature` (stops between the group before, the main sign and the group after). A cartouche's content is a text in miniature, so *both edges* of a `BasicItemList` are stops (`<-A1-B1->` : `(0) (0,0,0,0,0) (0,0,0,0,1) (0,0,0,0,2) (1)`): they differ from the gaps outside the cartouche, unlike the edges of a quadrat, row or ligature. An empty cartouche has one stop.

`CursorLocator` locates these: edge gaps of a `BasicItemList` (vertical line in horizontal text, horizontal otherwise), and, for a `ComplexLigature`, a line cutting across the direction separating the two neighbouring parts.


## Cursor drawing is separate from view drawing

`ViewDrawer` no longer draws the cursor (nor keeps the caret in instance fields, except for the selection highlight). The cursor is now computed from the view tree and the caret's exact `MDCPosition`:

- `jsesh.render.draw.CursorLocator.locate(rootView, position, style)` descends the view tree along the position's parent path (checking at each step that the subview's model is the expected child), then looks at the subviews around the gap. It returns the cursor lines in the coordinate system used to draw the root view's subviews, with a "wide" (between top-level items) or "fine" (inside a quadrat) flag. There is no `Graphics2D` involved, so it is unit-tested (`CursorLocatorTest`).
- `jsesh.render.draw.CursorPainter.paint(g, renderContext, view, caret)` strokes it. `JMDCEditor` and `JMDCField` call `ViewDrawer.drawViewAndSelection(...)` (formerly `drawViewAndCursor`) and then `CursorPainter.paint(...)`.
- Empty text is no longer a special hack: it's the "no subview" case of the locator.
- `JMDCEditor.getCursorRectangle()` follows the inner cursor (scrolling), as it uses the locator's bounds when the caret is inner.
- Before the change, the top-level cursor was checked against 156 renderings (text variants x horizontal/vertical x LTR/RTL x all positions): the output is pixel-identical. Note that between two non-break items two lines are drawn (end of the previous view, start of the next), as before.

The selection highlight (`ViewDrawer.drawSelection`) could be moved to the same scheme later (it would also allow selections inside quadrats).

In columns, `CursorLocator` now draws a *single* horizontal line, halfway between the two quadrats around the gap (instead of one line at the bottom of the previous quadrat and one at the top of the next), so that the insertion point is predictable. The same goes for horizontal text. Two lines remain only when the neighbours are not parallel or not on the same row or column (line wrap, mixing alphabetic characters and signs in columns).

## Cursor inside absolute groups

`AbsoluteGroup` (signs placed explicitly, e.g. `n**x{{967,79,100}}**N5{{0,0,100}}`) is now navigable: the gaps between its signs (`(q, h, e, g)`, in group order, which is the drawing order) are stops with `CaretGranularity.INNER`. As signs may overlap, there is no gap to cut through, so `CursorLocator` draws a fine line along the *end edge* of the sign which precedes the gap (right edge in LTR, left in RTL), spanning that sign's height. The first and last gaps coincide with the gaps around the group, as for other containers.

## Editing inside quadrats

With `CaretGranularity.INNER`, typing a sign, Backspace and the new forward Delete (`edit.deleteForward`, `JMDCEditorWorkflow.doDelete`) now act at the exact cursor position instead of before the containing quadrat.

- `jsesh.model.InnerEdit` computes the edit on a *copy* of the top item holding the position, and the position where the cursor should be afterwards. The workflow then replaces the top item with the ordinary undoable top-level replacement: no nested undo command was needed, and undo/redo and view updates are unchanged. The price is that undo leaves the cursor at top level.
- The container decides how a new sign is combined with its neighbours: a gap between rows adds a row (`:`), a gap in a row adds an element (`*`), a gap in a ligature adds a sign (`&`), a gap in a cartouche/sub-quadrat adds a quadrat. Separators typed at an inner position are only consumed.
- After a deletion, empty rows/quadrats are removed, and a ligature left with one sign becomes this sign.
- `PositionNavigator.canonicalize` brings a position which is not a stop (edge of a row, of a ligature...) to the surrounding gap; it is used for the cursor after each edit.
- Not supported yet (the operation does nothing): `ComplexLigature` and `AbsoluteGroup` containers; glossary entries with several quadrats fall back to the old behaviour. Pasting, MDC insertion and sign modifiers still act before the containing quadrat.

## Editing scopes (cartouches, future zones) — step 1

Design: rather than extending `InnerEdit` container by container, the editor should work on the *current scope*: a sequence of quadrat-level items (the text itself, the content of a cartouche or sub-quadrat, later the content of a zone). The full workflow then applies inside a cartouche (grouping, paste, selection...), and zones (as container top items holding their own sequence) get the full editor for free. `InnerEdit` remains for the interior of a quadrat. Plan: (1) scopes + path-addressed undo commands, (2) marks following nested edits, (3) an `EditingScope` facade with local positions used by `JMDCEditorWorkflow`, (4) scope-confined selection, (5) zones.

Step 1 done:

- `jsesh.model.ItemSequence`, implemented by `HieroglyphicText` and `BasicItemList` (which only `accepts` `BasicItem`s: no line break in a cartouche).
- `jsesh.model.TextScope`: a scope as the path to its sequence (`ROOT` = the text); `TextScope.containing(text, position)` gives the innermost scope of a position, `positionAt`/`localIndexOf` convert between full positions and gaps of the scope.
- `InsertCommand`/`RemoveCommand` now hold a scope and gap indices, and resolve the sequence at do/undo time; `CommandFactory` and `HieroglyphicTextModel` got scoped overloads (`insertElementsAt(TextScope, int, List)`, `insertTypedElementsAt`, `replaceElement`, `removeElements`). The top-level methods are the `ROOT` case. View refresh needed nothing: nested changes already reach `MDCViewUpdater` as `ChildOperation`s.

## Editing scopes — step 2: marks follow nested edits

Decision: cartouches and zones are *scope* stops in both granularities (`QUADRAT` and `INNER`); only the interior of quadrats needs `CaretGranularity.INNER`. (Navigation will be adapted in step 3.)

`MDCMark` now keeps a full path instead of "top-level index + inner tail dropped at the first edit". A nested edit reaches the text as a chain of `ChildOperation`s, one per level. The mark follows the chain (looking children up by identity) to find the path of the modified element. Then, if the mark lies in this element (in a gap, or deeper inside a child):

- insertion: shifted if after the insertion point. At the insertion point, a mark in a gap follows its gravity, and a mark inside the child at that index is always shifted;
- deletion: shifted if after the removed range, brought to its start if in a gap inside it, and set to the gap of a removed child it stood inside;
- replacement: a mark inside the replaced child falls back to the gap before it.

Finally, an invalid position falls back to the top-level gap before its top item. Marks are purely structural: the result is a valid position, not necessarily a cursor stop.

Consequences:

- Undo/redo of scoped commands keeps the cursor in the cartouche (`ScopedUndoCaretTest`).
- A top-level edit no longer throws an inner caret back to the top level: the caret stays in its quadrat, which may have moved. The one place where the workflow relied on the old behaviour was the fallback of sign typing (a container where `InnerEdit` can't insert, e.g. an absolute group: the sign goes before the quadrat). It now calls `caret.snapToTopLevel()` first, so the cursor still ends up after the new sign. Other top-level commands used with an inner caret (paste, MDC insertion, modifiers) now leave the caret inside its quadrat. Step 3 will revisit them.
- `InnerEdit` edits are still applied as a top-level replacement of the quadrat, so undoing them still puts the caret before the quadrat. Moving them to path commands would fix that.

## Editing scopes — step 3: the editor works in the current scope

The whole editor now works inside cartouches and sub-quadrats as at the top level of the text: grouping with `*`, `:` and `&`, MDC insertion and paste, glossary entries, selections, grouping commands, sign and quadrat modifiers, word moves, Home/End...

- `jsesh.document.EditingScope`: a view of one scope of a `HieroglyphicTextModel` as if it were a whole text, with **local** one-level positions. It has the methods the workflow used on the model (`insertElementsAt`, `replaceElement`, `replaceElementBefore`, `removeElements`, `getTopItemsBetween`, `getItemBefore`, `insertMDCText`, line and page limits...). The edits go through the scoped undoable commands. Items the scope can't hold (a line break or a superscript in a cartouche) are ignored, and the method returns false.
- `MDCCaret`:
  - `getScope()` is the scope of the insertion point; with a selection, it is the innermost scope containing both ends (`TextScope.common`).
  - `getLocalInsertPosition()`, `getLocalMarkPosition()` and `getLocalMin/MaxPosition()` are positions in that scope. Without a selection, a cursor inside a quadrat gives the gap before it. A selection is rounded outwards, so it covers the whole items its ends lie in: selecting from inside a cartouche to outside it selects the whole cartouche.
  - `hasSelection()` and the top-level `getMin/MaxPosition()` follow the same rules (the latter are rounded at the top level).
  - `isInsertInner()` now means "inside a quadrat of its scope". A gap of a cartouche is not inner.
  - `moveInsert(delta, granularity)` replaces `moveInsertInner`, and `snapToScopeLevel()` replaces `snapToTopLevel()`.
- `JMDCEditorWorkflow`: every `hieroglyphicTextModel.X(caret.getInsertPosition()…)` became `scope().X(caret.getLocalInsertPosition()…)`. What stays top-level: Up/Down (they leave the cartouche, from the top-level position), Select All, and the MdC line field (`getCurrentLineAsString`/`setCurrentLineTo`: the line of the text containing the cartouche).
- `PositionNavigator.stops(text, top, granularity)`: with `QUADRAT`, the stops are the top-level gaps plus the gaps of nested scopes. So the arrows enter cartouches in both granularities; `INNER` adds the quadrat interiors. Moving left from inside a quadrat now goes to the gap just before it (the same as with `INNER`), not one quadrat further.
- `InnerEdit` lost its `BasicItemList` branch: the gaps of a cartouche are scope positions. It still edits the inside of a quadrat, including a quadrat in a cartouche.
- Known limit: `ViewDrawer` highlights a selection by top-level item, so a selection inside a cartouche is drawn as the whole cartouche.

## Drawing selections inside cartouches

A selection whose scope is nested (`MDCCaret.getScope()` not the root) is now drawn precisely: only the selected quadrats of the cartouche are highlighted, not the whole top-level quadrat.

- `jsesh.render.draw.SelectionLocator` computes the rectangles from the view tree only, like `CursorLocator`. It follows the scope's path down the views, takes the bounds of the selected subviews, and merges consecutive ones on the same row or column into one rectangle, so the space between them is covered too. The descent along a path is now shared: `CursorLocator.descend`.
- `ViewDrawer.drawNestedSelection` paints them after the text, in the root's subview coordinates (as `CursorPainter` does). The per-view top-level highlight is used only when the selection's scope is the root.
- A selection which leaves the cartouche is a root-scope selection, and still highlights the whole cartouche.
- Limit: the "same row" merge only checks that the rectangles overlap along one axis. For a future zone with several lines, two quadrats placed one above the other in horizontal text would be merged. The text orientation will be needed there.
- Tests: `SelectionLocatorTest` (geometry) and `NestedSelectionRenderingTest`. The latter renders headless, counts blue pixels against a cursor-only baseline, and saves its images in `build/test-images/selection-*.png`.

## From static helpers to objects (cursor, selection, inner edits)

The cursor and inner-editing work had produced five classes made only of static methods: `CursorPainter`, `CursorLocator`, `SelectionLocator`, `InnerEdit` and `PositionNavigator`. Reviewed as OO design, the problems were: missing objects (the same group of parameters passed around everywhere, and an anemic `Descent` record surrounded by static functions which belonged to it), `instanceof` chains over the model classes in four places, an "ask, then act" cursor painter, and hand-made `int[]` path arithmetic.

The rule used to decide where each kind of behaviour goes:

- **Model knowledge goes on the model classes, as ordinary polymorphism.** Editing a container and navigating it are model concepts:
  - `InnerEditable` (implemented by `Cadrat`, `HBox`, `Ligature`) has `insertSignAt`, `disappearsWhenEmpty` and `simplifyElementAt`;
  - `HorizontalListElement.simplified()` (a one-sign `Ligature` gives its sign);
  - `ModelElement.isNavigable()` and `edgeGapsAreStops()` (true for `BasicItemList`);
  - `ModelElement.getDescendant(int...)`.
- **Rendering knowledge about model classes goes through double dispatch.** The model must not know about views, so the cursor shape per container kind is a `ModelElementVisitor` (`CursorLocator.ContainerCursor`), with one method per kind.
- **What used to be static functions plus their parameters became objects:**
  - `PlacedView` (package-private) is a view plus its transform to the root. It has `child`, `follow`, `childBounds` and `toRoot`, and is shared by `CursorLocator` and `SelectionLocator`.
  - `CursorShape` (formerly `CursorLocator.Location`) paints itself. `CursorPainter` is gone.
  - `new CursorLocator(style)` and `new SelectionLocator()`.
  - `new PositionNavigator(text)`. A package-private constructor makes the text look as if one top item were replaced; `InnerEdit` uses it to canonicalize the cursor in its edited copy.
  - `new InnerEdit(text, position).insertSign(sign)`, `.deleteBefore()` and `.deleteAfter()`. Each operation works on a fresh `Draft`, a private inner class holding the copied top item.
- `MDCPosition` gained `child`, `parent`, `withLastIndex` and `surroundingGap`, so paths are no longer edited by hand.

Pure geometry on value types (`mergedLine`, `overlap`, `sameRow`) stays as private static functions: there is no state or type-dependent behaviour in them.

## Cursor geometry: second pass (2026-10-20)

Compared what was built with an earlier, more ambitious plan, and took its better ideas, with one exception.

- **Mirroring in one place.** The right-to-left formula `internalWidth - x - width` was in four places (`PlacedView` and three in `ViewDrawer`). It is now only in `MDCView.layoutToDrawing(Rectangle2D)`, and `MDCView.getSubViewBounds(i)` uses it. A view without a direction counts as left-to-right.
- **One entry point, bound to its data.** `new TextGeometry(rootView, style)` with `cursorAt(caret)`, `cursorAt(position)` and `selection(scope, start, end)`. `CursorLocator` and `SelectionLocator` are now package-private and are built on a `PlacedView`, so `rootView` is no longer passed with every call. `TextGeometry` is the natural future home of `ViewDrawer.getPointForPosition`, `getRectangleAroundPosition` and `getPositionForPoint`.
- **Shapes in the caller's coordinate system.** `PlacedView.root` now starts from the root view's own transform. `CursorShape.paint(g, style)` and the new `SelectionShape.paint(g, color)` need no view, and `CursorShape.bounds()` is in the same system as the rest of the editor.
- **Cursor direction from the geometry, not from the container class.** The earlier plan wanted `Layout` to record a "child arrangement" enum on each view. I didn't do it. The arrangement is decided in several places (`Layout`, `QuadratLayout`, `TextRun`, the ligature table), and an enum would be a second record of the layout that could drift from it. The layout's real output is the subview geometry, so the cursor now reads it: subviews apart along x only get a vertical line, apart along y only a horizontal one, and otherwise the line cuts across the direction in which the centres are farthest apart. The `ModelElementVisitor` is gone, and so are `render.draw`'s imports of `HBox`, `ComplexLigature`, `AbsoluteGroup` and `BasicItemList`. Two model questions remain: `edgeGapsAreStops()`, and a new `placesChildrenFreely()` (true for `AbsoluteGroup`, where a gap is an order rather than a place). This fixed a bug: ligatures whose signs are side by side (`i&i`) used to get a horizontal line.
- **Model side.**
  - `ModelElement.isCursorStop(gap, granularity)` is the one definition of a stop. It was duplicated in `PositionNavigator`.
  - `TopItem.getGapContainer(position)` and `TopItem.canonicalize(position)` work on a top item, even a copy not yet in the text. This removed the "text with one top item replaced" constructor of `PositionNavigator`, which `InnerEdit` needed only for that.
- **Not done:**
  - `InnerEdit.at(...)` returning an `Optional`. It gains nothing, since each operation already returns one.
  - A `removeChildAt` on `InnerEditable`. `ModelElement.removeChildAt` is protected, and `InnerEdit` also needs to remove from containers which are not `InnerEditable`.

## Inside and outside cursor positions at the edges of rows and quadrats (2026-10-20)

Before this, the first and last gap of a row (`HBox`) or of a quadrat (`Cadrat`) were not cursor stops: `TopItem.canonicalize` folded them into the gap around the container. The cursor at the end of `p*t` was thus the gap between quadrats, and nothing could be appended to the row.

Now they are stops of their own, distinct from the surrounding gap: the cursor *inside* adds to the container (an element to the row, a row to the quadrat), the one *outside* adds a quadrat.

- Model: `ModelElement.edgeGapsAreInnerStops()` (true for `HBox` and `Cadrat`) is the INNER-only counterpart of `edgeGapsAreStops()`; `isCursorStop` uses it. `ModelElement.stacksChildren()` (true for `Cadrat`) tells the cursor drawing which way the edge line goes. `InnerEdit` and `canonicalize` needed no logic change: `insertSignAt` already accepted the edge gaps, and canonicalize stops climbing at any stop.
- Drawing: `CursorLocator.edgeLine` is shared with the lists of quadrats; it takes the axis as a parameter.
- Decision: ligatures are **not** included. Their layout (stacked, side by side, diagonal) makes the edge ambiguous, and the same two methods can be overridden later if wanted.
- Cost: a one-sign quadrat has four inner stops, so crossing a quadrat with the arrow keys takes more presses in INNER mode. INNER is opt-in.
- Backspace and Delete at an edge do nothing (nothing to delete on that side), rather than reaching the neighbouring quadrat.

## Mouse clicks enter cartouches, not quadrats (2026-10-20)

`TextGeometry.positionAt` only returned top-level positions, so a click in a cartouche put the cursor before or after the whole cartouche. It now returns positions of the cartouche's content.

- Which sequences a click can enter: those for which `isCursorStop(0, CaretGranularity.QUADRAT)` holds, i.e. exactly the ones the cursor reaches with the arrow keys at the default granularity. No new predicate; zones will come for free if they are `ItemSequence`s with the same property. A cartouche inside a sub-quadrat is not entered.
- Decision: a click never goes *inside* a quadrat, even in `INNER` mode. It would be more disturbing than useful; it resolves to the gap before or after the whole quadrat.
- Code: the hit test moved from `TextGeometry` to the package-private `PositionLocator` (sibling of `CursorLocator` and `SelectionLocator`). `PlacedView` now knows its model path, and can map a point back to its local system.
- Nested sequences are a single row: points between quadrats or in the margin go to the nearest gap. The top-level logic (end of line, end of text) is unchanged.
- The click region of a cartouche's content is its contents view; the frame counts as the cartouche itself. Widening it is easy if it proves too strict.

## JavaScript port, phase 0-1: parser, model, writer (2026-10-23)

Start of the TypeScript port (`jsesh-js/`, npm workspaces, Vite + Vitest). Goal: display JSesh texts on the web, then a palette, then area and field editors, usable with Vue, React or no framework (Web Components over a framework-free core).

- `jsesh-js/packages/core` (`@jsesh/core`) ports the lexer (`MdcLexicon`/`MdcLexer`), the parser (`MDCParser`), the AST, the model, `AstModelBuilder`, `MdCModelWriter`, the `++JSesh_` header and `DocumentPreferences`. Java names and structure are kept so both sides can be compared.
- The TS AST has the shape of the Java records (`nodeType` = record name without `Ast`), so Java ASTs serialised as JSON compare directly.
- New Gradle module `jseshJsExport`: `./gradlew :jseshJsExport:exportAll` writes golden fixtures into `jsesh-js/fixtures/generated` (gitignored): lexer symbols, ASTs and written MdC for 128 snippets (taken from the parser/lexer/writer tests) and for the 195 `.gly` files of `jsesh-texts`.
- `cd jsesh-js && npm test`: lexer, parser, writer and corpus round trip all match Java (774 tests).
- Lesson: `mdwlexer` breaks ties by the **ordinal of the token type** (`MdcTokenType`), not by the order of the `rule(...)` calls. In `MdcLexicon`, `UNKNOWN` is registered before `COMMA`, yet `,` lexes as `COMMA` in the initial state, because `COMMA` comes first in the enum.
- The parser accepts `@zone`, `@quadrat` and `@insert` as Java does (the model builder drops zones and rejects `@insert`, as Java does).
- Java quirk noted, kept as is: `ModifiersList.setAngle` normalises its parameter instead of the stored angle after the modulo, so negative angles stay negative.

## JavaScript port, phase 2: displaying texts (2026-10-23)

- `@jsesh/core` now ports the layout (`MDCView`, `ViewBuilder`, `Layout`, `QuadratLayout`, `LineLayout`, `ColumnLayout`, `Zone`, `TextRun`, `JSeshStyle` and its parts, `CartoucheSizeHelper`) and the drawing (`ViewDrawer`, `DefaultElementDrawer`, the cartouche drawers, the philological symbol drawers), which writes SVG. `float` fields and computations are rounded with `Math.fround`, so that sizes match Java's.
- New package `@jsesh/glyphs`: the font, exported by `./gradlew :jseshJsExport:exportGlyphData` from the embedded fonts (JSesh's, then Gnutrace): `glyph-index.json` (size and ligature zones of 6,963 signs, computed by `HieroglyphDrawer`, phonetic codes, the tksesh ligature catalogue) and one shape file per sign. Layout only needs the index; shapes are loaded when drawn. File names escape uppercase letters (`A1` → `_a1.json`) because macOS file systems ignore case.
- New package `@jsesh/elements`: `<jsesh-text>` and `autoRender()` (the latter is compatible with the `.hieroglyphic-text` spans of the `jsjseshsample` prototype).
- Layout fixtures: `exportFixtures` also writes the view tree built by `ViewBuilder` for the test snippets (six styles: default, right to left, columns, columns right to left, centered, justified) and for the corpus (with each document's preferences), with the text measures Java made. The TS tests replay these measures, and compare the view trees: all 753 match.
- Lesson: path coordinates rounded to 0.01 were enough for drawing, but not for the size of rotated signs (computed from the rotated outline): 3 decimals are needed.
- `exportPictures` draws the test texts with `MDCDrawingFacade`; `jsesh-js/examples/compare` shows them next to the port's drawings.
- Java quirks noted, reproduced in the port:
  - vertical cartouches (and circular enclosures) compute the loop control points from `cartoucheLineWidth / 3` instead of `cartoucheLoopLength / 3`;
  - philological groups (tksesh reading of `[[ ]]`) draw `??` for minor additions and dubious readings (`LexicalSymbolsUtils.getStringForPhilology` has no string for them).
- Java quirks noted, *not* reproduced:
  - small body signs: `DefaultElementDrawer.drawSign` compares `heightOfA1 / graphicDeviceScale` (font units divided by the device scale) with `smallBodyScaleLimit`, so the small body font is used on high-resolution screens and not when signs are small. The port never uses it;
  - `MDCDrawingFacade.getScale` divides the cadrat height by the height of A1 in font units (17.78) rather than by `standardSignHeight` (18). In the port, `cadratHeight / standardSignHeight` is the scale.

## Soft line wrapping (2026-10-27)

- `GeometrySpecification.wrapWidth` (layout units, margins included; 0 = no wrapping) is the layout input. `LineLayout` flushes the current `Zone` when the next element (or alphabetic run) would overflow `wrapWidth - 2 * leftMargin`. No view is added: subview index still equals model child index, so `MDCViewUpdater`, carets and selections are unaffected. Columns are not wrapped.
- Never split: a kerned group (no wrap before an element kerned to the previous one), an alphabetic run. An element wider than the line is placed alone. With `justified`, only soft-wrapped lines are stretched (to the wrap width); lines ending at a real break are not.
- View level: `JMDCEditor.setWrapToComponentWidth` (not part of the style, so not saved, exported or copied). The editor is now `Scrollable` and tracks the viewport width in this mode; `getDisplayRenderContext()` adds the wrap width (component width / scale) for the editor's own view only. Used by the sign palette's description, and by View > Wrap Lines (`ToggleWrapLinesAction`, remembered in the preferences).
- To make it a document feature: add a `DocumentPreferences` field and map it in `DocumentPreferencesStyleConverter`; layout needs no change.
- Hit tests: `PositionLocator` and `TextGeometry.areaAround` no longer assume that a row ends with a break item.
- Known limitation: Up/Down/Home/End are model-based and treat a wrapped paragraph as one line.

## View > Show Line Breaks (2026-10-28)

- With soft wrapping, a line end may be a real `LineBreak` or just a wrap, and nothing showed which. New editor-only option, like the kerning marks: `ElementDrawer`/`ViewDrawer`/`JMDCEditor.setShowLineBreakMarks`, menu action `ToggleLineBreakMarksAction` (`view.toggleLineBreakMarks`, per window, not saved). Off by default, so printing and exports never show it.
- `DefaultElementDrawer.visitLineBreak` draws a small return arrow after the last sign of the line, in the cursor colour. It follows the text direction (mirrored for right-to-left) and is transposed for columns. Wrapped lines have no `LineBreak`, hence no mark.
- Not ported to `jsesh-js` (the port only has `showKerningMarks`).
- Known limitation: the mark lies outside the (zero-width) view, so it may be clipped at the right edge of the widest line.

## Soft line wrapping ported to `jsesh-js` (2026-10-29)

- `geometry.wrapWidth` (0 = off), `LineLayout` wrapping (elements, and runs of text cut after spaces/punctuation, or anywhere in a word wider than a line), `TextRun.partWidth/layoutOffsets(from, to)/canBreakAfter`: ports of d0fe3883, line by line. Only soft-wrapped lines are justified when wrapping.
- `zoneStyle` now sets `wrapWidth` to the zone's width for horizontal zones with a `width`, and to 0 otherwise (as `Layout.zoneRenderContext`): a `%zone[width=…]` wraps its content, and a zone never inherits the text's wrapping width. Before, the content of a zone with a width overflowed.
- Fixtures: `wrapped` and `wrappedJustified` layout variants (`ExportFixtures.WRAP_WIDTH` = 150) and wrapping snippets in `ParserCases`; `core/test/wrap.test.ts` for the zone cases.
- Editor: `<jsesh-editor wrap-lines>` (`EditorView.wrapLines`) wraps to the surface's width (`clientWidth` / scale) and re-lays out on resize (`ResizeObserver`); `scrollbar-gutter: stable` keeps the scroll bar from changing the width. Like Java's `setWrapToComponentWidth`, it is not part of the style. The JS editor's `positionAt` picks the nearest item, so it didn't need the end-of-row fix of `PositionLocator`. Not done: `<jsesh-text>` has no such attribute (use `jseshStyle.geometry.wrapWidth`).

## Unwrap Zone (2026-10-30)

- Text ▸ Zone ▸ Unwrap Zone (`ActionsID.UNWRAP_ZONE`, `JMDCEditorWorkflow.unwrapZone`): the reverse of Wrap in Zone. It replaces the innermost zone around the cursor with its content, in one undoable step; the cursor stays at the same place in the content. Like Edit Zone Settings, it does nothing when the cursor is outside a zone (so a zone selected from the outside is not unwrapped).
- The zone's own colour/shading state (`TopItemState`) is dropped with it.

## Technical glossary (2026-11-05)

- New `00_Documents/documentation/technical_glossary.md`: the words of JSesh which are easy to misunderstand, by domain (line wrapping and pages, text and model, parsing, signs and fonts, rendering, editor, project). First entries: hard line break vs soft wrap, the sources of the wrap width (page, zone width, `wrapWidth`, editor window), and why *Wrap in Zone* has nothing to do with them.
- Linked from `CLAUDE.md`, from `programmer_documentation.md` §4 and from the javadoc of `GeometrySpecification#isWrapping` and `JMDCEditor#setWrapToComponentWidth`. Documentation only: no code change.

## Optional lone sign fitting (2026-11-06)

- In a quadrat, a low broad sign alone on its line (a lone `n` in a column) is enlarged to the quadrat width (`QuadratLayout.fitLoneSignsToColumnWidth`). This is now optional: `LayoutOptions.fitLoneSigns`, document preference `JSesh_fit_lone_signs` (`DocumentPreferences.isFitLoneSigns`, `true` by default and for documents without the property, so their layout doesn't change), checkbox in the drawing preferences.
- Zones: `ZoneParameters.fitLoneSigns` (`Boolean`, `null` = inherited), written `%zone[fitsigns=yes|no]`; any other value is ignored (inherited). Zone settings dialog: a combo *(inherited)* / Yes / No.
- Ported to `jsesh-js` (`LayoutOptions.fitLoneSigns`, `ZoneParameters.fitLoneSigns`, reader, writer, `zoneStyle`). Fixtures: three `fitsigns` cases in `ParserCases`.
- The fitting also applies to stacked quadrats in lines (the sign is widened to the widest line of the quadrat); the option covers that case too.

## Document preferences and zone options reorganised (2026-11-06)

- One vocabulary for the document and for zones: `jsesh.model.LayoutSetting` (the only place where the names are written) and `TextLayoutSettings` (values, unset = inherited). `layout`, `dir`, `quadratheight`, `quadratwidth`, `signheight`, `linegap`, `columngap`, `quadratgap`, `columnquadratgap`, `cartouchelinewidth`, `textbaseline`, `fitsigns`, `limitquadratwidth`, `centresmallsigns`: same names and values in `%zone[...]` and in the header (`++JSesh_linegap 50 +s`).
- One absolute length: the **unit** of the document (height of a quadrat, points, `JSesh_unit`, `GeometrySpecification.unit`). The other lengths are percents of it, as in zones, so changing it scales the whole document. The page and the small body limit stay in points.
- Gaps named by role, with a fixed meaning. `lineSkip` used to be both the space between lines and between the quadrats of a column: the latter is now `GeometrySpecification.columnQuadratSkip` (`ColumnLayout`, tab gap in columns). **Change for zones**: in `%zone[layout=columns,...]`, `linegap`/`quadratgap` used to mean the column gap / column quadrat gap; they now always mean the line gap / quadrat gap of lines (use `columngap`/`columnquadratgap`). Not converted: zones only appeared in the 9-alpha.
- `%zone[scale=N]`: the content is laid out at full size and its view is `reScale`d; the zone's lengths are in its own quadrats. To draw the content of a zone in the style it was laid out in (sign height, cartouche lines...), `ViewDrawer` (and the JS `SvgViewDrawer`) now switch to the zone's context (`JSeshRenderContext.forZone`, moved out of `Layout` so that `render.draw` doesn't depend on `render.layout`).
- `DocumentPreferences` is now an explicit immutable record (no more reflection / `@SaveAbleProperty`); the header is `jsesh.io.document.DocumentHeaderCodec`, `JSesh_Info 2.0`. Old headers (no `JSesh_unit`) are converted without loss: old max quadrat height = unit, lengths divided by it, missing lengths take their old default *in points*. The old keys are still written (`WRITE_LEGACY_KEYS`) so that 8.x can read new files. The user's default preferences (`JSeshStyleHelper`) use the same codec, so old preferences are read; same scope as before (no orientation, direction or page).
- UI: drawing preferences dialog (unit + percents, generated from `LayoutSetting`), zone dialog (all shared settings, `scale`, `tabgap`). Labels `layoutSetting.*`, `zone.scale`, `zone.tabGap`, `drawingPrefs.documentUnit`; obsolete ones removed.
- Check: the JS port, unchanged fixtures, laid out the 195 corpus documents identically with the converted headers (only the zone fixture using `linegap` in columns changed, as intended). JS ported (`model/layout-settings.ts`, `layoutSettingsChanges`), new fixtures cases for the settings and `scale`.

## Horizontal rules, `textWidth` and `textHeight` removed (2026-11-07)

- `GeometrySpecification.textHeight` was never read; `textWidth` only gave the width of the view of a rule `{lA,B}`. Both are gone (Java and JS). No document or preference file ever stored them (`DocumentHeaderCodec` ignores unknown keys; a test checks it).
- A rule is now as wide as the available width: one quadrat (`maxCadratWidth`) at least; in a page or a zone with a width, the usable width (`Layout.visitHRule`); otherwise the width of the longest line of the text (`LineLayout.fitRules`, once all the lines are known). It is drawn across its view: the positions `A,B` of the rule stay in the model and in the written MdC, but are not used. Mirrored in `jsesh-js`.
- **Compatibility break (same day):** `A,B` are now percents of the rule width (`{l0,100}` across the text, `{l10,90}` with 10 % on each side), instead of tab units. Clamped to 0–100 and ordered (`HRule.startFraction()`/`endFraction()`, mirrored in JS), so old files still draw a line inside the text, but not at the same place.
- In right-to-left text (document or zone), the percents start from the right edge: `{l0,50}` goes from the right edge to the middle (`DefaultElementDrawer.visitHRule`, `svg.ts`).
- Not handled: a rule placed after other elements on the same line (it takes what is left of the text width); rules in columns (one quadrat).

## Logical arrow keys (2026-11-07, branch `simple-arrow-keys`)

- The arrows are no longer geometric. Right = forward in the text, Left = backward, Up/Down = previous/next line (or column), whatever the direction (LTR/RTL), the orientation and the zones around the cursor. `JMDCEditorWorkflow.cursorHorizontally` and `zoneBoundaryTarget` are gone; `GoLeft/GoRight/GoUp/GoDownAction`, `MoveByWordAction` and `ExpandSelectionAction` use `cursorNext/cursorPrevious/cursorUp/cursorDown`.
- One *global* user setting, `jsesh.ui.editor.ArrowKeyPreferences` (java.util.prefs, read at each key press), swaps Left and Right (Right = backward) for users used to right-to-left writing. Panel: "Other preferences" (labels `otherPrefs.arrowKeys.*`).
- JS port: `EditorSession.moveKey` follows the same rule (`rightArrowIsForward`, default true). Up/Down still do nothing there (no line navigation yet).

### Arrow key mode chosen in the toolbar (same day)

- The global swap was too coarse: logical arrows are good at text boundaries but awkward inside R2L or columnar text. Each editor now has an `ArrowKeyMode` (direction LTR/RTL x orientation lines/columns, default LTR + lines), set by two combo boxes in the document toolbar (`JSeshViewComponent`, wired in `JSeshViewCore.changeArrowKeyMode`). It never follows the text automatically. `JMDCEditor.moveByArrowKey` applies it; `ExpandSelectionAction` and `MoveByWordAction` use it too (word moves: direction only).
- `ArrowKeyPreferences` now only stores the default direction for new windows (key `arrowKeys.defaultDirection`; the former `arrowKeys.rightIsForward` is still read if the new key is absent).
- JS port: `EditorSession.arrowDirection` / `arrowOrientation` replace `rightArrowIsForward`; the Vue toolbar has no selector yet, and changing line/column with the arrows is still unsupported.

### Arrow key policies (2026-11-08)

- The choice between the four options (visual arrows; logical, fixed; logical with toolbar selectors; cursor kept inside a zone, with keys to change zone) is still open. To keep it open without merge conflicts, the arrows now go through an `ArrowKeyPolicy` (`jsesh.ui.editor.arrows`): the move actions (`GoLeft/Right/Up/DownAction`, `ExpandSelectionAction`, `MoveByWordAction`) only call `editor.getArrowKeyPolicy()`. `ArrowKeyMode` and `ArrowKeyPreferences` moved there; `JMDCEditor.moveByArrowKey`/`getArrowKeyMode` were replaced by `getArrowKeyPolicy`/`setArrowKeyPolicy` (property `arrowKeyPolicy`).
- Policies (`ArrowKeyPolicies`, chosen in "Other preferences", new windows only): `VISUAL` (the JSesh 9.0 behaviour; `cursorHorizontally`/`zoneBoundaryTarget` moved from `JMDCEditorWorkflow` into `VisualArrowKeyPolicy`), `LOGICAL_FIXED`, `LOGICAL_SWITCHABLE` (default). Option 4 is not written; `ArrowKeyPolicy.moveToZone` is the hook for it.
- Toolbar selectors moved to `jsesh.jhotdraw.documentview.ArrowKeyControls` (one line in `JSeshViewComponent`, nothing left in `JSeshViewCore`); shown only for `LOGICAL_SWITCHABLE`. Labels grouped in one commented block of `labels*.properties`.
- JS port: `EditorSession.arrowPolicy` (`LogicalArrowKeyPolicy`, the default, or `VisualArrowKeyPolicy`, in `arrows.ts`) replaces `arrowDirection`/`arrowOrientation`. Arrow tests in `test/arrows.test.ts`.
- `.gitattributes`: the journal is merged with `merge=union` (append-only file).

## Zones which fill their line (2026-11-08, todo 0156)

- `%zone[fill=yes]`: the zone takes the free space of its line in its parent, along the parent's lines (width in lines, height in columns: named by role, like the gaps). Several fill zones on a line share it equally (TeX `\hfill`, CSS `flex-grow`). `fill` wins over `justify`/`center`/`end` (the line is full). Ignored with a fixed `width` (`height` in columns), in tabbed lines, and when line alignment is ignored (editor *Wrap Lines*). Cartouches: not done (and todo 0165 for size groups).
- Two passes. The bottom-up layout knows the free space only at the end of the parent's layout (`FillLayout`, called from `LineLayout`/`ColumnLayout.endLayout` after the tabs, before the alignment). The zone's content is then **rebuilt from the model** (`Layout.fillZone`, through a sub-view builder given by `ViewBuilder`) as if the zone had that length as `width`. Rebuilding rather than re-laying existing views: correct by construction (rules, alignment, last tab cell, nested fill zones), at the cost of building fill zones twice.
- `MDCView.naturalLength` keeps the natural size, so that the editor's `reLayout` after an edit (`MDCViewUpdater`) places the zone at its natural size before filling it again (`FillLayout.prepare`/`finish`); otherwise a previous fill would change where lines wrap.
- Zone dialog: *Fill the line* checkbox (`zone.fill`). Mirrored in `jsesh-js` (`FillLayout`, `Layout.fillZone`, `zoneStyle` with forced lengths), with fixtures in `ParserCases`.

## Running variant and running lacuna (2026-11-08, todo 0166)

- New top item `RunningAnnotation` (kind `HAPLOGRAPHY` or `LACUNA`, `jsesh.sharedvocabulary.RunningAnnotationKind`): `%haplography[size=N]` (solid line, arrow at each end) and `%lacuna[size=N]` (dashed line). `size` is a percent of a quadrat, or `fill`. Written with `size` always explicit.
- Spelled with `%`, not `@` as in the todo: `@` is the prefix of user sign codes (`MdcLexerTest.atPrefixIsLeftToUserSigns`), `@haplography` would be a sign.
- The legacy `^-..-..-^` and `?-..-..-?` (the marks `^` and `?` were dropped toggles until now) are one lexer symbol (`MdcTokenType.RUNNING_HAPLOGRAPHY`/`RUNNING_LACUNA`, strict pattern: same mark at both ends, one or more `.`/`..` between `-`, complete); size = 50 per dot. The symbol is a `HAPLOGRAPHY`/`LACUNA` `MdcSymbolCode` valued with the size, and the parser makes it the option `size=N`, so both spellings give the same AST. Anything which doesn't match the pattern is read as before. `A_demonstration_of_the_mdc.gly` and `mdcv9.gly` contain such forms: their rendering changes.
- Layout: `Layout.visitRunningAnnotation` (length = percent x unit, natural length 0 and `isFilling()` for `fill`). `FillLayout` now also lengthens non-zone filling views (`resize`), and takes into account that the invisible annotation is preceded by a gap (`overhang`). `LineLayout`/`ColumnLayout` give a filling view its gap even at length 0.
- Fill and tabs: `FillLayout.fillCell`, called by `TabLayout.apply` (new constructor argument), makes the annotation take the rest of its tab cell (up to the next stop minus the gap; the last cell up to the end of the table). The annotation doesn't push the stop (length 0). `fill` *zones* are still ignored in tabbed lines. The view is removed from `laidOutLengths`, or `FillLayout.finish` would shrink it back.
- Drawing: `DefaultElementDrawer.visitRunningAnnotation` (fine stroke, arrow heads of a fifth of a quadrat, dashes for the lacuna, axes swapped in columns). No editor command, no UI.
- **JS port** (2026-11-09, todos 0166 and 0167). The port now knows the running annotations: lexer (`runningLine`, the legacy forms are one token each), AST, parser, `RunningAnnotation` model, builder, writer, `LayoutAux.visitRunningAnnotation`, `FillLayout` (`fillCell`, `overhang`, `resize`), `TabLayout` (with the `FillLayout`), SVG drawing; cases added to `ParserCases` (so the view trees are checked against Java's), and unit tests in `core/test/running-annotation.test.ts`. The corpus documents which contain `^-..-^` are read as annotations in both versions. Not ported: `FillLayout.prepare` is there, but the JS layout builds its views afresh (no `reLayout`), so the "laid out again after an edit" cases of the Java tests have no JS counterpart.
- **Tabs in the JS editor** (todo 0167): `TabLine` (`core/src/model/tab-line.ts`), `showTabs` (SVG option, `EditorView.showTabs`, `<jsesh-editor show-tabs>`: blue mark and stop index, as `DefaultElementDrawer.visitTab`), and the commands `insertTab`, `moveTabToNextStop`, `moveTabToPreviousStop`, `setTabAlignment` (`EditorSession`, forwarded by the element; the pure part is in `editor/src/tabs.ts`). **Limit:** the JS cursor stays at the top level, where `%tab` is ignored by the layout, so the commands have no visible effect until the editor can enter a zone. No keyboard shortcut yet.

## Quadrat width limit and uniform scaling (2026-11-10, todo 0077)

- `limitquadratwidth` did two things: it limited the width of the quadrats in lines, and it chose an algorithm (each hbox scaled to the maximal width, then the quadrat to the maximal height). Split into `honourmaxquadratwidth` (renamed, on by default, also for new documents) and `uniformquadratscaling` (new, off by default). Layout settings, `LayoutOptions.honourMaxQuadratWidthInLines`/`uniformQuadratScaling`, labels, JS port. No compatibility with the old name: a header or zone which still has `limitquadratwidth` has it ignored.
- Uniform mode (`QuadratLayout`): no hbox is scaled; the factor `min(1, maxWidth/w, maxHeight/h)` is computed on the **natural** size, then the padding to the line height (or to the column width) is expressed in unscaled units (`maxHeight / scale`), and `reScale(scale)` ends the method. So a wide but low quadrat is still as high as a line after scaling. Same in the kerning-lines branch. Exclusions in lines are unchanged (flat quadrats, wide quadrats).
- `DocumentHeaderCodec`: the old-format keys are not written (nor read) for settings which have no old key (`uniformquadratscaling`).
- Default style fixtures changed (the new default limits the width in lines); layout variants `uniformScaling`, `columnsUniformScaling` and `noWidthLimit` added, with the Java/JS view trees compared. `QuadratLayoutTest` is new.

## Signs embedded in a document (2026-11-10, todo 0130)

- A document can carry its own signs, drawn by the user (`sign1`, `sign2`...): `jsesh.document.embeddedsigns` (`EmbeddedSign`, `EmbeddedSignList`, owned by `MDCDocument`, **not** by `DocumentPreferences`, which `setJSeshStyle` rebuilds from the style). Header: `++JSesh_embedded_sign_sign1 <variantOf|-> v0 <base64 description|-> <gzip+base64 svg> <gzip+base64 rendering> +s` and `++JSesh_max_embedded_sign_id N +s` (`EmbeddedSignsHeaderCodec`); numbers are never reused. `v0` is the version of the storage format of the sign (`FORMAT_VERSION`): the fields after it depend on it, and a sign in an unknown version is skipped with a warning, so the format can change later. Codes were first `SIGN1`...; changed the same day to `sign1`..., easier to type (the lexer reads both as ordinary codes, and `getCanonicalCode` keeps unknown codes as they are). The full format is in `00_Documents/documentation/embedded_signs.md`. A document with signs is always saved as `.gly` (`prepareForSaving`).
- The **original SVG file** is stored, byte for byte (`EmbeddedSign.svg` is a `byte[]`, so a Latin-1 file isn't damaged), and exported as is. JSesh reads it as a user-folder sign (`SVGSignSource`, 1800 → 18). First version stored a normalized SVG (`ShapeChar.exportToSVG`, 2 decimals only); changed the same day, to keep the user's file.
- The JS port can't read arbitrary SVG (porting `SVGSignSource` and `LigatureZoneBuilder`, whose exact `Area` intersections have no JS equivalent, would be long and drift). So each sign line also carries a **rendering cache**, `EmbeddedSignShapes.renderingData`: `{"w","h","d","zones"}` JSON, 4 decimals, zones computed by `LigatureZoneBuilder` when the file has none (what `SVGFontHieroglyphDrawer` computes at draw time). Recomputed by Java at each writing, ignored when reading. Both fields are plain base64, **not compressed**. They were gzipped at first (measured on 4 signs: original 7–9.5 KB → 2.9–4 KB in base64), and the gzip was dropped the same day: a factor of ~3 on a few signs doesn't matter for a `.gly`, whereas plain base64 can be recovered by anyone with `base64 -d`, and the JS port no longer needs the asynchronous `DecompressionStream` (so `layOutTextSync` draws embedded signs too). Fill rule: nonzero, as for user-folder signs (`SVGSignSource` ignores `fill-rule`).
- Drawing and typing: `EmbeddedSignShapeRepository` (re-bindable to another list) in front of the global fonts, in a `CompositeHieroglyphShapeRepository` built **per view** by `JSeshViewCore` (with `detach()` on dispose, so the global repository doesn't keep closed views alive). `EmbeddedSignPossibilityRepository` decorates the possibility repository: a sign is proposed for its "variant of" code, and for any typed code whose list already proposes that code (`mn` → `Y5` → the `Y5` variant).
- Exports: `EmbeddedSignShapeRepository.find`/`usedIn` get the signs from the render context, so the MdC embedded in PDF/RTF carries the signs it uses (without adding a third component to the `JSeshRenderContext` record).
- "Unsaved changes": the text model's undo state doesn't see the signs; `JSeshViewCore` keeps an `embeddedSignsModified` flag, combined in `JSeshView.updateViewData` and reset by `markChangesAsSaved`. Sign edits are not undoable.
- UI: Text > *Add Text-Specific Sign from SVG...* (inserts it), Text > *Text-Specific Signs...* (a **modal** dialog, `jsesh.ui.widgets.embeddedsigns.EmbeddedSignsDialog`: add, insert, edit, remove with a warning giving the number of uses, export), File > Export > *Export Text-Specific Signs as SVG...*. Modal on purpose: a view can load another document, and a floating window would keep showing the old one. No shortcuts.
- JS port: `document/embedded-signs.ts` (codec, `MdcDocument.embeddedSigns`; the encoded fields stay as they are, and are decoded by `embeddedSignSvg`/`embeddedSignRendering`; `EmbeddedSignGlyphProvider` decodes a sign the first time it is needed, synchronously, without `loadShapes`), `render/embedded-glyphs.ts` (`EmbeddedSignGlyphProvider`, `withEmbeddedSigns`, used by `layOutText`/`renderToSvg` for documents). Fixture `embedded-signs.json` (`ExportFixtures.exportEmbeddedSigns`; not in the corpus, which ships with the application), checked in `core/test/embedded-signs.test.ts`. The JS editor doesn't keep headers at all, so it doesn't keep embedded signs either.
- Copy/paste between documents (same day). `jsesh.model` is below `jsesh.document`, so `ListOfTopItems` can't carry the signs. Instead (the user's design), `MDCModelTransferable` offers **either** `ListOfTopItemsFlavor` (the selection uses no embedded sign: nothing changes) **or** `JSeshPasteFlavors.JSeshFragmentFlavor`, a serializable record `jsesh.ui.clipboard.JSeshFragment(ListOfTopItems items, List<EmbeddedSign> signs)` holding only the signs the selection uses (`EmbeddedSignShapeRepository.usedIn`, through the editor's render context; `EmbeddedSign` is now `Serializable`). On paste, `JMDCEditor.pasteFragment` finds the target's list through its own render context (`EmbeddedSignShapeRepository.find`); `EmbeddedSignList.planImport` gives an `EmbeddedSignImport` (same SVG byte for byte → that sign's code, the target's variant/description kept; otherwise new numbers), `jsesh.model.tools.SignCodeRenamer` renames the codes of the pasted copies (simultaneous renaming, ligatures included), and `commit()` adds the signs **only if** the insertion succeeded (`JMDCEditorWorkflow.insertElements` now returns the boolean of `insertElementsAt`); `commit()` refuses a list changed since the plan. The added signs are not undone with the paste (sign changes are not undoable). Without embedded signs in the target editor (a library embedder), the codes are pasted as they are.
- Seen in passing, not fixed: `PossibilityRepositoryFromGlossary` adds the typed code to `possibilities` instead of `result` when nothing is found, so the list stays empty; fixing it would change what the editor does with unknown codes.
- Search (todo 0173): `MdCSearchQuery.doSearch(text, EmbeddedSignList)` (the one-argument form is a `default` with an empty list). `EmbeddedSignList.getGardinerEquivalents()` gives code → "variant of"; `OccurrenceStringBuilder` stores the canonical equivalent in `HieroglyphOccurrence`, whose `hasCode`/`matchesAny` accept either code, so `WildCardQuery` (exact, extended variants, sets) and `SignStringSearchQuery` find `sign1` with `A5`, in every variant level (the user's choice). `QuadratSearchQuery` compares each item as is **or** in a copy renamed by `SignCodeRenamer`. `JMDCEditor.doSearch` gets the signs from its render context (`EmbeddedSignShapeRepository.find`), `CorpusSearch` from the loaded document. No search in the JS port.

## Space between the signs of a quadrat (2026-11-14)

- The space between the signs of a quadrat was `GeometrySpecification.smallSkip`, the `quadratgap` (space between the quadrats of a line): one couldn't change one without the other. New layout setting `innerquadratgap` (`LayoutSetting.INNER_QUADRAT_GAP`, `GeometrySpecification.innerQuadratSkip`, default 2 pt as `smallSkip`), for the document and for zones. The document preferences and the zone dialog list `LayoutSetting.values()`, so the field appears in both with only a label added.
- Uses which moved to `innerQuadratSkip`: the signs of an hbox (`Layout.visitHBox`, kerning included), the lines of a quadrat and its `%vkern`/`%hkern` packing (`QuadratLayout`). Everything else (between quadrats, cartouche content, philology, superscripts, cursor and selection drawing) stays on `smallSkip`. `Layout.packer` now takes the skip, as it serves both levels.
- Compatibility: `DocumentHeaderCodec.fromHeader` (and `documentPreferencesFromMap` in JS) gives `innerquadratgap` the value of `quadratgap` when the header doesn't set it, so older documents (and the legacy `JSesh_small_skip`) look the same. No legacy key. Zones: not converted (they only exist since the 9-alpha).
- JS port mirrored (`layout-settings.ts`, `style.ts`, `layout.ts`, `preferences.ts`). The corpus fixtures changed only by the new header key; the view trees are unchanged (same default).

## Sign ids `\sid` (2026-11-21)

- Goal: each sign can carry a unique id (`A1\sid2424`), to quote a part of a text from outside. **On request** only. `\sid` is an ordinary integer modifier: the lexer, parser, model, writer and the JS port already handled it, so the work is the *policy*, in `jsesh.document.SignIdManager`.
- Rule, applied by `HieroglyphicTextModel` before a command is built (commands keep the live objects, so nothing may change in `doCommand()`): *insert* gives new ids; *replace* keeps the ids which were in the replaced items (read in depth, zones included), once each, and gives new ids to the others. All the editor's in-place operations (group, explode, ligature, modifiers, typing, direct MdC editing) are copy-then-replace, so they need no change. We can't tell "moved" from "new" by object identity, since the copies keep their modifiers. The counter never decreases, even after an undo.
- Decisions (the user's): only `MDCCODE` signs are numbered; cut and paste gives new ids; `\sid` replaces `\id` as the sign identifier (`equalsIgnoreId` ignores both); the direct MdC field keeps the valid ids of the line, and renumbers duplicates and new signs.
- Header: `++JSesh_max_sign_id N +s` (`SignIdsHeaderCodec`); its presence means "numbered" and forces the JSESH1 dialect in `prepareForSaving`. At loading, `SignIdManager.adopt` sets the policy (header key or `\sid` in the text → `NUMBERED`, else `STRIP`), raises the maximum, and renumbers the later duplicates. The text is changed without being marked modified. **Pitfall met:** `HieroglyphicText.asList()` returns *copies*; `adopt` first corrected the copies. It reads the live items now.
- UI: Text > *Number Signs*, *Remove Sign Ids* (`NumberSignsAction`, `RemoveSignIdsAction`); both replace the whole text by a copy, so Undo restores the text, but not the policy. No shortcut. The glossary action strips the ids of its entry.
- Not done: the MdC field shows the `\sid` (hiding them would lose them on editing); the JS editor doesn't give ids (the JS port keeps `\sid` and `maxSignId` in a round trip only); switching the policy of an empty document doesn't mark it modified; the SVG export of ids is still to do (`svg-sign-ids-plan.md`, now on `\sid`).

## Cartouches which fill: `<-ra->[fill]` (2026-11-23)

- Goal: in king lists, the cartouches of a column must have the width of the widest. `%tab` already computes the width of each column (max over the lines), so a cartouche only has to push the stop with its natural width, then be stretched to the cell. Answers todo 0165 (size groups) for the tabbed case.
- Syntax: an option list after the closing `>`, `[fill]` (`AstCartouche.options`, read by `MDCParser.parseCartouche` in both branches). **Pitfall met:** the plain `<-...->` is lexed as an *old* cartouche (`BEGIN_OLD_CARTOUCHE`, a lone `<`), so the modern branch alone wasn't enough. The lexer needed nothing: `->[fill]` already gave the right tokens (`[f` isn't a philology bracket).
- Model: `Cartouche.fill`; the writer adds `[fill]` only when true. A cartouche isn't a top item: the line sees the view of its `Cadrat`, so the filling view is the quadrat made of that cartouche alone (`Cadrat.loneCartouche()`, `Layout.fillingCartouche`).
- Layout: the quadrat gets a real `naturalLength` (a running annotation has 0), so `TabLayout` counts its width and the stop is pushed. `FillLayout.fillCell`/`fillLine` stretch it: `Layout.fillCartouche` builds the quadrat again at its natural size, then `Layout.stretchCartouche` adds the extra length to the quadrat, its box and the cartouche (each divided by the scale of its parent), and spreads the signs (user's choice: justified; a lone sign is centred).
- **First version wrong** (seen by the user on a king list): it laid the quadrat out again with a forced cartouche length, as for zones. But `QuadratLayout` scales down a quadrat which is too wide, so the stretched cartouches came out flat, with tiny signs. The rule (the user's): in lines only the horizontal spacing inside the cartouche changes, never its height; in columns, only the vertical spacing. Hence the purely geometric stretch. Second pitfall: laying out the same quadrat view again multiplied its scale (0.75 × 0.75), as `QuadratLayout` calls `reScale`; `MDCView.reset()` before the layout.
- Editor: Cartouches > *Fill the tab cell* (check box item, refreshed when the menu opens; `ToggleCartoucheFillAction`, `JMDCEditorWorkflow.getCartoucheFillAtCaret`/`setCartoucheFillAtCaret`). It acts on the quadrats made of a cartouche in the selection, or, without selection, on the cartouche around the cursor, or on the one just before it (the user's request). One undo step. No shortcut. Labels only in the default and French bundles (the others fall back on English).
- JS port mirrored (`parser`, `ast`, `model`, `builder`, `writer`, `layout.ts`); fixtures in `ParserCases` (and so in the layout cases). Not done: the JS editor can't toggle `fill` (it only wraps a selection in a cartouche).

## Free zones and SVG pictures, phase 1 (2026-11-27, todo 0143)

- Goal: put a text in context (a scene, the plan of a wall) with SVG pictures, in an area where zones and pictures are placed freely, the pictures behind the hieroglyphs. Settles boxTree.md H.3 and H.4, on the current `MDCView` pipeline. Decisions (the user's): `%zone[layout=free]` with `x=`/`y=` on its items; pictures embedded in the header; JSVG for the Java rendering; three phases (model and rendering, editor, mouse).
- Syntax: `%zone[layout=free,...](%picture[ref=pic1,x=0,y=0,width=2000]-%zone[x=150,y=300](...))`. New token `%picture` (`MdcTokenType.PICTURE`, `AstPicture`, an option list without parentheses). `free` is **not** a `LayoutSetting`: the document can't be free, and the zones inside inherit the orientation; `AstModelBuilder.zoneParameters` reads `layout=free` apart, as `fill`. Positions are ≥ 0 (the lexer only reads integers). In a free zone, other items are wrapped in a `%zone` at (0,0) when reading (`wrapForFreeZone`), and `ZoneContent.accepts` only takes zones and pictures (so typing directly in a free zone is refused, quietly, by `EditingScope`).
- Model: `ZoneParameters` gains `free`, `x`, `y` (the old 8-argument constructor is kept); `Picture` + `PictureParameters` (`size()`: both lengths → fitted box; one → proportions; none → own size, 1 SVG unit = 1 pt). `ModelElementVisitor.visitPicture`. The writer writes `x`/`y` only in a free zone.
- Storage: `jsesh.document.pictures` (`EmbeddedPicture`, `EmbeddedPictureList`, `planImport` ready for the clipboard), copied from the embedded signs. Header `++JSesh_picture_pic1 v0 <desc|-> <svg> <rendering> +s`, `++JSesh_max_picture_id`; `rendering` is `{"w","h"}` for the JS port. Only the pictures **used** are written (the list keeps the others, for undo); a document with pictures is saved as `.gly`.
- Security: `SvgSanitizer` rewrites the SVG with a whitelist before JSVG sees it (no script, `foreignObject`, `on*`, external `href` or `url()`, `@import`; bitmaps only as `data:image/png|jpeg|gif|webp`), with the hardened SAX reader, now `jsesh.utils.io.SecureXml` (factored out of `SVGSignSource`). JSVG then loads with `ResourcePolicy.DENY_EXTERNAL`.
- Render context: `JSeshRenderContext` gains a third component, `PictureSource` (`NONE` by default; the 2-argument constructor stays). `PictureRepository` (bound to the document's list, cache of `SvgPicture`, events) is given to the editor by `JSeshViewCore` (`JMDCEditor.setPictureSource`). The PDF exporters, which rebuild a context, pass it on.
- Layout: `Layout.layoutFreeItems` places each item at `x*unit`, `y*unit`; the content is the bounding box; right-to-left comes for free from `MDCView.layoutToDrawing` (x from the right edge). Drawing: `ViewDrawer.drawSubViews` draws the pictures of a free zone first; `DefaultElementDrawer.visitPicture` (missing picture: crossed grey frame, one quadrat).
- **Known limitation**: the vector devices of jvectclipboard (EMF, WMF, PICT, EPS, SVG export, paged PDF) only draw plain colours: gradients, clips, masks, filters and bitmaps of a picture are lost there. Screen and bitmaps are complete. Ideas: an SVG pass-through hint for `SVGGraphics2D` (with the 8.2 work), JSVG's own `Output` abstraction, iText's `PdfGraphics2D`.
- `ZoneParametersPanel` keeps `free`/`x`/`y` as they are (it doesn't edit them yet), so *Edit Zone Settings* doesn't turn a free zone back into an ordinary one.
- JS port: lexer, AST, parser, builder (wrapping included), writer, `Picture`/`pictureParameters`/`pictureSize`, `document/pictures.ts` (codec), `render/pictures.ts` (`PictureProvider`, `documentPictures`), layout (`layoutFreeItems`, `visitPicture`), `svg.ts` (`<image href="data:image/svg+xml;base64,...">`, pictures first). The browser runs no script in an SVG used as an image, so no cleaning on the JS side. Fixtures: 9 cases in `ParserCases`, `pictures.json` (`ExportFixtures.exportPictures`), `core/test/pictures.test.ts`.
- Not done (phases 2 and 3): menus and dialogs (insert a free zone, insert/edit a picture, picture list, `layout=free`/`x`/`y` in the zone dialog), copy/paste of pictures between documents, moving with the mouse. The JS editor keeps no header, so it has no pictures.

## Free zones and SVG pictures, phase 2: the editor (2026-11-27)

- Workflow (`JMDCEditorWorkflow`): `addFreeZone()`; `addZone(p)` with a free `p` puts the selected items other than zones and pictures in zones at (0, 0) (`ZoneContent.wrapForFreeZone`, moved from `AstModelBuilder` to the model, shared by both); `setZoneParametersAtCaret` does the same when a zone becomes free (the cursor then goes to the end of the zone). `insertPicture(PictureParameters)` (refused in a cartouche). The *picture at the cursor* is the selection if it is one picture, else the item just before the cursor, else the one just after: `getPictureParametersAtCaret`/`setPictureParametersAtCaret` (copy-then-replace, one undo step, cursor and mark kept). `isCaretInFreeZone`, `isZoneAtCaretInFreeZone`, `isPictureAtCaretInFreeZone` tell the dialogs whether to show `x`/`y`.
- Cursor: `ZoneContent.placesChildrenFreely()` is true for a free zone; `CursorLocator.locateInText` then draws one line, at the end of the item before the gap (the two items around a gap may be far apart, or overlap).
- Copy/paste: `JSeshFragment` carries the pictures too (`pictures`, `adaptPicturesTo`), `MDCModelTransferable` uses the fragment flavor as soon as the text uses signs **or** pictures (found through `JSeshRenderContext.pictureSource().getPictureList()`), and `JMDCEditor.pasteFragment` commits both imports after the insertion. `PictureRefRenamer` (in `jsesh.model.tools`, as `SignCodeRenamer`) renames the `ref`s of the pasted copies; `Picture.setParameters` exists for that only (in a text, `withParameters` + replace, for undo).
- UI (`jsesh.ui.widgets.pictures`): `PictureOperations` (add from SVG, replace the SVG, description, remove with the number of uses, export, thumbnails drawn by `SvgPicture`) and `PicturesDialog` (modal, as `EmbeddedSignsDialog`). The last folder is remembered (`JSeshPreferenceKeys.PICTURES_DIRECTORY`).
- jseshAppli: Text ▸ Zone ▸ *Insert Free Zone*; Text ▸ Picture ▸ *Insert Picture from SVG...*, *Edit Picture...*, *Pictures of the Document...*; File ▸ Export ▸ *Export Pictures as SVG...* `PictureParametersPanel` (picture, width, height, and `x`/`y` in a free zone; a new picture is proposed 10 quadrats wide); `ZoneParametersPanel` gets *Free placement* (which empties the orientation) and `x`/`y` when the zone is in a free zone (`OptionalLength` is now package-visible). `JSeshViewCore` marks the document modified when its pictures change, and `clearEmbeddedSigns` clears the pictures too. No keyboard shortcut. Labels in English and French only.
- Tests: `JMDCEditorPictureTest` (9), a picture case in `JSeshFragmentTest`. The JS port is not concerned (its editor keeps no header).
- Not done: phase 3 (moving zones and pictures with the mouse).

## Free zones and SVG pictures, phase 3: moving with the mouse (2026-11-27)

- Rule: dragging a **picture** of a free zone moves it; any item of a free zone (zone included, wherever the mouse is in it) moves with **Alt (Option) + drag**. Below 3 pixels, it is a plain click (the cursor is placed, nothing moves). Without Alt, a drag which starts on a zone still selects text. Escape cancels the move until the mouse is released. Bindings checked: no mouse gesture used Alt; Shift+click and the right button extend the selection; Option+click has no system meaning on macOS in a Java window. No keyboard nudging: Alt+arrows are already the word moves on the Mac.
- `jsesh.render.draw.FreeItemLocator` (on `PlacedView`, which gains `toRootTransform()`): the item drawn on top at a point (zones before pictures, later before earlier, as `ViewDrawer` draws them in reverse), an item of a nested free zone first. Only texts, zones and zone contents are searched. `FreeItem.layoutDelta` turns a mouse move into a change of the layout `x`/`y` of the item, through the transform of its free zone (so the scale of enclosing zones counts), and reversed in a right-to-left free zone.
- During the drag only a dashed outline moves (`JMDCEditor.setFreeMoveOutline`, painted after the cursor); the text changes on release, in one undoable step: `JMDCEditorWorkflow.moveFreeItem(position, dx, dy)` (percents, clamped to ≥ 0; copy-then-replace; cursor and mark kept).
- **Existing quirk fixed**: `MDCEditorMouseAndFocusController` reset its `dragging` flag only at the *next* press, which it then swallowed: the first click after a selection made by dragging did nothing. The flag is now reset on release. Found by `JMDCEditorFreeMoveTest` (two drags in a row).
- Tests: `JMDCEditorFreeMoveTest` (8: drag a picture and undo, simple click, zone only with Alt, Escape, clamping, right-to-left, top item, nested free zone), with simulated mouse events on a headless editor.
- Not done: the JS editor (its cursor doesn't enter zones yet); snapping or a grid; resizing a picture with the mouse.

## Merge of `svg-include` with the new interface (2026-11-30)

- Merge: the menus of `master` were kept. `ZoneParameters.toMdcOptions(boolean inFreeZone)` now writes `layout=free`, `x` and `y`, both for the MdC writer and for the SVG annotation `data-jsesh-zone` (JS port mirrored); `ZoneContent.isInFreeZone(item)` is the shared test. In a free zone, grouping now returns false (it claimed a success).
- Menus, following ui-design.md: *Insert ▸ Insert Picture...*, *Group ▸ Edit Picture...*, a *Pictures* tab in *Document Resources* (`PicturesPanel`, the content of `PicturesDialog`, as for the signs). `InsertFreeZoneAction` and `PicturesAction` are removed: the zone dialog has the *Free placement* box (it now asks for `x`/`y` when inserting into a free zone).
- Context menu: *Edit Picture...* and *Replace SVG...* (`ReplacePictureAction`). Double-click on a picture edits it: hook `JMDCEditor.setPictureActivationHandler`, as the editor doesn't know the commands.
- **Pitfall**: the cursor can't tell which picture was clicked (a click on the left half of a picture puts the cursor after the previous one, which wins). Right-click and double-click therefore *select* the picture under the mouse (`TextGeometry.pictureAt`: top item first, a zone hides the pictures behind it).
- Tests: `JMDCEditorPictureClickTest` (8).
## Logging, and the menus which stay greyed out (2026-12-06)

- Problem: now and then, Save and the other view actions are greyed out while a document is open. An `AbstractViewAction` is enabled only if the application, the active view **and** the action are enabled: three suspects (an application left disabled by an open/quit action, a view left disabled by save/export/print, or an active view set to `null`, e.g. by `windowIconified`, and not restored when the focus goes to a palette). And nothing to look at: JSesh launched from the Finder has no console.
- Logging (the user's choices): `System.Logger` in the library, `java.util.logging` configured by the application only (`jsesh.jhotdraw.logging.JSeshLogging`, called first in `Main`), file always on (`~/Library/Logs/JSesh/jsesh-0.log` on macOS, five files kept), levels through `-Djsesh.log.level` or a `logging.properties` in the log directory. `System.err` is copied to the log (`LoggingOutputStream`, which keeps a stack trace in one record), and uncaught exceptions are logged.
- Tracing: `org.jhotdraw_7_6.app.EnabledStateTracer`, used by `AbstractApplication.setEnabled`/`setActiveView` and `AbstractView.setEnabled`, logs each change with its caller (`StackWalker`), and a 20 s watchdog logs a `WARNING` with the stack trace of the call which disabled the object. `AbstractViewAction` logs its own changes at `FINE`. Next time the menus are greyed out: look for `still disabled` or `active view: … -> none` in the log.
- Fixed in passing (sure holes only): `SaveFileAction` and `ExportFileAction` enable the view again if an exception occurs before the worker or the sheet takes over; `ViewOpenerWorker.done` enables the view and the application in a `finally`. The active view problem is **not** fixed blind: wait for the log.
- Migrated to `System.Logger`: the files which used `java.util.logging` (the lifecycle messages of `JMDCEditor` and `JGlossaryEditor` go down to `DEBUG`), and the save/export/open failures. About 150 `printStackTrace` remain; they reach the log through `System.err`, and are to be converted when the code around them is rewritten.

## Renaming the JHotDraw application framework module (2026-12-06)

- The vendored "application framework" part of JHotDraw 7, previously the `jhotdrawfw` module with its original package name, was renamed in two steps: its Java package became `jhd.applicationframework.*` (a pure rename, no logic touched), then the Gradle module itself (directory, `settings.gradle.kts`, and the dependency declarations in `jseshAppli` and `signInfoAppli`) was renamed from `jhotdrawfw` to `jhdfw`, to match.
- The old module's package in `jseshAppli`, `jsesh.jhotdraw.*`, was renamed to `jsesh.appli.*` at the same time, for the same reason: JHotDraw should stop leaking into names that aren't about JHotDraw.
- Remaining prose references to the old module name (`README.md`, `JSeshStartup`, `JSeshLogging`, `property-naming.md`, `programmer_documentation.md`, `technical_glossary.md`) updated to `jhdfw`. Not touched: `jhdfw/build.gradle.kts`'s description, which credits Werner Randelshofer's original JHotDraw 7.3 (that's about where the code came from, not the module's name); and the entry above this one, which narrates a past event under the module's old name.

## Loop kerning for circular enclosures (2026-12-15)

- The kerning of cartouche loops now also applies to circular enclosures (`<g1-...-g2>`), with the same `[kern=no]` option, in Java and in the JS port. `CartoucheLoops.curve` (and `cartoucheLoopCurve`) takes the cartouche type: the double line of a second part only exists for regular cartouches.
- `CircularEnclosureDrawer` now draws and places its bastions on that shared curve. Side effect, on purpose: in **columns**, the loops of an enclosure used `cartoucheLineWidth/3` as control offset (a flatter curve than in lines) and the bottom chord was `dy` higher than the loop's. Both are now as in lines, so the layout obstacle is exactly the drawn curve. Enclosures in columns therefore look slightly different.

## Fewer spacing settings: `signgap` and `cartouchemargin` (2026-12-15)

- Too many gaps to choose from in the zone and document dialogs, and the cartouche margin was missing. Merged (the user's decision; only compatibility with 8.x files is guaranteed):
  - `quadratgap`, `innerquadratgap`, `columnquadratgap` → **`signgap`** (`LayoutSetting.SIGN_GAP`, `GeometrySpecification.smallSkip`): between the signs of a quadrat, its lines, and the quadrats of a line or of a column. `innerQuadratSkip` and `columnQuadratSkip` are gone (the first one was only a month old, see 2026-11-14).
  - `GeometrySpecification.hwtSmallMargin` → `cartoucheMargin`, now a layout setting, **`cartouchemargin`** (`LayoutSetting.CARTOUCHE_MARGIN`, default 2 pt as before). It also gives the padding of zone frames (`Layout.zoneFramePadding`).
- Defaults unchanged (all 2 pt), so the default rendering doesn't move. Two side effects:
  - **8.x documents in columns**: their quadrats were separated by the line skip (6 pt by default), which `DocumentHeaderCodec` copied into `columnquadratgap`. They now use the small skip: columns are tighter. Accepted.
  - The kerning of quadrats in columns already used `smallSkip` while the plain layout used `columnQuadratSkip`: the inconsistency disappears.
- No alias for the 9.x keys (`quadratgap`...): they are now unknown, hence ignored. The templates of `jsesh-templates` were updated.
- `Layout.packer` lost its `skip` parameter; `tabGap` no longer depends on the orientation.
