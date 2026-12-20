# The editor after the split: stepping back and comparing

December 2026, branch `workflow-cleanup`.

This document does not describe the new architecture (that is the job of `new_mdceditor_workflow.en.md`). It *situates* it: compared with what other editors with readable code do, with the classical patterns, and with what a "purist" object-oriented approach would have looked like. It answers the four questions which were asked:

1. isn't this split a matter of modularisation rather than of object orientation, and what would the purist version look like?
2. how can one avoid a large class, even when it is a facade?
3. how do others expose their equivalent of the *workflow*?
4. could we have had a simple `JMDCEditor`, with actions carrying the complexity?

**A warning about sources.** The descriptions of other software (IntelliJ, Swing, ProseMirror, CodeMirror, VS Code, Eclipse, LibreOffice, Emacs) are written from memory, without re-reading their code for this report. The broad outlines are reliable; the exact method names should be checked before using this as a reference.

## 1. What has been done, in one page

| Class                | Before | After | Public methods |
| -------------------- | -----: | ----: | -------------: |
| `JMDCEditorWorkflow` |  3,632 | 1,256 |     ~190 → ~60 |
| `JMDCEditor`         |  1,785 | 1,265 |       ~95 → 57 |

- Nine domain objects in `jsesh.ui.editor.workflow`: `moves()`, `signs()`, `groups()`, `insertions()`, `lines()`, `zones()`, `cartouches()`, `pictures()`, `philology()`.
- All they see of the *workflow* is a narrow interface, `EditingSession`: the model, the caret, `scope()`, and five "signals" about the state of typing (`interruptTyping`, `forgetPossibilities`, `commitTyping`, `clearMark`, `followCaret`).
- The *workflow* keeps typing (current code, separator, possibilities, mode), basic insertion and deletion, undo, and the listeners.
- On the `JMDCEditor` side: `EditorDisplayOptions`, `EditorClipboard` and `EditorPopups` have been moved out; pure delegations have been removed.
- On the actions side: no more reflection in `DelegatingAction` (we now have `Consumer<JMDCEditorWorkflow>`, checked by the compiler), and `EditingAction` which guarantees read-only mode.

This is a good result, and I think it should essentially be kept as it is. The rest of this document says where it stands, and what could still be done.

## 2. Modularisation or objects?

### 2.1. The observation

The intuition is correct. The `*Editing` classes don't model *things* of the domain (a zone, a cartouche), but *families of commands* which act on these things. Most of them have no state of their own: a `session` field, and methods. In Java, a stateless class which groups functions around a shared context is a module.

This needs some qualification:

- `InsertionEditing` has a real state (the state machine for choosing insertions, seven fields);
- so does `CaretMoves` (the granularity, the vertical position remembered for up/down).

These two are objects in the full sense. The seven others are modules.

### 2.2. Why it is not *only* modularisation

There is a purely "modular" way of splitting a large class: spreading it over several files without changing anything in the dependencies. This is what C# `partial class`es do, and it is what LibreOffice Writer does with its hierarchy of *shells*: `SwViewShell` ← `SwCursorShell` ← `SwEditShell` ← `SwFEShell` ← `SwWrtShell`, each level broken into dozens of `.cxx` files (one per theme: tables, glossary, fields...). The code is tidy, but each piece sees everything. The *god object* is still there; it is merely spread out.

The split made in the branch does something else: each domain object only sees `EditingSession`. It cannot touch the current code, the separator, or the list of possibilities. This is the essential contribution of object orientation: **encapsulation behind a narrow interface**. The fact that the tests can use a fake session shows it.

So we are in an intermediate situation, which is well known in the literature: *services* (Fowler would speak of *transaction scripts*, Evans of *application services*) on top of a model which carries part of the logic (`InnerEdit`, `EditingScope`, the `*Grouper`s, `Cartouche#setFill`...). This is a classical layered architecture, not a drift.

### 2.3. What well-regarded editors do

It is striking that **almost no modern editor is "object purist"** about its commands:

