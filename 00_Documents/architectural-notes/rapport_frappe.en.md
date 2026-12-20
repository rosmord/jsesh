# Typing moves out of the *workflow*, and ends by itself

## 0. The starting point: the 2004 TODO

At the top of `JMDCEditorWorkflow`, since 30 September 2004:

> TODO: find a better inner representation, perhaps a state-oriented one, to manage data like the "currentSeparator". […] Basically: we always clear the states, except in some particular transitions.
>
> 2005/05/03 : now, most moves and significant changes clear the "currentSeparator".

The diagnosis was right: the typing state should be reset *by default*, except in a few transitions. The 2005 solution went the opposite way: each command has to remember to reset it. Splitting the *workflow* into domains kept this principle, in the form of the five "signals" of `EditingSession`. This TODO is now dealt with.

## 1. The problem, seen from above

### 1.1. Before

The *workflow* had two responsibilities which did not mix:

- **the hub**: model, caret, *listeners*, undo, the nine domain objects;
- **typing**: current code, separator, possibilities, mode, `innerRetryPosition`, and all the methods which handle them.

The domain objects did not see the typing state, but they had to *drive* it. They did so through five methods of `EditingSession`: `interruptTyping`, `forgetPossibilities`, `commitTyping`, `clearMark` and `followCaret`. There were 75 calls in ten classes, and for each new command one had to choose the right signal in the right place.

```plantuml
@startuml
title Before
skinparam classAttributeIconSize 0
hide empty members

class JMDCEditorWorkflow {
  -currentCode
  -currentSeparator
  -possibilitiesHandler
  -innerRetryPosition
  -mode
  -typingListeners
  -listeners
  --
  +keyTyped() / acceptSeparator() / nextPossibility()...
  +getMode() / setMode() / getCurrentCode()...
  +doBackspace() / doDelete() / addSign()
  +insertElement() / insertMDC()... 
  +undo() / redo()
  +zones() / moves() / signs()...
}

interface EditingSession {
  getModel() / getCaret() / scope()
  interruptTyping()
  forgetPossibilities()
  commitTyping()
  clearMark()
  followCaret()
}

class "ZoneEditing, CaretMoves,\nGroupEditing... (9)" as Domains

JMDCEditorWorkflow *-- EditingSession : Session (inner)
JMDCEditorWorkflow *-- Domains
Domains --> EditingSession : 75 calls\nto the 5 signals
@enduml
```

This is **temporal coupling**: the correctness of the program depends on the order and presence of calls which the compiler does not check. The 16 December journal shows that they were not uniform. And some cases were handled by nobody:

- the user's **undo** reset nothing. After `m` space (the sign G17, with its possibilities), then Cmd-Z, another space called `nextPossibility`, which did an undo again: the *previous* sign was lost;
- a **direct move of the caret** (without going through `moves()`);
- a **sign added from outside** (palette, embedded signs, search form) left the separator in place, and the sign typed next was grouped with it.

### 1.2. After

```plantuml
@startuml
title After
skinparam classAttributeIconSize 0
hide empty members

class JMDCEditorWorkflow <<facade>> {
  -listeners
  --
  +typing()
  +zones() / moves() / signs()...
  +insertElement() / insertMDC()...
  +undo() / redo()
  ~caretChanged() / textChanged()
}

class Typing {
  -currentCode
  -currentSeparator
  -possibilitiesHandler
  -innerRetryPosition
  -mode
  -typingListeners
  --
  +keyTyped() / nextPossibility() / selectPossibility()...
  +getMode() / setMode() / getCurrentCode()...
  +doBackspace() / doDelete() / addSign()
  ~externalChange()
  ~commit() / keepingSeparator() / followCaret()
}

interface EditingSession {
  getModel() / getCaret() / scope()
  commitTyping()
  keepingSeparator(Runnable)
  followCaret()
}

class "ZoneEditing, CaretMoves,\nGroupEditing... (9)" as Domains

JMDCEditorWorkflow *-- Typing
JMDCEditorWorkflow *-- EditingSession : Session (inner)
JMDCEditorWorkflow *-- Domains
JMDCEditorWorkflow ..> Typing : every caret / text event
Typing --> EditingSession : text, caret
Domains --> EditingSession : 8 calls\n(declared exceptions)
@enduml
```

Three things have changed:

1. **Typing is an object**, `Typing` (`workflow.typing()`). It is the "input method" of the previous report. The *workflow* keeps the text, the caret, the *listeners*, undo and the accessors: it is a facade.
2. **The end of typing is observed, not commanded.** The *workflow* first forwards every caret and text event to `Typing`. If `Typing` did not make the change, the typing in progress ends: the possibilities are forgotten, the separator goes back to space, the current code is kept. This is the principle of ProseMirror's *stored marks*, or of the IntelliJ completion popup, which closes by itself when the caret moves.
3. **Only the exceptions are declared.** Two remain: `commitTyping()` and `keepingSeparator(...)`. `followCaret()` remains too, but it is not a reset: it adapts the mode after a move.

### 1.3. How `Typing` recognises its own changes

When one types, `Typing` modifies the text and moves the caret. These events must not end the typing. It therefore wraps its own modifications in a scope (`asTyping`, a counter and a `try/finally`), during which it ignores events. This only works because `MDCCaret` and `HieroglyphicTextModel` notify their *listeners* **synchronously**: the event arrives during the modification, hence inside the scope. I checked this before choosing this solution. If these notifications ever become asynchronous, the mechanism will stop working.

The trickiest case is choosing another possibility, which undoes the last insertion and then makes a new one:

```plantuml
@startuml
title nextPossibility (space key)
participant "MDCEditorKeyManager" as K
participant Typing as T
participant "HieroglyphicTextModel" as M
participant JMDCEditorWorkflow as W

K -> T : keyTyped(' ')
activate T
note right of T : asTyping { ownChanges = 1
T -> M : undo()
M -> W : textChanged
W -> T : externalChange()
note right of T : ownChanges > 0:\nignored
T -> M : replaceElement(...)  (next possibility)
M -> W : textChanged
W -> T : externalChange()
note right of T : ignored
note right of T : } ownChanges = 0
deactivate T

== later: Cmd-Z by the user ==
W -> M : undo()
M -> W : textChanged
W -> T : externalChange()
note right of T : not ours: possibilities\nforgotten, separator reset
@enduml
```

This is exactly what fixes the undo bug: the user's undo is an "external" change.

### 1.4. A domain command, before and after

```plantuml
@startuml
title ZoneEditing.unwrap(), before
participant ZoneEditing as Z
participant EditingSession as S
participant "scope / caret" as X
Z -> S : clearMark()
Z -> X : replaceElement(...)
Z -> S : interruptTyping()
note right : must not be forgotten,\nnor confused with forgetPossibilities()
@enduml
```

```plantuml
@startuml
title ZoneEditing.unwrap(), after
participant ZoneEditing as Z
participant "scope / caret" as X
participant JMDCEditorWorkflow as W
participant Typing as T
Z -> X : getCaret().unsetMark()
X -> W : caretChanged
W -> T : externalChange()
Z -> X : replaceElement(...)
X -> W : textChanged
W -> T : externalChange()
note right of T : nothing to write\nin the command
@enduml
```

### 1.5. The layers

`Typing` is in `jsesh.ui.editor`, not in `jsesh.ui.editor.workflow`. It uses `InputMode`, `TypingListener` and `PossibilitiesHandler` (which remains package-private), and so `jsesh.ui.editor.workflow` still imports no `jsesh.ui` package. `Typing` goes through `EditingSession` to reach the text and the caret, like the nine domains.

## 2. What was done

### 2.1. Figures

| | Before | After |
| --- | ---: | ---: |
| `JMDCEditorWorkflow` (lines) | 1,263 | 466 |
| `Typing` (lines) | — | 761 (moved code and its documentation) |
| `EditingSession` methods about typing | 5 | 3 |
| Calls to these methods in the domains | 75 | 8 |

The 8 remaining calls: 3 `commitTyping()` (line break, page break, tab), 2 `keepingSeparator(...)` (`SignEditing` without a selection, `GroupEditing.shadeQuadrats`), 3 `followCaret()` (moves).

### 2.2. Files

- **New**: `jsesh/src/main/java/jsesh/ui/editor/Typing.java`.
- **Rewritten**: `JMDCEditorWorkflow` (facade), `EditingSession` (javadoc: the default policy, and the exceptions).
- **Domains** (`jsesh.ui.editor.workflow`): the calls to `interruptTyping()` and `forgetPossibilities()` are removed, and `clearMark()` becomes `getCaret().unsetMark()`, in the same place. These are mechanical removals, except for the two `keepingSeparator`.
- **Callers**: `getWorkflow().keyTyped(...)` becomes `getWorkflow().typing().keyTyped(...)`, with no delegating method. This affects `MDCEditorKeyManager`, `MDCEditorMouseAndFocusController`, `EditorPopups`, `SetModeAction`, five classes of `jseshAppli`, the `jseshSearch` form, and the tests.
- **Removed**: `addSameLevel()`, which had no caller.
- **Documentation**: glossary (*Workflow*, *Editing session*, *Typing in progress*), journal, table of moves in `jsesh-package-dependencies.md`.

