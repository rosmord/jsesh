/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

/// The editing state machine: no DOM, no drawing. It follows the behaviour of
/// JSesh's editor (`JMDCEditorWorkflow`), but works at the level of quadrats
/// only: the cursor stands between top items.
///
/// The typing in progress (code being typed, separator, possibilities) is
/// the session's `typing` (see `typing.ts`). Every change of the text, the
/// cursor or the selection is passed to it: a change it didn't make ends the
/// typing in progress, so the commands don't have to.
///
/// A view (see `EditorView`, or your own) shows the session's text and
/// forwards keys and mouse positions to it. Groups (stacks, ligatures,
/// cartouches) are built by writing the items in MdC and reading them back.

import {
  Cadrat,
  DEFAULT_DOCUMENT_PREFERENCES,
  DEFAULT_MARGIN_NOTE_PARAMETERS,
  HieroglyphicText,
  MarginNote,
  parseMdc,
  Tab,
  toMdc,
  writeMdcDocument,
  type LineAlignment,
  type MarginNoteParameters,
  type StyleChanges,
  type TopItem,
} from "@jsesh/core";
import { LogicalArrowKeyPolicy, type ArrowKeyPolicy } from "./arrows.js";
import { editTabLine, moveTabChange, type TabLineChange } from "./tabs.js";
import { Typing, type InputMode, type TypingHost } from "./typing.js";

/// What the session needs to know about a key press. A DOM `KeyboardEvent` fits.
export interface KeyInput {
  key: string;
  ctrlKey?: boolean;
  metaKey?: boolean;
  shiftKey?: boolean;
  altKey?: boolean;
  /// The state of a modifier (`"CapsLock"`): in transliteration, Caps-Lock gives capitals.
  getModifierState?(key: string): boolean;
}

/// A snapshot of the session, for what is shown around the editor.
export interface EditorState {
  /// The text, as MdC.
  readonly mdc: string;
  /// The code being typed.
  readonly code: string;
  /// The separator typed after the previous sign (`" "` for none).
  readonly separator: string;
  /// What the keys produce: sign codes, letters, line numbers (`typing.setMode`).
  readonly mode: InputMode;
  /// The cursor: the number of top items before it.
  readonly caret: number;
  /// The number of top items.
  readonly length: number;
  /// The number of selected top items.
  readonly selection: number;
  /// The selected range of top items: `[selectionStart, selectionEnd[`. Both are `caret` if nothing is selected.
  readonly selectionStart: number;
  readonly selectionEnd: number;
  /// The last error (an unreadable code...), if any.
  readonly error: string | undefined;
  readonly canUndo: boolean;
  readonly canRedo: boolean;
}

/// Tells what a change affected.
export interface EditorChange {
  /// True if the text must be laid out again. If false, only the cursor, the selection or the typed code changed.
  readonly layout: boolean;
}

/// Style options which concern the editing (`textDirection`, `textOrientation`...).
export type EditorOptions = NonNullable<StyleChanges["options"]>;

interface Snapshot {
  text: HieroglyphicText;
  caret: number;
}

const MAX_UNDO = 200;

export class EditorSession {
  private _text = new HieroglyphicText();
  private _caret = 0;
  private _mark: number | null = null;
  private _error: string | undefined;
  private _options: EditorOptions = {};
  /// How the arrow keys move the cursor (see `arrows.ts`). Never changed automatically.
  arrowPolicy: ArrowKeyPolicy = new LogicalArrowKeyPolicy();
  private readonly undoStack: Snapshot[] = [];
  private readonly redoStack: Snapshot[] = [];
  private readonly listeners = new Set<(change: EditorChange) => void>();
  private cachedState: EditorState | undefined;

  /// The typing in progress: the code being typed, the separator, the
  /// possibilities for the last sign (`typing.possibilities`).
  readonly typing: Typing = new Typing(this.createTypingHost());

  // ---- Observing