| Editor | Where the commands live | Form |
| ------ | ----------------------- | ---- |
| Emacs | interactive functions, organised by mode | free functions on the current *buffer* |
| ProseMirror | `prosemirror-commands`, `prosemirror-tables`... | `(state, dispatch?, view?) => boolean` |
| CodeMirror 6 | `@codemirror/commands` | `(view) => boolean` |
| VS Code / Monaco | command registry, by identifier | functions registered under a name |
| Swing | the `Action`s of `DefaultEditorKit`, `StyledEditorKit` | one class per command, which retrieves its component |
| IntelliJ | `AnAction` + `EditorActionHandler` | one class per command, chainable *handlers* |
| Eclipse | `Command` + `IHandler`, `ITextOperationTarget.doOperation(int)` | abstract command, concrete *handler* |

Two families emerge:

- **commands as functions** (Emacs, ProseMirror, CodeMirror, VS Code): the command is a function which receives a context. This is exactly what the methods of `ZoneEditing` or `CartoucheEditing` are, except that Java puts them into classes. ProseMirror and CodeMirror are today the references for structured editors; their commands are functions organised into *modules* by domain. Your split is very close to this;
- **commands as objects** (Swing, IntelliJ, Eclipse): one class per command. This is the approach of the *Command* pattern (see 3.2).

The JS port is a good witness here: its `EditorSession` (`jsesh-js/packages/editor/src/session.ts`) is a flat class of 670 lines, which is beginning to look like the old *workflow*. The same split would apply to it (not now: that is another phase).

## 3. The purist object-oriented approach

If we wanted to be purists, there are several paths, which can be combined.

### 3.1. A rich model ("Tell, don't ask")

The logic would move into the objects of the model: `cartouche.setFill(true)`, `zone.unwrap()`, `quadrat.groupVertically()`. Part of it is already there (`Cartouche#setFill`, `InnerEdit`).

The limit: an editor command does not only bear on one object. It depends on the caret, the selection, the *scope*, the typing in progress, and it must go through the text model for undo. A `Cartouche` does not know where the caret is, and should not know it. There is always an "application" layer left above the model, and that layer is the one which has been split.

### 3.2. One class per command (the *Command* pattern)

```java
interface EditorCommand {
    boolean isApplicable(EditingSession session);
    void run(EditingSession session);
}

final class UnwrapZone implements EditorCommand { ... }
final class SetCartoucheFill implements EditorCommand { ... }
```

A registry associates an identifier with each command (`ActionsID` already exists). This is the Eclipse and IntelliJ model.

Advantages:

- **menu activation comes for free**: `isApplicable` says whether the entry should be greyed out. JSesh does not have this today (the old `Enabler` was never plugged in). ProseMirror gets the same thing without objects: a command called *without* `dispatch` only answers "I could apply". The methods of the branch which return `false` when they don't apply are half-way there;
- open to extension: `jseshAppli` (or a plugin) adds commands without touching the *workflow*;
- macros, configurable shortcuts, command palette: everything goes through the registry.

Drawbacks:

- about 150 classes of a few lines each, and the logic of one domain (zones) ends up scattered over fifteen files. The shared private functions (`cartouchesAtCaret`, `Targets`...) no longer have a natural home, unless one recreates a `ZoneHelper` — and we are back to a module;
- the API becomes less readable for a Java programmer: `registry.run(ActionsID.UNWRAP_ZONE)` instead of `workflow.zones().unwrap()`.

Note that **JSesh already has the *Command* layer**: the Swing `Action`s. Today an action is a one-line adapter to a method of the *workflow* (`EditingAction.of(editor, w -> w.zones().unwrap())`). The lambda *is* the command object. Purism would add a second layer of command objects next to the first one. This is the main reason why I don't recommend it wholesale.

### 3.3. The *State* pattern for typing

This is where purism would bring the most. The typing state (current code, separator, possibilities, `innerRetryPosition`, mode) is a state machine coded with fields and `if`s. The 2004 comment at the top of `JMDCEditorWorkflow` already said so:

> find a better inner representation, perhaps a state-oriented one [...] Basically: we always clear the states, except in some particular transitions

The five methods of `EditingSession` (`interruptTyping`, `forgetPossibilities`, `commitTyping`, `clearMark`, `followCaret`) are the trace of this problem: **each command must remember to call the right reset**. The journal entry of 16 December shows that this was not uniform (some commands emptied the separator but not the possibilities). This is a temporal coupling, spread over nine classes.

The reference editors handle this point centrally:

