# The new editor architecture (`JMDCEditor` and its *workflow*)

December 2026.

The document can be read at several levels:

1. [the previous state](#1-the-previous-state), to know where we come from;
2. [a bird's-eye view](#2-a-birds-eye-view), to know who does what;
3. [how it works](#3-how-it-works), to follow a command from the key to the screen;
4. [adding things](#4-adding-a-feature), in an existing domain or in a new one.

## 1. The previous state

Two classes did almost everything:

| Class                 | Lines | Public methods (approx.) |
| --------------------- | ----: | -----------------------: |
| `JMDCEditorWorkflow`  | 3,632 |                      190 |
| `JMDCEditor`          | 1,785 |                       95 |

- `JMDCEditorWorkflow` mixed typing (current code, separator, possibilities) with all the commands. Each new feature (zones, tabs, cartouches, pictures, marginal notes, insertions) added its own `xxxAtCaret` methods, and sometimes its own fields.
- `JMDCEditor` also contained the display options, the clipboard, the popups, and a lot of methods which only delegated to the *workflow*.
- `DelegatingAction` found methods **by their name**, through reflection. A renamed method produced a menu item which did nothing, with only a trace in the log.
- Read-only mode was not handled uniformly by the actions.

## 2. A bird's-eye view

The principle fits in three sentences:

- the *workflow* keeps **the typing**;
- each family of commands has **its own object**, in the `jsesh.ui.editor.workflow` package;
- these objects only see the *workflow* through a small interface, `EditingSession`.

```plantuml
@startuml
skinparam componentStyle rectangle

package "jsesh.ui.editor" {
  [JMDCEditor\n(Swing component)] as Editor
  [Actions\nEditingAction, DelegatingAction] as Actions
  [EditorDisplayOptions\nEditorClipboard\nEditorPopups] as Helpers
  [JMDCEditorWorkflow\n(typing, undo, insertion, deletion)] as Workflow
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
Workflow *-- Domains
Workflow -up- EditingSession : implements
Domains --> EditingSession
Workflow --> Model
Domains --> Model
Model ..> Workflow : events
Workflow ..> Editor : listeners
@enduml
```

`jsesh.ui.editor.workflow` imports **no** `jsesh.ui` package: it thus sits below the rest of the editor. It must stay that way (a command which needs Swing has no place there).

### The nine domains

| Accessor         | Class              | Responsibility                                                  |
| ---------------- | ------------------ | --------------------------------------------------------------- |
| `moves()`        | `CaretMoves`       | moves, selection, cursor granularity                            |
| `signs()`        | `SignEditing`      | size, rotation, reversal, shading, word endings of *signs*      |
| `groups()`       | `GroupEditing`     | quadrats, stacks, ligatures, colour and shading of whole elements |
| `insertions()`   | `InsertionEditing` | `%insert`, and the choice of the way to insert                  |
| `lines()`        | `LineEditing`      | line and page breaks, numbers, alignment, tabs                  |
| `zones()`        | `ZoneEditing`      | zones, marginal notes, free elements                            |
| `cartouches()`   | `CartoucheEditing` | creation and settings (`fill`, `kern`, `square`)                |
| `pictures()`     | `PictureEditing`   | `%picture`                                                      |
| `philology()`    | `PhilologyEditing` | philological marks, as signs or as structure                    |

And three helpers on the `JMDCEditor` side:

| Accessor                     | Class                  | Responsibility                             |
| ---------------------------- | ---------------------- | ------------------------------------------ |
| `editor.getDisplayOptions()` | `EditorDisplayOptions` | kerning marks, line break marks, limits... |
| `editor.clipboard()`         | `EditorClipboard`      | copy, cut, paste                           |
| `editor.popups()`            | `EditorPopups`         | shading, list of possible signs, insertions |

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

class JMDCEditorWorkflow {
  -currentCode
  -currentSeparator
  -mode : InputMode
  +keyTyped(char)
  +doBackspace()
  +doDelete()
  +insertElement(ModelElement)
  +undo()
  +redo()
  +moves()
  +signs()
  +zones()
  ...()
}

class PossibilitiesHandler

interface EditingSession {
  getModel()
  getCaret()
  scope()
  selectedItems()
  interruptTyping()
  forgetPossibilities()
  commitTyping()
  clearMark()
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
JMDCEditorWorkflow *-- PossibilitiesHandler
JMDCEditorWorkflow +-- Session
EditingSession <|.. Session
JMDCEditorWorkflow *-- CartoucheEditing
JMDCEditorWorkflow *-- SignEditing
JMDCEditorWorkflow *-- LineEditing
JMDCEditorWorkflow *-- Others
CartoucheEditing --> EditingSession
SignEditing --> EditingSession
LineEditing --> EditingSession
Others --> EditingSession
CartoucheEditing ..> GroupingHelper
EditingSession ..> EditingScope : creates
EditingSession --> MDCCaret
EditingSession --> HieroglyphicTextModel
EditingScope --> HieroglyphicTextModel
@enduml
```

### 3.2. Two entry paths

**Typing.** `MDCEditorKeyManager` receives the characters and passes them to `workflow.keyTyped(...)`. The *workflow* accumulates the code, handles the separators (space, `*`, `:`, `&`) and cycles through the possibilities. Two exceptions are dealt with first, because they open a popup: `#` (shading) and Shift-Space (choice of the sign).

**Commands.** Menus and shortcuts go through the editor's `ActionMap`:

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

User -> A : menu or shortcut
A -> E : isEditable() ?
alt editable editor
  A -> W : signs()
  A -> S : reverse()
  S -> ES : forgetPossibilities()
  S -> ES : scope()
  S -> Sc : getTopItemsBetween(min, max)
  note right of S : we modify **copies**
  S -> Sc : replaceElement(min, max, copies)
  Sc -> M : undoable modification
  M --> W : TextEvent
  W --> E : listeners (textEdited)
  E -> E : view update
end
@enduml
```

### 3.3. The rules to know

**Copy, modify, replace.** A command never modifies the elements of the text in place. It takes copies from the *scope*, modifies them, and puts them back. This is what gives us undo, and the view update. No command has to redraw anything.

**Work in the *scope*.** The cursor can be in the text, in a cartouche or in a zone. We go through `session.scope()`, with the **local** positions of the cursor (`getLocalInsertPosition()`, `getLocalMinPosition()`...), and not through the model directly.

**Don't keep anything from the model.** The text and the cursor change when another document is loaded: ask the session for them every time.

**Say what happens to the current typing.** This is the trickiest point.

| Call                    | Effect                                                              | When                                                      |
| ----------------------- | ------------------------------------------------------------------- | --------------------------------------------------------- |
| `interruptTyping()`     | forgets the possibilities **and** the separator                     | general case: the next sign will start a new quadrat      |
| `forgetPossibilities()` | forgets the possibilities, **keeps** the separator                  | we modify the last sign (`A1:`, then *reverse*)           |
| `commitTyping()`        | first turns the current code into a sign, as space would            | we insert *after* what is being typed (line break, tab)   |
| `clearMark()`           | removes the selection (and the separator)                           | the selection is going to disappear                       |

**Read-only mode is tested in the action**, not in the *workflow*. `EditingAction#actionPerformed` is `final`: it only calls `edit(e)` if `editor.isEditable()`. In `MDCEditorKeyManager`:

- `addEditingAction(ID, command)` for everything which modifies the text;
- `addDelegateAction(ID, command)` for moves and selection.

The command is a *lambda* (`w -> w.zones().unwrap()`): the compiler checks it.

## 4. Adding a feature

### 4.0. Where should it go?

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
  :JMDCEditorWorkflow;
  stop
elseif (Deals with something a domain\nalready takes care of?) then (yes)
  :this domain (§ 4.1);
  stop
elseif (Simple insertion of an element?) then (yes)
  :workflow.insertElement(...);
  stop
else (no)
  :new domain (§ 4.2);
  stop
endif
@enduml
```

To find the domain, the rule is: **a command is filed under the name of what it creates or modifies in the text**. Thus, philological marks are not in `groups()`, even though they surround the selection.

A separate question: does the command need a dialog or a popup? The choice of the domain does not change, but the user interface stays **outside**: in `EditorPopups` for an editor popup, in `jseshAppli` for a dialog. The domain receives values (`ZoneParameters`, `PictureParameters`...) and knows nothing about Swing.

### 4.1. The feature belongs to an existing set

Let's take a fictitious example: a new sign attribute, `\foo`.

1. **The command**, in `SignEditing`. The existing `apply` method already handles the selection, the last sign and the current typing:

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
6. **A test** on the *workflow* alone, without Swing:

   ```java
   HieroglyphicTextModel model = new HieroglyphicTextModel();
   model.setMDCCode("A1-B1");
   JMDCEditorWorkflow w = new JMDCEditorWorkflow(model,
           code -> PossibilitiesList.ofSigns(code, List.of(code)));
   w.moves().setCursor(new MDCPosition(2));
   w.signs().toggleFoo();
   // assertEquals(..., w.getMDCCode());
   ```

If the command has parameters or a state (check mark in a menu), we write an action class which extends `EditingAction`, like `SetTabAlignmentAction`. If it depends on the active view (dialog, check mark refreshed when the menu opens), it goes in `jseshAppli` and extends `AbstractCoreViewAction`, like `ToggleCartoucheKernAction`. Beware: the latter don't have, for now, any read-only test.

If the feature also touches the model, the MdC or the drawing (which is the case for a real new attribute), there is in addition the parser, the writer, the *layout*, and then, in a second phase, the JavaScript port.

For a cartouche setting, the model to follow is `setFlagAtCaret` in `CartoucheEditing`.

### 4.2. The feature is really new

#### Criteria (proposal)

A new domain is justified if **the thing is new in the text** (it is neither a sign, nor a group, nor a line, nor a zone, etc.) **and** if at least one of these criteria holds:

- there are several commands about it (typically: create, read the settings, change them);
- they share some logic, for instance "which object is at the cursor?";
- the command has **its own state** between two actions (the current choice of `InsertionEditing`).

Conversely, **no** new domain:

- for a single command which inserts an element (`insertElement` is enough);
- for a variant of an existing thing (a new kind of cartouche goes in `cartouches()`);
- to group commands by user interface ("the commands of menu X");
- if half of the *workflow* state has to be added to `EditingSession`: it is probably typing.

A signal in the other direction: a domain which goes well beyond 450 lines (`ZoneEditing`, the largest), or which deals with two unrelated things, should be split.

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

3. The actions, labels, menus and tests, as in § 4.1.
4. The documentation: the *Editing commands* table of `programmer_documentation.md` (§ 10), and the glossary if a term is introduced.

Some conventions:

- names are short, the domain is already in the accessor (`zones().add()`, and not `addZone()`);
- a command which can be refused (for instance a line break in a cartouche) returns a `boolean`;
- what is common to several domains goes into a *helper* (`GroupingHelper`), rather than from one domain to another;
- `EditingSession` only grows if a domain really needs something which only the *workflow* knows how to do.

## 5. Open points

- `JMDCEditorWorkflow` still has 1,270 lines and 58 public methods. The choice among possibilities could become a `possibilities()`.
- The class javadoc of `JMDCEditorWorkflow` ("far too large a class" and its TODOs) predates the split.
- The javadoc of `EditingSession#interruptTyping()` says it finishes the current sign. In fact, it forgets the possibilities and the separator, but the typed code stays in the buffer.
- The actions of a read-only editor are not greyed out.