  /// Calls `listener` after each change. Returns a function which removes it.
  /// Together with `state`, it fits `useSyncExternalStore` (React) and similar APIs.
  subscribe(listener: (change: EditorChange) => void): () => void {
    this.listeners.add(listener);
    return () => this.listeners.delete(listener);
  }

  /// The current state. The same object is returned until the next change.
  get state(): EditorState {
    if (this.cachedState === undefined) {
      const [start, end] = this.selectionRange();
      this.cachedState = {
        mdc: toMdc(this._text),
        code: this.typing.code,
        separator: this.typing.separator,
        mode: this.typing.mode,
        caret: this._caret,
        length: this._text.topItems.length,
        selection: end - start,
        selectionStart: start,
        selectionEnd: end,
        error: this._error,
        canUndo: this.undoStack.length > 0,
        canRedo: this.redoStack.length > 0,
      };
    }
    return this.cachedState;
  }

  /// The text being edited. Don't change it directly: use the session's commands, so that views are told.
  get text(): HieroglyphicText {
    return this._text;
  }

  get options(): Readonly<EditorOptions> {
    return this._options;
  }

  get isVertical(): boolean {
    return this._options.textOrientation === "VERTICAL";
  }

  get isRightToLeft(): boolean {
    return this._options.textDirection === "RIGHT_TO_LEFT";
  }

  /// Changes the style options (`textDirection`, `textOrientation`...).
  setOptions(options: EditorOptions): void {
    this._options = { ...this._options, ...options };
    this.changed({ keepTyping: true });
  }

  /// Replaces the whole text. Returns false if `mdc` can't be read.
  setMdc(mdc: string, { undoable = true } = {}): boolean {
    let text: HieroglyphicText;
    try {
      text = parseMdc(mdc);
    } catch {
      return false;
    }
    this.setText(text, { undoable });
    return true;
  }

  /// Replaces the whole text with a model (which the session then owns).
  setText(text: HieroglyphicText, { undoable = true } = {}): void {
    if (undoable) this.saveForUndo();
    this._text = text;
    this._caret = text.topItems.length;
    this._mark = null;
    this.typing.reset();
    this.typing.followCaret();
    this.changed();
  }

  /// The text as a JSesh document (`.gly` file).
  document(): string {
    return writeMdcDocument({ preferences: DEFAULT_DOCUMENT_PREFERENCES, text: this._text });
  }

  // ---- Commands

  /// Inserts a sign, as if its code had been typed and followed by a space:
  /// it is grouped with the separator just typed (unlike JSesh, where a sign
  /// from the palette stands alone).
  insertSign(code: string): void {
    this.typing.insertSign(code);
  }

  /// Inserts MdC text at the cursor (replacing the selection).
  insertMdc(mdc: string): void {
    const items = this.read(mdc);
    if (items === undefined) return;
    this.saveForUndo();
    this.replaceSelection(items);
    this.changed();
  }

  /// Inserts a line break (`!`) at the cursor, after the sign being typed.
  insertLineBreak(): void {
    this.typing.commit();
    this.insertMdc("!");
  }

  /// Groups the selection with `separator` (`:`, `*` or `&`); without a
  /// selection, the two quadrats before the cursor.
  group(separator: string): void {
    const [start, end] = this._mark === null ? [Math.max(0, this._caret - 2), this._caret] : this.selectionRange();
    const group = this.buildGroup(this._text.topItems.slice(start, end), separator);
    if (group === undefined) return;
    this.saveForUndo();
    this.replaceRange(start, end, group);
    this.changed();
  }

  /// Puts the selection (or the quadrat before the cursor) in a cartouche.
  cartouche(): void {
    const [start, end] = this.selectionOrPrevious();
    if (start === end) return;
    const items = this.read("<-" + this._text.topItems.slice(start, end).map(itemMdc).join("-") + "->");
    if (items === undefined) return;
    this.saveForUndo();
    this.replaceRange(start, end, items);
    this.changed();
  }