- **Emacs**: the command loop knows `last-command`. `yank-pop` (`M-y`) replaces the last paste *only if* the previous command was a `yank`. This is exactly `nextPossibility`, which undoes the last insertion in order to replace it. Emacs does not force each command to say "I interrupt typing": it is the *next* command which looks at what happened before;
- **ProseMirror**: the *stored marks* (the "pending" bold when one types) are cleared automatically as soon as the selection changes, unless the transaction says otherwise;
- **IntelliJ**: *lookups* (completion) close by themselves on caret or document events.

For JSesh, this would give:

- a **default** policy, applied by the *workflow* around each command: after a command, we forget the possibilities and the separator;
- **declared exceptions** for the few commands which want something else (the sign commands without selection, which keep the separator; `commitTyping` for line breaks and tabulations).

A simple way to write it: commands go through `session.run(TypingPolicy, Runnable)`, or carry an annotation, or (the *State* version) the typing state is a `TypingState` object with an `onCommand(CommandKind)` which returns the next state.

### 3.4. The *workflow* is actually a *Presentation Model*

As for terminology: `JMDCEditorWorkflow` corresponds to what Fowler calls *Presentation Model* (2004), and to the *Application Model* of VisualWorks Smalltalk, the ancestor of MVVM's *ViewModel*. It is the state of the user interface (caret, selection, typing, mode) without the widget. This role is well identified and testable without Swing, and it is precisely what makes the tests of the branch possible.

## 4. How to avoid the large class, even as a facade

### 4.1. A facade is not a *god class*

What makes a *god class*, in the sense of Lanza and Marinescu (*Object-Oriented Metrics in Practice*), is not the number of methods, but the combination of: a lot of logic, low cohesion between fields and methods, massive access to the data of other classes. A facade which only contains accessors and wiring is not a *god class*, even with twenty methods.

Now, the current *workflow* is not yet a pure facade. Its fields form two groups which don't mix:

- **typing**: `currentCode`, `currentSeparator`, `possibilitiesHandler`, `innerRetryPosition`, `mode`, and the methods `keyTyped`, `acceptSeparator`, `addCodeAndThenGroup`, `groupBy`, `buildVerticalStack`, `buildCombinedQuadrat`, `nextPossibility`, `selectPossibility`, `doBackspace`, alphabetic input;
- **the hub**: model, caret, listeners, the nine domain objects, undo/redo.

This is the classical sign of two responsibilities in one class.

### 4.2. The natural next step: extracting typing

The most illuminating parallel, in my opinion, is this one: **typing in JSesh is an input method (IME)**. A current code (`A1`), a choice between candidates (space to move to the next one, popup of the possibilities), then validation: this is exactly what an input method does for Chinese or Japanese (pinyin, kana → kanji). In a classical editor, the IME is *outside* the editor: it talks with it through a narrow protocol (`InputMethodRequests` in Java, `NSTextInputClient` under macOS: *marked text*, `insertText`, *candidate window*).

JSesh has integrated its IME into the *workflow*. Extracting it into an object (`SignInput`, `MdcTyping`...) would give:

- a *workflow* reduced to a real facade (a few hundred lines: accessors, listeners, undo);
- a typing object which implements the `EditingSession` signals itself or, better, which applies the central policy of 3.3;
- typing which can be tested in isolation, and perhaps reused (a search field, the palette).

This is the only further split I would still recommend for the *workflow*.

### 4.3. Patterns which replace fixed accessors

If we want adding a domain not to modify the facade at all:

- **Extension Object** (Gamma, *PLoPD 3*, 1997): `workflow.getExtension(ZoneEditing.class)`. This is Eclipse's `IAdaptable.getAdapter`. VS Code does the same with its *contributions*: each feature of the editor (search, folding, suggestions) is an object attached to the editor, retrieved with `editor.getContribution(ID)`;
- **Role Object** (Bäumer, Riehle): the same idea, centred on the roles of a single object.

The advantage: `jseshAppli` could register its own domains (pictures, notes...) without the library knowing them. The drawback: we lose IDE completion and the compile-time check that the domain exists. For nine stable domains, **the current typed accessors are preferable**. This is also IntelliJ's choice (see 5.1).

### 4.4. The other patterns, and where they already are

- *Mediator*: the inner class `Session` plays this role between the domains and typing;
- *Strategy*: `ArrowKeyPolicy` is one (logical / visual);
- *Chain of Responsibility*: this is how IntelliJ handles typing (`TypedHandlerDelegate`, chained *handlers* which can intercept a character). Useful if input modes come to be layered one day; not needed today;
- *Interface Segregation*: this is exactly what `EditingSession` is.

