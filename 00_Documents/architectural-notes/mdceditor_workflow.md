# MDC Editor Workflow

## Introduction

The class `JMDCEditor`, which is the JSesh textual component, has a lot of responsibilities:

- it is a Swing component;
- it allows the editing and display of hieroglyphic texts, with all the features the JSesh software supports.

The second point makes the class complex, so it delegates its inner working to `JMDCEditorWorkflow`. However, this second class had become way too large: it was a "[god class](https://en.wikipedia.org/wiki/God_object)".

This document describes the refactoring which took place in December 2026 in order to simplify the code architecture. It was done in two steps:

1. the editing commands were moved out of the workflow, into one object per domain (signs, zones, cartouches...);
2. the typing of signs was moved to its own class, `Typing`, which now decides by itself when the typing in progress ends.

The document can be read at several levels:

1. [the previous state](#1-the-previous-state), to know where we come from;
2. [a bird's-eye view](#2-a-birds-eye-view), to know who does what;
3. [how it works](#3-how-it-works), to follow a command from the key to the screen;
4. [adding a feature](#4-adding-a-feature), in an existing domain or in a new one;
5. [design discussion](#5-design-discussion), to know why it was done this way, and what other editors do;
6. [the JavaScript port](#6-the-javascript-port);
7. [open points](#7-open-points).

The [appendix](#appendix-the-extraction-of-typing-in-detail) keeps the details of the second step. The vocabulary (*workflow*, *editing session*, *typing in progress*, *scope*...) is defined in the [technical glossary](../documentation/technical_glossary.md).

## 1. The previous state

### 1.1. Two very large classes

Two classes did almost everything:

| Class                | Lines | Public methods (approx.) |
| -------------------- | ----: | -----------------------: |
| `JMDCEditorWorkflow` | 3,632 |                      190 |
| `JMDCEditor`         | 1,785 |                       95 |

- `JMDCEditorWorkflow` mixed typing (current code, separator, possibilities) with all the commands. Each new feature (zones, tabs, cartouches, pictures, margin notes, insertions) added its own `xxxAtCaret` methods, and sometimes its own fields.
- `JMDCEditor` also contained the display options, the clipboard, the popups, and a lot of methods which only delegated to the workflow.
- `DelegatingAction` found methods **by their name**, through reflection. A renamed method produced a menu item which did nothing, with only a trace in the log.
- Read-only mode was not handled uniformly by the actions.

### 1.2. Typing was driven by the commands

When one types signs, the editor has to remember the code being typed, the separator (`:`, `*`, `&`), and the list of possible signs for the last code. The problem was to know when to forget them. It was an old one: since 30 September 2004, there was this comment at the top of `JMDCEditorWorkflow`:

> TODO: find a better inner representation, perhaps a state-oriented one, to manage data like the "currentSeparator". […] Basically: we always clear the states, except in some particular transitions.
>
> 2005/05/03 : now, most moves and significant changes clear the "currentSeparator".

The diagnosis was right: the typing state should be reset *by default*, except in a few transitions. The 2005 solution went the opposite way: each command had to remember to reset it.

The first step of the refactoring kept this principle. The domain objects did not see the typing state, but they had to drive it, through five methods of `EditingSession`: `interruptTyping`, `forgetPossibilities`, `commitTyping`, `clearMark` and `followCaret`. There were 75 calls in all, and for each new command one had to choose the right method and call it in the right place.

This is **temporal coupling**: the correctness of the program depends on the order and presence of calls which the compiler does not check. In practice, the calls were not uniform, and some cases were handled by nobody:

- the user's **undo** reset nothing. After `m` space (the sign G17, with its possibilities), then Cmd-Z, another space called `nextPossibility`, which did an undo again: the *previous* sign was lost;
- neither did a **direct move of the caret** (without going through `moves()`);
- a **sign added from outside** (palette, embedded signs, search form) left the separator in place, and the sign typed next was grouped with it.

The second step solved this: see [§ 3.3](#33-when-does-the-typing-end).

## 2. A bird's-eye view

The principle fits in four sentences:

- the workflow is a **facade**: it keeps the text, the caret, the listeners, undo, and a few basic insertions and deletions;
- **typing** has its own object, `Typing`;
- each family of commands has **its own object**, in the `jsesh.ui.editor.workflow` package;
- all these objects only see the workflow through a small interface, `EditingSession`.

```plantuml
@startuml
skinparam componentStyle rectangle

package "jsesh.ui.editor" {
  [JMDCEditor\n(Swing component)] as Editor
  [Actions\nEditingAction, DelegatingAction] as Actions
  [EditorDisplayOptions\nEditorClipboard\nEditorPopups] as Helpers
  [JMDCEditorWorkflow\n(facade: text, caret, listeners, undo)] as Workflow
  [Typing\n(code, separator,\npossibilities, mode)] as Typing
}

package "jsesh.ui.editor.workflow" {
  interface EditingSession
  [Domain objects\nmoves, signs, groups, insertions,\nlines, zones, cartouches,\npictures, philology] as Domains
}

package "jsesh.document" {
  [HieroglyphicTextModel\nEditingScope, MDCCaret] as Model
}

Actions --> Workflow
Actions --> Helpers
Editor --> Workflow
Editor *-- Helpers
Workflow *-- Typing
Workflow *-- Domains
Workflow -up- EditingSession : implements\n(inner class)
Typing --> EditingSession
Domains --> EditingSession
Workflow --> Model
Domains --> Model
Model ..> Workflow : events
Workflow ..> Typing : every text\nor caret event
Workflow ..> Editor : listeners
@enduml
```

`jsesh.ui.editor.workflow` imports **no** `jsesh.ui` package: it thus sits below the rest of the editor. It must stay that way (a command which needs Swing has no place there). This is why `Typing`, which uses `InputMode`, `TypingListener` and `PossibilitiesHandler`, is in `jsesh.ui.editor`.

### 2.1. Typing

`workflow.typing()` gives the `Typing` object. It holds the code being typed, the separator, the possibilities for the last sign and the input mode (hieroglyphs, latin, transliteration...). It processes the typed keys, backspace and delete, and reports its changes to the `TypingListener`s.

### 2.2. The nine domains

| Accessor       | Class              | Responsibility                                                    |
| -------------- | ------------------ | ----------------------------------------------------------------- |
| `moves()`      | `CaretMoves`       | moves, selection, cursor granularity                              |
| `signs()`      | `SignEditing`      | size, rotation, reversal, shading, word endings of *signs*        |
| `groups()`     | `GroupEditing`     | quadrats, stacks, ligatures, colour and shading of whole elements |
| `insertions()` | `InsertionEditing` | `%insert`, and the choice of the way to insert                    |
| `lines()`      | `LineEditing`      | line and page breaks, numbers, alignment, tabs                    |
| `zones()`      | `ZoneEditing`      | zones, margin notes, free elements                                |
| `cartouches()` | `CartoucheEditing` | creation and settings (`fill`, `kern`, `square`)                  |
| `pictures()`   | `PictureEditing`   | `%picture`                                                        |
| `philology()`  | `PhilologyEditing` | philological marks, as signs or as structure                      |

### 2.3. The helpers of `JMDCEditor`

| Accessor                     | Class                  | Responsibility                              |
| ---------------------------- | ---------------------- | ------------------------------------------- |
| `editor.getDisplayOptions()` | `EditorDisplayOptions` | kerning marks, line break marks, limits...  |
| `editor.clipboard()`         | `EditorClipboard`      | copy, cut, paste                            |
| `editor.popups()`            | `EditorPopups`         | shading, list of possible signs, insertions |

### 2.4. Figures

| Class                | Lines before | Lines after | Public methods (approx.) |
| -------------------- | -----------: | ----------: | -----------------------: |
| `JMDCEditorWorkflow` |        3,632 |         466 |                 190 → 35 |
| `JMDCEditor`         |        1,785 |       1,245 |                  95 → 50 |
| `Typing`             |            — |         806 |                       22 |

(State of the code on 20 December 2026.)

## 3. How it works

### 3.1. The classes

```plantuml
@startuml
hide empty members

class JMDCEditor {
  +getWorkflow()
  +clipboard()
  +popups()
  +getDisplayOptions()
  +isEditable()
}

class JMDCEditorWorkflow <<facade>> {
  -listeners
  +typing()
  +moves()
  +signs()
  +zones()
  ...()
  +insertElement(ModelElement)
  +insertMDC(String)
  +undo()
  +redo()
}

class Typing {
  -currentCode
  -currentSeparator
  -innerRetryPosition
  -mode : InputMode
  -typingListeners
  +keyTyped(char, boolean, boolean)
  +nextPossibility()
  +addSign(String)
  +doBackspace()
  +doDelete()
  ~externalChange()
  ~commit()
  ~keepingSeparator(Runnable)
  ~followCaret()
}

class PossibilitiesHandler

interface EditingSession {
  getModel()
  getCaret()
  scope()
  selectedItems()
  commitTyping()
  keepingSeparator(Runnable)
  followCaret()
}

class "Session" as Session << inner >>

class CartoucheEditing
class SignEditing
class LineEditing
class "... other domains" as Others
class GroupingHelper << helper >>

class MDCCaret
class HieroglyphicTextModel
class EditingScope

JMDCEditor *-- JMDCEditorWorkflow
JMDCEditorWorkflow *-- Typing
Typing *-- PossibilitiesHandler
JMDCEditorWorkflow +-- Session
EditingSession <|.. Session
JMDCEditorWorkflow *-- CartoucheEditing
JMDCEditorWorkflow *-- SignEditing
JMDCEditorWorkflow *-- LineEditing
JMDCEditorWorkflow *-- Others
Typing --> EditingSession
CartoucheEditing --> EditingSession
SignEditing --> EditingSession
LineEditing --> EditingSession
Others --> EditingSession
CartoucheEditing ..> GroupingHelper
Typing ..> GroupingHelper
EditingSession ..> EditingScope : creates
EditingSession --> MDCCaret
EditingSession --> HieroglyphicTextModel
EditingScope --> HieroglyphicTextModel
@enduml
```

### 3.2. Two entry paths

**Typing.** `MDCEditorKeyManager` receives the characters and passes them to `workflow.typing().keyTyped(...)`, with the state of Shift and Caps-Lock. `Typing` accumulates the code, handles the separators (space, `*`, `:`, `&`) and cycles through the possibilities. Two keys are dealt with first, because they open a popup: `#` (shading) and Shift-Space (choice of the sign).

**Commands.** Menus and shortcuts go through the editor's `ActionMap`. Here is what happens for the command *reverse*, without a selection:

```plantuml
@startuml
actor User
participant "Action\n(EditingAction)" as A
participant JMDCEditor as E
participant "JMDCEditorWorkflow" as W
participant "SignEditing" as S
participant "EditingSession" as ES
participant "EditingScope" as Sc
participant "HieroglyphicTextModel" as M
participant Typing as T

User -> A : menu or shortcut
A -> E : isEditable() ?
alt editable editor
  A -> W : signs()
  A -> S : reverse()
  S -> ES : keepingSeparator(change)
  note right of S : non-standard case:\nthe separator must be kept
  S -> ES : scope()
  S -> Sc : getElementBefore(position)
  note right of S : we modify a **copy**
  S -> Sc : replaceElementBefore(position, copy)
  Sc -> M : undoable modification
  M --> W : TextEvent
  W -> T : externalChange()
  note right of T : possibilities forgotten,\nseparator kept
  W --> E : listeners (textEdited)
  E -> E : view update
end
@enduml
```

### 3.3. When does the typing end?

The end of the typing is **observed, not commanded**. The workflow first forwards every caret and text event to `Typing`. If `Typing` did not make the change itself, the typing in progress ends:

- the possibilities are forgotten;
- the separator goes back to space;
- the code being typed is kept (`A1:B`, then an arrow key: `B` is still there).

So a command normally has nothing to do. Compare `ZoneEditing.unwrap()` before and after:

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

#### How `Typing` recognises its own changes

When one types, `Typing` modifies the text and moves the caret. These events must not end the typing. It therefore wraps its own modifications in `asTyping` (a counter and a `try/finally`), during which it ignores the events.

> **Beware:** this only works because `MDCCaret` and `HieroglyphicTextModel` notify their listeners **synchronously**: the event arrives during the modification. If these notifications ever become asynchronous, the mechanism will stop working. This is also written in the javadoc of `Typing`.

The trickiest case is choosing another possibility, which undoes the last insertion and then makes a new one:

```plantuml
@startuml
title nextPossibility (space key)
participant "MDCEditorKeyManager" as K
participant Typing as T
participant "HieroglyphicTextModel" as M
participant JMDCEditorWorkflow as W

K -> T : keyTyped(' ', ...)
activate T
note right of T : asTyping { ownChanges > 0
T -> M : undo()
M -> W : textChanged
W -> T : externalChange()
note right of T : ownChanges > 0:\nignored
T -> M : insertion of the next possibility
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

### 3.4. The rules to know

**Copy, modify, replace.** A command never modifies the elements of the text in place. It takes copies from the scope, modifies them, and puts them back. This is what gives us undo, and the view update. No command has to redraw anything.

**Work in the scope.** The cursor can be in the text, in a cartouche or in a zone. We go through `session.scope()`, with the **local** positions of the cursor (`getLocalInsertPosition()`, `getLocalMinPosition()`...), and not through the model directly.

**Don't keep anything from the model.** The text and the cursor change when another document is loaded: ask the session for them every time.

**The end of the typing is handled automatically.** In the standard case, a command has nothing to write about typing: any change it makes ends the typing in progress (see [§ 3.3](#33-when-does-the-typing-end)). `EditingSession` has three methods for the commands which need something more, or a different behaviour:

| Call                        | Effect                                                              | When                                                    |
| --------------------------- | ------------------------------------------------------------------- | ------------------------------------------------------- |
| `commitTyping()`            | first turns the current code into a sign, as space would            | we insert *after* what is being typed (line break, tab) |
| `keepingSeparator(command)` | runs the command; forgets the possibilities, **keeps** the separator | we modify the last sign (`A1:`, then *reverse*)         |
| `followCaret()`             | adapts the input mode to the text around the cursor                 | after a move of the cursor                              |

There are only eight such calls in the nine domains: three `commitTyping()` (line break, page break, tab), two `keepingSeparator(...)` (`SignEditing` without a selection, `GroupEditing.shadeQuadrats`) and three `followCaret()` (moves). To remove the selection, use `session.getCaret().unsetMark()`.

**Read-only mode is tested in the action**, not in the workflow. `EditingAction#actionPerformed` is `final`: it only calls `edit(e)` if `editor.isEditable()`. In `MDCEditorKeyManager`:

- `addEditingAction(ID, command)` is for everything which modifies the text;
- `addDelegateAction(ID, command)` is for moves and selection.

The command is a lambda (`w -> w.zones().unwrap()`): the compiler checks it.

### 3.5. Listening to the editor

There are two kinds of listeners:

- `MDCModelEditionListener` (`workflow.addMDCModelListener(...)`) reports changes of the text and of the caret;
- `TypingListener` (`workflow.typing().addTypingListener(...)`) reports the typing in progress: code, separator, input mode, focus.

## 4. Adding a feature

### 4.1. Where should it go?

Ask the questions in this order:

```plantuml
@startuml
start
if (Display only, no effect on the text?) then (yes)
  :EditorDisplayOptions;
  stop
elseif (Clipboard?) then (yes)
  :EditorClipboard;
  stop
elseif (Model manipulation, useful without an editor?) then (yes)
  :the manipulation in jsesh.model,
  then a command which calls it
  (following questions);
endif
if (Depends on the typing state\n(code, separator, possibilities, mode)?) then (yes)
  :Typing;
  stop
elseif (Deals with something a domain\nalready takes care of?) then (yes)
  :this domain (§ 4.2);
  stop
elseif (Simple insertion of an element?) then (yes)
  :workflow.insertElement(...);
  stop
else (no)
  :new domain (§ 4.3);
  stop
endif
@enduml
```

To find the domain, the rule is: **a command is filed under the name of what it creates or modifies in the text**. Thus, philological marks are not in `groups()`, even though they surround the selection.

A separate question: does the command need a dialog or a popup? The choice of the domain does not change, but the user interface stays **outside**: in `EditorPopups` for an editor popup, in `jseshAppli` for a dialog. The domain receives values (`ZoneParameters`, `PictureParameters`...) and knows nothing about Swing.

### 4.2. The feature belongs to an existing domain

Let's take a fictitious example: a new sign attribute, `\foo`.

1. **The command**, in `SignEditing`. The existing `apply` method (called by `toggleModifier`) already handles the selection, the last sign and the separator:

   ```java
   /// Toggles the "foo" flag (`\foo`) of the signs.
   public void toggleFoo() {
       toggleModifier("foo");
   }
   ```

2. **The identifier**, in `ActionsID`:

   ```java
   String TOGGLE_FOO = "sign.toggleFoo";
   ```

3. **The registration**, in `MDCEditorKeyManager`:

   ```java
   addEditingAction(ActionsID.TOGGLE_FOO, w -> w.signs().toggleFoo());
   ```

4. **The labels** (and the shortcut, if any) in `jseshLabels`: `sign.toggleFoo.Name`, at least in `labels.properties` and `labels_fr.properties`. Before choosing a shortcut, look for conflicts (actions, menus, macOS).
5. **The menus**: `JSeshMenuBuilder`, and if relevant `EditorContextMenu`.
6. **A test** on the workflow alone, without Swing:

   ```java
   HieroglyphicTextModel model = new HieroglyphicTextModel();
   model.setMDCCode("A1-B1");
   JMDCEditorWorkflow w = new JMDCEditorWorkflow(model,
           code -> PossibilitiesList.ofSigns(code, List.of(code)));
   w.moves().setCursor(new MDCPosition(2));
   w.signs().toggleFoo();
   // assertEquals(..., w.getMDCCode());
   ```

If the command has parameters or a state (check mark in a menu), we write an action class which extends `EditingAction`, like `SetTabAlignmentAction`. If it depends on the active view (dialog, check mark refreshed when the menu opens), it goes in `jseshAppli` and extends `AbstractCoreViewAction`, like `ToggleCartoucheKernAction`. Beware: `AbstractCoreViewAction` does not test read-only mode, so the action has to do it.

If the feature also touches the model, the MdC or the drawing (which is the case for a real new attribute), there is in addition the parser, the writer, the layout, and then, in a second phase, the JavaScript port.

For a cartouche setting, the model to follow is `setFlagAtCaret` in `CartoucheEditing`.

### 4.3. The feature is really new

#### Criteria (proposal)

A new domain is justified if **the thing is new in the text** (it is neither a sign, nor a group, nor a line, nor a zone, etc.) **and** if at least one of these criteria holds:

- there are several commands about it (typically: create, read the settings, change them);
- they share some logic, for instance "which object is at the cursor?";
- the command has **its own state** between two actions (the current choice of `InsertionEditing`).

Conversely, **no** new domain:

- for a single command which inserts an element (`insertElement` is enough);
- for a variant of an existing thing (a new kind of cartouche goes in `cartouches()`);
- to group commands by user interface ("the commands of menu X");
- if a good part of the typing state has to be added to `EditingSession`: it is probably typing.

A signal in the other direction: a domain which goes well beyond 450 lines (the size of `ZoneEditing`, the largest), or which deals with two unrelated things, should be split.

#### The recipe

1. The class, in `jsesh.ui.editor.workflow`:

   ```java
   /// Commands about foos (`%foo`).
   ///
   /// Obtained from the workflow (`JMDCEditorWorkflow#foos()`).
   public final class FooEditing {

       private final EditingSession session;

       /// @param session the editing session shared with the workflow.
       public FooEditing(EditingSession session) {
           this.session = session;
       }

       /// Inserts a foo at the cursor, after the sign being typed.
       ///
       /// @return false if a foo can't be put there.
       public boolean insert() {
           session.commitTyping();
           return session.scope().insertElementAt(
                   session.getCaret().getLocalInsertPosition(), new Foo().buildTopItem());
       }
   }
   ```

2. The field and the accessor in `JMDCEditorWorkflow`:

   ```java
   private final FooEditing foos = new FooEditing(session);

   public FooEditing foos() {
       return foos;
   }
   ```

3. The actions, labels, menus and tests, as in § 4.2.
4. The documentation: the *Editing commands* table of `programmer_documentation.md` (§ 10), and the glossary if a term is introduced.

Some conventions:

- names are short, the domain is already in the accessor (`zones().add()`, and not `addZone()`);
- a command which can be refused (for instance a line break in a cartouche) returns a `boolean`;
- what is common to several domains goes into a helper (`GroupingHelper`), rather than from one domain to another;
- `EditingSession` only grows if a domain really needs something which only the workflow knows how to do.

## 5. Design discussion

This section compares the architecture with what other editors do, with the classical patterns, and with what a "purist" object-oriented approach would have looked like. It answers four questions:

1. isn't this split a matter of modularisation rather than of object orientation, and what would the purist version look like? (§ 5.1 to 5.3)
2. how can one avoid a large class, even when it is a facade? (§ 5.4)
3. how do others expose their equivalent of the workflow? (§ 5.5)
4. could we have had a simple `JMDCEditor`, with actions carrying the complexity? (§ 5.6)

**A warning about sources.** The descriptions of other software (IntelliJ, Swing, ProseMirror, CodeMirror, VS Code, Eclipse, LibreOffice, Emacs) were written from memory, without re-reading their code. The broad outlines are reliable; the exact method names should be checked before using this as a reference.

### 5.1. Modularisation or objects?

Most of the `*Editing` classes don't model *things* (a zone, a cartouche), but *families of commands* which act on these things. They have no state of their own: a `session` field, and methods. In Java, a stateless class which groups functions around a shared context is a module.

Two of them do have a state: `InsertionEditing` (the state machine for choosing insertions) and, to a lesser extent, `CaretMoves` (the granularity of the cursor). `Typing` is an object in the full sense.

But it is not *only* modularisation. There is a purely modular way of splitting a large class: spreading it over several files without changing anything in the dependencies. This is what the `partial class`es of C# do, and it is what LibreOffice Writer does with its hierarchy of shells: `SwViewShell` ← `SwCursorShell` ← `SwEditShell` ← `SwFEShell` ← `SwWrtShell`, each level broken into dozens of `.cxx` files (one per theme: tables, glossary, fields...). The code is tidy, but each piece sees everything. The god object is still there; it is merely spread out.

In JSesh, each domain object only sees `EditingSession`. It cannot touch the current code, the separator, or the list of possibilities. This is the essential contribution of object orientation: **encapsulation behind a narrow interface**.

So we are in an intermediate situation, which is well known in the literature: services (Fowler would speak of *transaction scripts*, Evans of *application services*) on top of a model which carries part of the logic (`InnerEdit`, `EditingScope`, the `*Grouper`s, `Cartouche#setFill`...). This is a classical layered architecture.

As for terminology, `JMDCEditorWorkflow` corresponds to what Fowler calls a *Presentation Model* (2004), and to the *Application Model* of VisualWorks Smalltalk, the ancestor of MVVM's *ViewModel*: the state of the user interface (caret, selection, typing, mode) without the widget. This is precisely what makes tests without Swing possible.

### 5.2. Where other editors put their commands

**Almost no modern editor is "object purist"** about its commands:

| Editor           | Where the commands live                                         | Form                                                 |
| ---------------- | --------------------------------------------------------------- | ---------------------------------------------------- |
| Emacs            | interactive functions, organised by mode                        | free functions on the current buffer                 |
| ProseMirror      | `prosemirror-commands`, `prosemirror-tables`...                 | `(state, dispatch?, view?) => boolean`               |
| CodeMirror 6     | `@codemirror/commands`                                          | `(view) => boolean`                                  |
| VS Code / Monaco | command registry, by identifier                                 | functions registered under a name                    |
| Swing            | the `Action`s of `DefaultEditorKit`, `StyledEditorKit`          | one class per command, which retrieves its component |
| IntelliJ         | `AnAction` + `EditorActionHandler`                              | one class per command, chainable handlers            |
| Eclipse          | `Command` + `IHandler`, `ITextOperationTarget.doOperation(int)` | abstract command, concrete handler                   |

Two families emerge:

- **commands as functions** (Emacs, ProseMirror, CodeMirror, VS Code): the command is a function which receives a context. This is exactly what the methods of `ZoneEditing` or `CartoucheEditing` are, except that Java puts them into classes. ProseMirror and CodeMirror are today the references for structured editors, and their commands are functions organised into modules by domain. Our split is very close to this;
- **commands as objects** (Swing, IntelliJ, Eclipse): one class per command. This is the *Command* pattern, discussed below.

### 5.3. What a purist approach would look like

#### A rich model ("Tell, don't ask")

The logic would move into the objects of the model: `cartouche.setFill(true)`, `zone.unwrap()`, `quadrat.groupVertically()`. Part of it is already there (`Cartouche#setFill`, `InnerEdit`).

The limit: an editor command does not only bear on one object. It depends on the caret, the selection, the scope, the typing in progress, and it must go through the text model for undo. A `Cartouche` does not know where the caret is, and should not know it. There is always an "application" layer left above the model, and that layer is the one which has been split.

#### One class per command (the *Command* pattern)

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

- **menu activation comes for free**: `isApplicable` says whether the entry should be greyed out. ProseMirror gets the same thing without objects: a command called *without* `dispatch` only answers "I could apply". Our methods which return `false` when they don't apply are half-way there;
- it is open to extension: `jseshAppli` (or a plugin) adds commands without touching the workflow;
- macros, configurable shortcuts, command palette: everything goes through the registry.

Drawbacks:

- about 150 classes of a few lines each, and the logic of one domain (zones) ends up scattered over fifteen files. The shared private functions no longer have a natural home, unless one recreates a `ZoneHelper`, and we are back to a module;
- the API becomes less readable for a Java programmer: `registry.run(ActionsID.UNWRAP_ZONE)` instead of `workflow.zones().unwrap()`.

Besides, **JSesh already has the *Command* layer**: the Swing `Action`s. Today, most actions are one-line adapters to a method of the workflow (`EditingAction.of(editor, w -> w.zones().unwrap())`). The lambda *is* the command object. Purism would add a second layer of command objects next to the first one. This is the main reason for not doing it.

#### The *State* pattern for typing

The typing state (current code, separator, possibilities, `innerRetryPosition`, mode) is a state machine, and this is where the old code was the weakest (see [§ 1.2](#12-typing-was-driven-by-the-commands)). The reference editors handle the end of typing centrally:

- **Emacs**: the command loop knows `last-command`. `yank-pop` (`M-y`) replaces the last paste *only if* the previous command was a `yank`. This is very close to `nextPossibility`, which undoes the last insertion in order to replace it. Emacs does not force each command to say "I interrupt typing": it is the *next* command which looks at what happened before;
- **ProseMirror**: the *stored marks* (the "pending" bold when one types) are cleared automatically as soon as the selection changes, unless the transaction says otherwise;
- **IntelliJ**: the completion popup closes by itself on caret or document events.

We took the same idea: a default policy, applied automatically by observing the events, and a few commands which explicitly ask for something else. There are no *State* classes: the fields are still there, but they are encapsulated in `Typing`, and the transitions are no longer spread over the commands.

### 5.4. How to avoid the large class, even as a facade

**A facade is not a god class.** What makes a god class, in the sense of Lanza and Marinescu, is not the number of methods, but the combination of a lot of logic, low cohesion between fields and methods, and massive access to the data of other classes. A facade which mostly contains accessors and wiring is not a god class, even with many methods.

**Why typing was extracted.** After the first step, the fields of the workflow still formed two groups which didn't mix: the typing ones (code, separator, possibilities, mode) and the hub (model, caret, listeners, domain objects). This is the classical sign of two responsibilities in one class.

The most illuminating parallel is this one: **typing in JSesh is an input method (IME)**. A current code (`A1`), a choice between candidates (space to move to the next one, popup of the possibilities), then validation: this is exactly what an input method does for Chinese or Japanese (pinyin, kana → kanji). In a classical editor, the IME is *outside* the editor, and talks with it through a narrow protocol (`InputMethodRequests` in Java, `NSTextInputClient` under macOS). `Typing` plays this role for JSesh. It can be tested in isolation, and perhaps reused one day (a search field, the palette).

**Patterns which replace fixed accessors.** If we wanted adding a domain not to modify the facade at all, we could use:

- *Extension Object* (Gamma, 1997): `workflow.getExtension(ZoneEditing.class)`. This is Eclipse's `IAdaptable.getAdapter`. VS Code does the same with its contributions: each feature of the editor (search, folding, suggestions) is an object attached to the editor, retrieved with `editor.getContribution(ID)`;
- *Role Object* (Bäumer, Riehle): the same idea, centred on the roles of a single object.

`jseshAppli` could then register its own domains without the library knowing them. The drawback: we lose IDE completion and the compile-time check that the domain exists. For nine stable domains, the typed accessors are preferable.

**Other patterns, and where they already are:**

- *Mediator*: the inner class `Session` plays this role between the domains and typing;
- *Strategy*: `ArrowKeyPolicy` is one (logical / visual);
- *Interface Segregation*: this is exactly what `EditingSession` is;
- *Chain of Responsibility*: this is how IntelliJ handles typing (`TypedHandlerDelegate`, chained handlers which can intercept a character). It would be useful if input modes came to be layered one day; not needed today.

**A word about Java.** Part of the "large class" problem comes from Java itself. In Kotlin or C#, the commands of a domain could be *extension functions* on the session; in Smalltalk, method categories or class extensions. In Java, the domain object is the idiomatic way of getting the same thing, and it also brings the narrow interface.

### 5.5. Visibility of the workflow from outside

Today, one writes `editor.getWorkflow().moves().next()`. 48 files outside the tests call `getWorkflow()`. What do others do?

1. **Exposing the sub-objects** (our choice). IntelliJ: `editor.getCaretModel()`, `getSelectionModel()`, `getFoldingModel()`... Swing: `JTable.getSelectionModel()`, `getColumnModel()`. This is the most common choice for an API meant for programmers. The law of Demeter is violated (`a.b().c().d()`), but this is accepted when the sub-objects are stable and documented parts. A nuance: IntelliJ only exposes **interfaces** (`CaretModel`), and the implementations (`CaretModelImpl`) are outside the API. JSesh exposes concrete classes.
2. **Exposing named commands.** VS Code: `editor.trigger(source, 'editor.action.xxx', args)`; LibreOffice: the UNO dispatch URLs (`.uno:Bold`); Eclipse: `ITextOperationTarget.doOperation(int)`; Swing: `component.getActionMap().get(name)`. This gives a stable, scriptable API, independent of the internal structure; but it is untyped, and arguments are awkward to pass. JSesh **already has** this API, without having documented it as such: `editor.getActionMap().get(ActionsID.XXX)`.
3. **State + separate commands** (ProseMirror, CodeMirror): the view exposes its state and a `dispatch` method; the commands are functions from a separate library, which one applies to the view. The editor itself knows no command.

We keep `getWorkflow()` and the domain accessors: it is the natural API for a Java programmer, and the most verifiable one. The `ActionMap` with `ActionsID` is for menus, shortcuts and everything which needs a name (scripts, configuration).

### 5.6. A simple `JMDCEditor`, and actions which do the work?

**This is the Swing model.** It is exactly the architecture of `JTextComponent`:

- the component holds a `Document`, a `Caret`, a `Highlighter`, a `Keymap`, and an `EditorKit`;
- the commands (`DefaultEditorKit.DeletePrevCharAction`, `InsertBreakAction`, the actions of `StyledEditorKit`...) are `TextAction`s: they retrieve the component concerned (`getTextComponent(e)`) and modify it through its public API (`Document.remove`, `Caret.setDot`...);
- the component knows no command.

Emacs does the same: the buffer is simple, the commands are around it.

**Why it works less well for JSesh.** Three things make JSesh more difficult than a plain text editor, and all three require a state shared between commands:

1. **typing** (the current code, the separator, the possibilities). In Swing, the composed text of the IME is managed separately, in the component, precisely because no action can carry it;
2. **the memory of the last command**: `nextPossibility` undoes the last insertion in order to replace it. Independent actions would have to share this state somewhere;
3. **the scope** of the caret (text, content of a cartouche, of a zone): each action would have to recompute the `EditingScope`.

If we put this shared state into an object accessible to all actions, we have reinvented `EditingSession`. There is also a strong practical reason: Swing actions depend on `ActionEvent` and on a component, whereas the tests of the commands (`JMDCEditorPhilologyTest`, `JMDCEditorCaretMovesTest`...) run without a user interface.

**Where we stand.** In fact, we have almost reached the "simple editor + actions" form: the actions are mostly one-line adapters, the logic is in the domain commands, without Swing, and `JMDCEditor` has lost the commands, most delegations, the clipboard and the popups. What remains in it belongs mostly to the component: drawing, scrolling, view, style, scale, orientation, focus. With about 50 public methods, it is small by Swing standards.

### 5.7. Summary of the choices

**What we keep:**

- the narrow `EditingSession` interface: it is what distinguishes this split from merely arranging code into files;
- the commands grouped by domain, as in the reference editors (ProseMirror, CodeMirror, Emacs);
- the typed accessors (`zones()`, `cartouches()`...), as in IntelliJ;
- the Swing actions reduced to adapters, with the read-only guard in `EditingAction`;
- the end of the typing observed centrally, by `Typing`.

**What we decided not to do:**

- one class per command (pure *Command*): JSesh already has its command objects, the `Action`s;
- an *Extension Object* registry instead of the accessors: too much flexibility for nine stable domains;
- public interfaces + hidden implementations for each domain: a high cost, only justified if third parties had to provide their own implementations;
- moving to an immutable state with transactions (ProseMirror, CodeMirror): this is the state of the art, but JSesh's model is mutable, with an undo based on `ModelOperation`, and the rewrite would be out of all proportion to the gain.

## 6. The JavaScript port

`EditorSession` (`jsesh-js/packages/editor/src/session.ts`) received the second part of the treatment (the extraction of typing), in a slightly different form, because the port is simpler: the cursor can only be placed between top-level elements, and the commands are not split into domains.

- **`Typing`** (`jsesh-js/packages/editor/src/typing.ts`, `session.typing`) holds the current code, the separator, the possibilities, the input mode and the typing keys. It sees the session through `TypingHost`, the equivalent of `EditingSession`.
- **The end of typing**: in JS, all changes already went through the private method `changed()` of the session. This is where `typing.externalChange()` is called, with the same `asTyping` counter as in Java. Changes which touch neither the text nor the cursor (options, parse error) pass `keepTyping`.
- **Alignment with Java**: a move or a command no longer validates the current code; only `!` (`insertLineBreak()`) and `insertTab()` validate it first, like `commitTyping()`. The separator is now reset by all commands (`toggleRed`, `group` and `cartouche` forgot to do it).
- **Cmd-Z then space**: `changed()` already cleared the possibilities on every change, so this bug never existed in JS. A test now makes sure it stays so.
- **Deliberate divergence**: a sign from the palette (`insertSign`) is still typing in JS: `p:` then `t` from the palette gives `p:t`. In Java, it is inserted on its own.
- **API**: `possibilities`, `typeCharacter`, `acceptSeparator`, `nextPossibility`, `escape`, `backspace` and `delete` are in `session.typing`, without delegation. `handleKey`, `insertSign` and `state` stay on the session.
- **Input modes**: the web editor has the JSesh modes (latin, italic, bold, transliteration, uppercase transliteration, line numbers). The mode follows the text when the cursor moves, and transliteration separates Caps-Lock and Shift as in Java. Enter inserts a line break in text modes. There are no shortcuts: browsers keep Ctrl/Cmd-T and most of the others. One uses the `typingMode` property of `<jsesh-editor>` (not `inputMode`, which is already a standard property of `HTMLElement`), or the selector in the Vue toolbar and on the example page.

## 7. Open points

- **Greying out menus.** The actions of a read-only editor do nothing, but they are not greyed out. More generally, few actions know whether they apply (the cartouche settings do). We could use the methods which already know how to say it, or `canXxx` methods.
- **Read-only mode in `jseshAppli`.** The actions based on `AbstractCoreViewAction` have no common read-only test: only some of them check `isEditable()`.
- **Documenting the `ActionMap`** as a named API in `programmer_documentation.md`, alongside the typed API. The identifiers could also serve as a common vocabulary with the JS port, whose API differs (`session.cartouche()` on one side, `workflow.cartouches().add(...)` on the other).
- **`JMDCEditor`.** `doSearch` and `getOriginalDocumentCoordinates` are services on the text rather than on the component. One could also look at the split Swing makes between `JComponent` and its UI delegate: `MDCEditorMouseAndFocusController` and `MDCEditorKeyManager` already play part of that role.
- **The constructors of the `*Editing` classes** are public, but have no use outside the workflow. They can't simply be made package-private, as the workflow is in another package.
- **`MDCEditorKeyManager`** goes through `getWorkflow().typing()` for each key. We could give it the `Typing` directly; this is cosmetic.
- **The JS port**: `EditorSession` is still a flat class (about 540 lines), with the commands in it. The split into domains would apply to it too, in a separate phase.

## Appendix: the extraction of typing in detail

This was done on 17 December 2026.

### Figures

|                                                  | Before | After |
| ------------------------------------------------ | -----: | ----: |
| `JMDCEditorWorkflow` (lines)                     |  1,263 |   466 |
| `Typing` (lines, mostly moved code)              |      — |   761 |
| `EditingSession` methods about typing            |      5 |     3 |
| Calls to these methods in the domains            |     75 |     8 |

(`Typing` has grown a little since then, with the new management of transliteration.)

### Changes in the code

- **New**: `Typing`, in `jsesh.ui.editor`.
- **Rewritten**: `JMDCEditorWorkflow` (now a facade) and `EditingSession` (its javadoc gives the default policy, and the methods for the commands which need another behaviour).
- **Domains**: the calls to `interruptTyping()` and `forgetPossibilities()` were removed, and `clearMark()` became `getCaret().unsetMark()`, in the same place. These were mechanical changes, except for the two `keepingSeparator`.
- **Callers**: `getWorkflow().keyTyped(...)` became `getWorkflow().typing().keyTyped(...)`, with no delegating method. This affected `MDCEditorKeyManager`, `MDCEditorMouseAndFocusController`, `EditorPopups`, `SetModeAction`, five classes of `jseshAppli`, the `jseshSearch` form, and the tests.
- **Removed**: `addSameLevel()`, which had no caller.
- **Just before**: the events of the typing were separated from those of the text (`TypingListener` and `MDCModelEditionListener`), and `getCurrentCode()` now returns a `String`. It used to return the mutable `StringBuffer` of the workflow itself.

### Changes in behaviour

They are all intended. The first four follow from the rule "any external change ends the typing":

1. **Cmd-Z then space** no longer does a second undo (bug fixed).
2. **A sign added from outside** (palette, embedded signs, search) breaks the grouping: `A1:`, then C1 from the palette, then `B1` gives `A1 C1 B1`, and no longer `A1 C1:B1`.
3. **Extending the selection**, or selecting the line or the page, also clears the separator. Before, these commands only forgot the possibilities, or nothing at all.
4. **A direct move of the caret**, outside `moves()`, ends the typing too.

The fifth one is independent, and was done after a first trial:

5. **Transliteration**: capitals come from Caps-Lock, while Shift chooses the letter as in the MdC (`x` ḫ, `X` ẖ, Caps `x` Ḫ, Caps Shift `x` H̱), as on the JSesh transliteration keyboards. `^`, a dead key on a French keyboard, no longer has any effect; the "Uppercase Transliteration" mode of the menu remains, for one letter.

What did not change:

- the current code survives a move (`A1:B`, arrow: `B` is still there);
- a sign command without a selection keeps the separator (`A1:`, *reverse*, then `B1` gives `A1:B1`, with `A1` reversed);
- a line break first turns the current code into a sign.

### Tests

- `TypingResetTest` was added, with seven cases. Four of them failed on the old code: undo and possibilities, undo and separator, direct move of the caret, sign added from outside.
- `TypingTransliterationTest` covers Caps-Lock and Shift.
- The existing tests (`JMDCEditorSignEditingTest`, `JMDCEditorLinesTypingTest`, `JMDCEditorWorkflowPossibilitiesTest`, `JMDCEditorCaretMovesTest`...) passed with no other change than `typing()`, as did the full Gradle build and the JS tests.

## References

- M. Fowler, *Presentation Model* (2004), and *Patterns of Enterprise Application Architecture* (2002), for *Transaction Script* and *Service Layer*.
- E. Gamma, *Extension Object*, in *Pattern Languages of Program Design 3* (1997).
- D. Bäumer, D. Riehle *et al.*, *The Role Object Pattern* (1997).
- M. Lanza, R. Marinescu, *Object-Oriented Metrics in Practice* (2006), for the detection of god classes.
- E. Gamma, R. Helm, R. Johnson, J. Vlissides, *Design Patterns* (1994): *Command*, *State*, *Facade*, *Mediator*, *Strategy*, *Chain of Responsibility*.
- Source code: Swing (`javax.swing.text.DefaultEditorKit`, `JTextComponent`), IntelliJ Community (`com.intellij.openapi.editor.Editor`, `EditorActionHandler`, `TypedHandlerDelegate`), ProseMirror (`prosemirror-commands`, `prosemirror-state`), CodeMirror 6 (`@codemirror/commands`), VS Code (`IEditorContribution`), LibreOffice (`sw/source/uibase/inc/wrtsh.hxx`), Emacs (`simple.el`, `yank-pop`).