  /// Writes the selection (or the quadrat before the cursor) in red, or back
  /// in black if its first item is red.
  toggleRed(): void {
    const [start, end] = this.selectionOrPrevious();
    if (start === end) return;
    this.saveForUndo();
    const items = this._text.topItems.slice(start, end);
    const red = !items[0].isRed;
    for (const item of items) item.state.isRed = red;
    this.changed();
  }

  // ---- Dynamic tabs (`%tab`)
  //
  // Tabs are laid out in zones only; in the top-level text they are read, saved and ignored. The
  // commands work on the top-level items, which is where the cursor is.

  /// Inserts a dynamic tab (`%tab`) at the cursor (replacing the selection).
  insertTab(): void {
    this.typing.commit();
    this.saveForUndo();
    this.replaceSelection([new Tab()]);
    this.changed();
  }

  /// Moves the tab near the cursor to the next tab stop: the following tabs of the line move
  /// forward too if needed. The tab is the first one in the selection, or else the one just
  /// before the cursor, or else the one just after it. Returns false if there is no such tab.
  moveTabToNextStop(): boolean {
    return this.changeTabLine(moveTabChange(1));
  }

  /// Moves the tab near the cursor to the previous tab stop (see `moveTabToNextStop`). Returns
  /// false if there is no tab near the cursor, or if it can't move back (it would reach the stop
  /// of the previous tab, or stop 0).
  moveTabToPreviousStop(): boolean {
    return this.changeTabLine(moveTabChange(-1));
  }

  /// Sets the alignment of the cell before the tab near the cursor (the tab is found as for
  /// `moveTabToNextStop`). Returns false if there is no tab near the cursor, or if it already
  /// has this alignment.
  setTabAlignment(alignment: LineAlignment): boolean {
    return this.changeTabLine((line, position) => {
      const tab = line[position] as Tab;
      if (tab.alignment === alignment) return undefined;
      const result = [...line];
      result[position] = tab.withAlignment(alignment);
      return result;
    });
  }

  /// Applies a change to the line of the tab near the cursor. The change is undone in one step,
  /// and the cursor and the selection stay. Returns false if nothing was changed.
  private changeTabLine(change: TabLineChange): boolean {
    const edit = editTabLine(this._text.topItems, this._caret, this._mark, change);
    if (edit === undefined) return false;
    const line = this._text.topItems.slice(edit.start, edit.end);
    this.saveForUndo();
    // The items which are the same objects stay where they are.
    edit.items.forEach((item, i) => {
      if (item === line[i]) return;
      this._text.removeItems(edit.start + i, edit.start + i + 1);
      this._text.insertItemsAt(edit.start + i, [item]);
    });
    this.changed();
    return true;
  }

  // ---- Margin notes (`%inmargin`)
  //
  // The cursor stands between top items: it can't enter the note. The commands work on the margin
  // note which is the first one in the selection, else the item just before the cursor, else the
  // one just after it. In JSesh itself, the cursor is inside the note.

  /// The settings of the margin note near the cursor, or `undefined` if there is none.
  marginNoteParameters(): MarginNoteParameters | undefined {
    const index = this.marginNoteNearCaret();
    return index < 0 ? undefined : (this._text.topItems[index] as MarginNote).marginNoteParameters;
  }