### 4.5. A word about Java

Part of the "large class" problem comes from Java itself. In Kotlin or C#, the commands of a domain could be *extension functions* on the session; in Smalltalk, method categories or class extensions. Grouping by domain would be done without an intermediate object. In Java, the domain object is the idiomatic way of getting the same thing, and it also brings the narrow interface.

## 5. Visibility of the *workflow* from outside

Today: `editor.getWorkflow().moves().next()`. There are 56 calls to `getWorkflow().moves()` in the repository, and 48 files outside the tests call `getWorkflow()`.

### 5.1. What others do

1. **Exposing the sub-objects** (this is your choice). IntelliJ: `editor.getCaretModel()`, `getSelectionModel()`, `getFoldingModel()`, `getScrollingModel()`, `getMarkupModel()`. Swing: `JTable.getSelectionModel()`, `getColumnModel()`. This is the most common choice for an API meant for programmers. The law of Demeter is violated (`a.b().c().d()`), but this is accepted when the sub-objects are stable and documented parts.
   - A nuance: IntelliJ only exposes **interfaces** (`CaretModel`); the implementations (`CaretModelImpl`) are in `impl` packages, outside the API. JSesh exposes concrete classes.
2. **Exposing named commands.** VS Code: `editor.trigger(source, 'editor.action.xxx', args)`; LibreOffice: the UNO *dispatch* URLs (`.uno:Bold`); Eclipse: `ITextOperationTarget.doOperation(int)`; Swing: `component.getActionMap().get(name)`. A stable, scriptable API, independent of the internal structure; but untyped, and arguments are awkward to pass.
   - JSesh **already has** this API, without having documented it as such: `editor.getActionMap().get(ActionsID.XXX)`.
3. **State + separate commands** (ProseMirror, CodeMirror): the view exposes its state and a `dispatch` method; the commands are functions from a separate library, which one applies to the view. The editor itself knows no command.

### 5.2. What I suggest

- **Keep `getWorkflow()` and the domain accessors**: it is the natural API for a Java programmer, and the most verifiable one.
- **Document both levels** in `programmer_documentation.md`: the typed API (`getWorkflow().zones()...`) for code, the `ActionMap` with `ActionsID` for menus, shortcuts and everything which needs a name (scripts, configuration). The registry of identifiers could also serve as a common vocabulary with the JS port, whose API has already diverged (`session.cartouche()` on one side, `workflow.cartouches().add(...)` on the other).
- **Small leaks to fix**:
  - `getCurrentCode()` returns the mutable `StringBuffer` itself: anyone can modify the current code without going through the listeners. It should return a `String`;
  - `MDCModelEditionListener` mixes the events of the text (`textEdited`, `textChanged`) and those of typing (`codeChanged`, `separatorChanged`). If typing is extracted (4.2), its events leave with it;
  - the public constructors of the `*Editing` classes (which take an `EditingSession`) have no use outside the *workflow* and the tests. They could be made less visible, but the fake session of the tests needs them: leave them as long as it is not a nuisance.
- Optionally, following IntelliJ, turn the `*Editing` classes into public interfaces with hidden implementations. I don't recommend it now: the cost (doubling each class) is only justified if third parties have to provide their own implementations, which is not the case.

## 6. A simple `JMDCEditor`, and actions which do the work?

### 6.1. Yes, this is the Swing model

This is exactly the architecture of `JTextComponent`:

- the component holds a `Document`, a `Caret`, a `Highlighter`, a `Keymap`, and an `EditorKit`;
- the commands (`DefaultEditorKit.DeletePrevCharAction`, `InsertBreakAction`, the actions of `StyledEditorKit`...) are `TextAction`s: they retrieve the component concerned (`getTextComponent(e)`) and modify it through its public API (`Document.remove`, `Caret.setDot`...);
- the component knows no command.

Emacs does the same: the *buffer* is simple, the commands are around it.

### 6.2. Why it works less well for JSesh

Three things make JSesh more difficult than a plain text editor, and all three require a state shared between commands:

1. **typing** (the current code, the separator, the possibilities): this is the IME of 4.2. In Swing, the composed text of the IME is managed separately, in the component, precisely because no action can carry it;
2. **the memory of the last command**: `nextPossibility` undoes the last insertion in order to replace it; the sign commands keep the separator or not depending on what came before. Independent actions would have to share this state somewhere;
3. **the *scope*** of the caret (text, content of a cartouche, of a zone): each action would have to recompute the `EditingScope`.