### 2.3. Changes in behaviour

They are intended, and all follow from the rule "any external change ends the typing":

1. **Cmd-Z then space** no longer does a second undo (bug fixed).
2. **A sign added from outside** (palette, embedded signs, search) breaks the grouping: `A1:`, then C1 from the palette, then `B1` gives `A1 C1 B1`, and no longer `A1 C1:B1`.
3. **Extending the selection**, or selecting the line or the page, also clears the separator. Before, these commands only forgot the possibilities, or nothing at all.
4. **A direct move of the caret**, outside `moves()`, ends the typing too.

5. **Transliteration** (done after a first trial): capitals come from Caps-Lock, while Shift chooses the letter as in the MdC (`x` ḫ, `X` ẖ, Caps `x` Ḫ, Caps Shift `x` H̱), as on the JSesh transliteration keyboards. `^`, a dead key on a French keyboard, no longer has any effect; the "Uppercase Transliteration" mode of the menu remains, for one letter.

What does not change:

- the current code survives a move (`A1:B`, arrow: `B` is still there);
- a sign command without a selection keeps the separator (decision of 16/12);
- a line break first turns the current code into a sign.

### 2.4. Tests

- New: `TypingResetTest`, 7 cases. **4 fail on the old code**, which I checked in a temporary *worktree*: undo and possibilities, undo and separator, direct move of the caret, sign added from outside.
- The existing tests (`JMDCEditorSignEditingTest`, `JMDCEditorLinesTypingTest`, `JMDCEditorWorkflowPossibilitiesTest`, `JMDCEditorCaretMovesTest`...) pass with no other change than `typing()`.
- `./gradlew clean build` (all modules) and `npm test` in `jsesh-js` (7,348 tests) pass.
- **Not tried in the application.**

## 3. What remains

- **The JS port**: done afterwards, see §4.
- **`MDCEditorKeyManager`** still goes through `getWorkflow().typing()` for each key. We could give it the `Typing` directly; this is cosmetic.
- **Points 3 to 5 of the previous report** (enabling and greying out menus, documenting the `ActionMap`, the small *listener* leak) are not addressed. The `getCurrentCode()` leak had already been fixed on 17/12.
- **The limit of the mechanism**: it assumes synchronous notifications (see 1.3). This is written in the javadoc of `Typing`.

## 4. The JS port

`EditorSession` (`jsesh-js/packages/editor/src/session.ts`) received the same treatment, in a slightly different form, because the port is simpler: the cursor can only be placed between top-level elements, and there are neither domains nor input modes.

- **`Typing`** (`jsesh-js/packages/editor/src/typing.ts`, `session.typing`) takes over the current code, the separator, the possibilities and the typing keys. It sees the session through `TypingHost`, the equivalent of `EditingSession`.
- **The end of typing**: in JS, all changes already go through the private method `changed()` of the session. This is where `typing.externalChange()` is called, with the same `asTyping` counter as in Java. Changes which touch neither the text nor the cursor (options, parse error) pass `keepTyping`.
- **Alignment with Java**: a move or a command no longer validates the current code (7 calls removed); only `!` (new method `insertLineBreak()`) and `insertTab()` validate it first, like `commitTyping()`. The separator is now reset by all commands (`toggleRed`, `group`, `cartouche` forgot to do it).
- **What already existed**: `changed()` cleared the possibilities on every change, so the Cmd-Z + space bug never existed in JS. A test now locks this.
- **Deliberate divergence**: a sign from the palette (`insertSign`) is still typing in JS: `p:` then t from the palette gives `p:t`. In Java, it is inserted on its own.
- **API**: `session.possibilities`, `typeCharacter`, `acceptSeparator`, `nextPossibility`, `escape`, `backspace`, `delete` move to `session.typing`, without delegation. `handleKey`, `insertSign` and `state` do not change.
- **Input modes** (added afterwards): the web editor now has the JSesh modes (Latin, italic, bold, transliteration, uppercase transliteration, line numbers), in `Typing`. The mode follows the text when the cursor moves, and transliteration separates Caps-Lock and Shift as in Java. There are no shortcuts: browsers keep Ctrl/Cmd-T and most of the others. One uses the `typingMode` property of `<jsesh-editor>`, which is not called `inputMode` because that name is already a standard property of `HTMLElement`, and a selector in the Vue toolbar and on the example page. Enter inserts a line break in text modes, as in Java.