  /// Changes the settings of the margin note near the cursor (see `marginNoteParameters`). The
  /// change is undone in one step; the cursor and the selection stay. Returns false if there is no
  /// such note, or if it already has these settings. Values out of range get their default, as in
  /// JSesh (a scale of 0 or less, a negative `sep`).
  setMarginNoteParameters(parameters: MarginNoteParameters): boolean {
    const index = this.marginNoteNearCaret();
    if (index < 0) return false;
    const old = this._text.topItems[index] as MarginNote;
    const normalised: MarginNoteParameters = {
      position: parameters.position,
      scale: parameters.scale > 0 ? parameters.scale : DEFAULT_MARGIN_NOTE_PARAMETERS.scale,
      sep: parameters.sep >= 0 ? parameters.sep : DEFAULT_MARGIN_NOTE_PARAMETERS.sep,
    };
    const current = old.marginNoteParameters;
    if (
      current.position === normalised.position &&
      current.scale === normalised.scale &&
      current.sep === normalised.sep
    ) {
      return false;
    }
    this.saveForUndo();
    const note = old.deepCopy();
    note.marginNoteParameters = normalised;
    this._text.removeItems(index, index + 1);
    this._text.insertItemsAt(index, [note]);
    this.changed();
    return true;
  }

  /// The index of the margin note near the cursor, or -1.
  private marginNoteNearCaret(): number {
    const items = this._text.topItems;
    if (this._mark !== null) {
      for (let i = Math.min(this._caret, this._mark); i < Math.max(this._caret, this._mark); i++) {
        if (items[i] instanceof MarginNote) return i;
      }
    }
    if (this._caret > 0 && items[this._caret - 1] instanceof MarginNote) return this._caret - 1;
    if (this._caret < items.length && items[this._caret] instanceof MarginNote) return this._caret;
    return -1;
  }

  undo(): void {
    this.swapWith(this.undoStack, this.redoStack);
  }

  redo(): void {
    this.swapWith(this.redoStack, this.undoStack);
  }

  /// Notifies the listeners again (to show the state in an MdC field, for instance).
  refresh(): void {
    this.changed({ layout: false, keepTyping: true });
  }

  /// Handles a key press, as the editor would. Returns true if the key was used (the caller should then
  /// prevent the browser's default action).
  handleKey(e: KeyInput): boolean {
    const key = e.key;
    // Ctrl+Alt is AltGr on Windows: it types characters.
    if (e.metaKey || (e.ctrlKey && !e.altKey)) {
      const lower = key.toLowerCase();
      if (lower === "z") {
        if (e.shiftKey) this.redo();
        else this.undo();
      } else if (lower === "y") this.redo();
      else if (lower === "a") this.selectAll();
      else return false; // Leave copy, reload... to the browser.
      return true;
    }
    if (this.moveKey(key, e.shiftKey === true)) return true;
    // In hieroglyphs, '!' is a line break (and Enter ends the quadrat); in
    // the other modes, '!' is a letter, and Enter is a line break.
    if ((key === "!" && this.typing.mode === "HIEROGLYPHS") || (key === "Enter" && this.typing.mode !== "HIEROGLYPHS")) {
      this.insertLineBreak();
      return true;
    }
    return this.typing.handleKey(e);
  }

  // ---- Moving

  /// Handles the arrows, Home and End. Returns false for other keys. The arrows are interpreted by `arrowPolicy`.
  moveKey(key: string, extend: boolean): boolean {
    const step = key.startsWith("Arrow") ? this.arrowPolicy.step(key, this) : undefined;
    let target: number;
    if (step !== undefined) target = this._caret + step;
    else if (key.startsWith("Arrow")) return false;
    else if (key === "Home") target = 0;
    else if (key === "End") target = this._text.topItems.length;
    else return false;
    this.moveCaret(target, extend);
    return true;
  }

  /// Moves the cursor between top items; with `extend`, the selection grows.
  moveCaret(position: number, extend = false): void {
    if (extend && this._mark === null) this._mark = this._caret;
    if (!extend) this._mark = null;
    this._caret = Math.max(0, Math.min(position, this._text.topItems.length));
    if (this._mark === this._caret) this._mark = null;
    if (!extend) this.typing.followCaret();
    this.changed({ layout: false });
  }

  selectAll(): void {
    this._mark = 0;
    this._caret = this._text.topItems.length;
    this.changed({ layout: false });
  }

  // ---- Internals