If we put this shared state into an object accessible to all actions, we have reinvented `EditingSession`. The current *workflow* **is** this solution: a shared state object, plus commands organised by domain.

There is also a strong practical reason: Swing actions depend on `ActionEvent` and on a component. The tests of the branch (`JMDCEditorPhilologyTest`, `JMDCEditorCaretMovesTest`...) run without a user interface; they would have been much heavier otherwise.

### 6.3. Where we really stand

In fact, the branch has already almost reached the "simple editor + actions" form:

- the actions are one-line adapters (`EditingAction.of(editor, w -> w.zones().unwrap())`);
- the logic is in the domain commands, without Swing;
- `JMDCEditor` has lost the commands, the delegations, the clipboard and the popups.

What remains in `JMDCEditor` belongs to the component: drawing, scrolling, view, style, scale, orientation, focus. One could still look at:

- `doSearch` and `getOriginalDocumentCoordinates`, which are services on the text rather than on the component;
- the split Swing makes between `JComponent` and its *UI delegate* (`BasicTextUI` draws and installs the shortcuts): `MDCEditorMouseAndFocusController` and `MDCEditorKeyManager` already play part of that role.

These are more modest gains. With 57 public methods, `JMDCEditor` is small by Swing standards (`JTextComponent` has more than a hundred of its own, not counting those inherited from `JComponent`).

## 7. Summary and recommendations

**What is good, and should be kept:**

- the narrow `EditingSession` interface: it is what distinguishes this split from merely arranging code into files;
- grouping the commands by domain, which is the practice of the reference editors (ProseMirror, CodeMirror, Emacs);
- the typed accessors (`zones()`, `cartouches()`...), as in IntelliJ;
- Swing actions reduced to adapters, with the read-only guard in `EditingAction`.

**What I would do next, in order of interest:**

1. **Extract typing** into its own object (it is an input method). The *workflow* becomes a real facade.
2. **Centralise the reset of typing**: a default policy applied around each command, and declared exceptions, instead of the five signals which have to be called in the right place. This is the old TODO of 2004, and it is what Emacs (`last-command`) and ProseMirror do.
3. **Enable and grey out menus**, taking advantage of the methods which already know how to say whether they apply (a "no effect" variant in the ProseMirror manner, or `canXxx` methods).
4. **Document the `ActionMap` as a named API**, alongside the typed API.
5. Fix the small leaks (mutable `getCurrentCode()`, mixed listeners).
6. Later, in a separate phase: apply the same split to the `EditorSession` of the JS port.

**What I would not do:**

- one class per command (pure *Command*): JSesh already has its command objects, the `Action`s;
- an *Extension Object* registry instead of the accessors: too much flexibility for nine stable domains;
- public interfaces + hidden implementations for each domain: a high cost, with no third party to benefit from it;
- moving to an immutable state with transactions (ProseMirror, CodeMirror): this is the state of the art, but JSesh's model is mutable, with an undo based on `ModelOperation`, and the rewrite would be out of all proportion to the gain.

## References

- M. Fowler, *Presentation Model* (2004), and *Patterns of Enterprise Application Architecture* (2002), for *Transaction Script* and *Service Layer*.
- E. Gamma, *Extension Object*, in *Pattern Languages of Program Design 3* (1997).
- D. Bäumer, D. Riehle *et al.*, *The Role Object Pattern* (1997).
- M. Lanza, R. Marinescu, *Object-Oriented Metrics in Practice* (2006), for the detection of *god classes*.
- Gamma, Helm, Johnson, Vlissides, *Design Patterns* (1994): *Command*, *State*, *Facade*, *Mediator*, *Strategy*, *Chain of Responsibility*.
- Source code: Swing (`javax.swing.text.DefaultEditorKit`, `JTextComponent`), IntelliJ Community (`com.intellij.openapi.editor.Editor`, `EditorActionHandler`, `TypedHandlerDelegate`), ProseMirror (`prosemirror-commands`, `prosemirror-state`), CodeMirror 6 (`@codemirror/commands`), VS Code (`IEditorContribution`), LibreOffice (`sw/source/uibase/inc/wrtsh.hxx`), Emacs (`simple.el`, `yank-pop`).