  /// Reads MdC text as a list of top items; records an error if it can't.
  private read(mdc: string): TopItem[] | undefined {
    try {
      const items = [...parseMdc(mdc).topItems];
      this._error = undefined;
      return items;
    } catch (error) {
      this._error = `Can't read “${mdc}”: ${error instanceof Error ? error.message : String(error)}`;
      this.changed({ layout: false, keepTyping: true });
      return undefined;
    }
  }

  /// A group of quadrats, built by writing them in MdC with the separator.
  /// Returns undefined if they can't be grouped.
  private buildGroup(items: readonly TopItem[], separator: string): TopItem[] | undefined {
    if (items.length < 2 || !items.every((i) => i instanceof Cadrat)) return undefined;
    let parts = items.map(itemMdc);
    if (separator === "*") parts = parts.map((p) => (p.includes(":") ? `(${p})` : p));
    // Only simple signs make ligatures.
    if (separator === "&" && !parts.every((p) => /^[A-Za-z0-9]+$/.test(p))) return undefined;
    const group = this.read(parts.join(separator));
    if (group !== undefined && items[0].isRed) for (const g of group) g.state.isRed = true;
    return group;
  }

  private replaceRange(start: number, end: number, items: readonly TopItem[]): void {
    this._text.removeItems(start, end);
    this._text.insertItemsAt(start, items);
    this._caret = start + items.length;
    this._mark = null;
  }

  private replaceSelection(items: readonly TopItem[]): void {
    const [start, end] = this.selectionRange();
    this.replaceRange(start, end, items);
  }

  private selectionRange(): [number, number] {
    if (this._mark === null) return [this._caret, this._caret];
    return [Math.min(this._caret, this._mark), Math.max(this._caret, this._mark)];
  }

  private selectionOrPrevious(): [number, number] {
    return this._mark === null ? [Math.max(0, this._caret - 1), this._caret] : this.selectionRange();
  }

  private saveForUndo(): void {
    this.undoStack.push(this.snapshot());
    if (this.undoStack.length > MAX_UNDO) this.undoStack.shift();
    this.redoStack.length = 0;
  }

  private snapshot(): Snapshot {
    return { text: this._text.deepCopy(), caret: this._caret };
  }

  private swapWith(from: Snapshot[], to: Snapshot[]): void {
    const previous = from.pop();
    if (previous === undefined) return;
    to.push(this.snapshot());
    this._text = previous.text;
    this._caret = previous.caret;
    this._mark = null;
    this.changed();
  }

  /// Tells the typing, then the listeners. With `keepTyping`, the change
  /// touches neither the text nor the cursor (options, an error...): it
  /// doesn't end the typing in progress.
  private changed({ layout = true, keepTyping = false } = {}): void {
    this.cachedState = undefined;
    if (!keepTyping) this.typing.externalChange();
    for (const listener of [...this.listeners]) listener({ layout });
  }

  /// The view of this session given to `typing`.
  private createTypingHost(): TypingHost {
    return {
      caret: () => this._caret,
      length: () => this._text.topItems.length,
      selectionRange: () => this.selectionRange(),
      itemsBetween: (start, end) => this._text.topItems.slice(start, end),
      replaceRange: (start, end, items) => this.replaceRange(start, end, items),
      read: (mdc) => this.read(mdc),
      buildGroup: (items, separator) => this.buildGroup(items, separator),
      saveForUndo: () => this.saveForUndo(),
      textBeforeLastChange: () => this.undoStack.at(-1)?.text,
      restoreText: (text) => {
        this._text = text;
      },
      clearSelection: () => {
        this._mark = null;
      },
      clearError: () => {
        this._error = undefined;
      },
      notify: (layout) => this.changed({ layout }),
    };
  }
}

/// The MdC of one top item, without its colour (kept apart, in its state).
function itemMdc(item: TopItem): string {
  return toMdc(new HieroglyphicText([item.deepCopy()]))
    .replace(/\$[rb]-?/g, "")
    .replace(/-+$/, "")
    .trim();
}
