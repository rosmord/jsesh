/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

/// The typing in progress of an `EditorSession`, as JSesh's `Typing`: the code
/// being typed (`A1`), the separator which will join the next sign to the
/// previous one (`:`, `*`, `&`; a space if none), and the possibilities for
/// the sign just entered (a second space replaces it by the next one).
///
/// ## When the typing ends
///
/// The session's commands don't end the typing themselves. The session tells
/// this object about every change of its text, cursor or selection
/// (`externalChange`); a change which this object didn't make itself ends the
/// typing in progress: the possibilities are forgotten, and the next sign
/// won't be grouped with the previous one. The code being typed is kept.
/// Commands which insert something *after* the sign being typed (a line
/// break, a tab) call `commit` first. This relies on the session telling its
/// changes synchronously.
///
/// Unlike JSesh, a sign from the palette (`insertSign`) is typing: it is
/// grouped with the separator just typed (`p:`, then `t` from the palette,
/// gives `p:t`).
///
/// ## Input modes
///
/// What the keys produce depends on the `mode` (`InputMode`): sign codes, or
/// letters (latin, italic, bold, transliteration), or line numbers. After a
/// move of the cursor, the mode follows the text around it (`followCaret`).
/// In transliteration, as in the transliteration keyboards of JSesh, Shift
/// and Caps-Lock are separate: Shift chooses the letter, following the Manuel
/// de Codage (`x` gives ḫ, `X` gives ẖ), and Caps-Lock makes it a capital
/// (Ḫ, H̱). `^` does nothing there.

import { AlphabeticCharacter, Cadrat, Superscript, type HieroglyphicText, type TopItem } from "@jsesh/core";
import type { KeyInput } from "./session.js";

/// What the keys produce, as JSesh's `InputMode`.
///
/// - `HIEROGLYPHS`: Manuel de Codage codes for hieroglyphs;
/// - `LATIN`, `ITALIC`, `BOLD`, `TRANSLITERATION`: letters of a script;
/// - `UPPERCASE_TRANSLITERATION`: one capital transliteration letter, then
///   back to `TRANSLITERATION`;
/// - `LINE_NUMBER`: line numbers (`|vo, 3`).
export type InputMode =
  | "HIEROGLYPHS"
  | "LATIN"
  | "ITALIC"
  | "BOLD"
  | "TRANSLITERATION"
  | "UPPERCASE_TRANSLITERATION"
  | "LINE_NUMBER";

/// All the input modes, in the order of JSesh's menu.
export const INPUT_MODES: readonly InputMode[] = [
  "HIEROGLYPHS",
  "LATIN",
  "ITALIC",
  "BOLD",
  "TRANSLITERATION",
  "UPPERCASE_TRANSLITERATION",
  "LINE_NUMBER",
];

/// The MdC script letter (`+l`...) of the letters typed in a mode, if it types letters.
const SCRIPT_LETTER: Partial<Record<InputMode, string>> = {
  LATIN: "l",
  ITALIC: "i",
  BOLD: "b",
  TRANSLITERATION: "t",
  UPPERCASE_TRANSLITERATION: "t",
};

/// The mode for the letters of a script, if there is one.
const MODE_FOR_SCRIPT: Partial<Record<string, InputMode>> = {
  LATIN: "LATIN",
  ITALIC: "ITALIC",
  BOLD: "BOLD",
  TRANSLITERATION: "TRANSLITERATION",
};

/// Proposes the texts (in MdC) that can be inserted for a code typed by the
/// user, the preferred one first: see `Typing.possibilities`.
export type PossibilityProvider = (code: string) => readonly string[];

/// What `Typing` needs from the session (`EditingSession` in JSesh). The
/// session implements it privately.
export interface TypingHost {
  /// The cursor: the number of top items before it.
  caret(): number;
  /// The number of top items.
  length(): number;
  /// The selected range of top items (`[caret, caret]` if none).
  selectionRange(): [number, number];
  /// The top items in a range.
  itemsBetween(start: number, end: number): TopItem[];
  /// Replaces a range of top items; the cursor goes after them, the selection is removed.
  replaceRange(start: number, end: number, items: readonly TopItem[]): void;
  /// Reads MdC text as top items, or records an error and returns undefined.
  read(mdc: string): TopItem[] | undefined;
  /// The quadrats grouped with a separator, or undefined if they can't be.
  buildGroup(items: readonly TopItem[], separator: string): TopItem[] | undefined;
  saveForUndo(): void;
  /// The text saved by the last `saveForUndo`, if any.
  textBeforeLastChange(): HieroglyphicText | undefined;
  /// Replaces the text, without saving it for undo.
  restoreText(text: HieroglyphicText): void;
  clearSelection(): void;
  clearError(): void;
  /// Tells the session's listeners.
  notify(layout: boolean): void;
}

/// What is needed to replace the last inserted text with the next possibility.
interface Retry {
  readonly candidates: readonly string[];
  readonly index: number;
  /// The separator which grouped the sign with the previous quadrat.
  readonly separator: string;
  /// The range of top items the insertion replaced.
  readonly start: number;
  readonly end: number;
}

export class Typing {
  private _code = "";
  private _separator = " ";
  private _mode: InputMode = "HIEROGLYPHS";
  private retry: Retry | undefined;
  /// Greater than 0 while this object changes the text itself.
  private ownChanges = 0;

  /// Tells which signs a code may stand for (`PossibilityProvider`). By
  /// default, only the code itself. With `SignDatabase.getPossibilityListFor`,
  /// typing `i`, then a space, inserts the first sign with the value `i`; a
  /// second space replaces it with the next one, and so on, as in JSesh.
  possibilities: PossibilityProvider = (code) => [code];

  constructor(private readonly host: TypingHost) {}

  /// The code being typed.
  get code(): string {
    return this._code;
  }

  /// The separator typed after the previous sign (`" "` for none).
  get separator(): string {
    return this._separator;
  }

  /// What the keys produce.
  get mode(): InputMode {
    return this._mode;
  }

  /// Changes the input mode. Ends the grouping with the previous sign.
  setMode(mode: InputMode): void {
    this.asTyping(() => {
      this.retry = undefined;
      this._separator = " ";
      this._mode = mode;
      this.host.notify(false);
    });
  }

  // ---- Keys

  /// Handles the keys of typing (codes, separators, letters, Backspace,
  /// Delete, Escape). Returns true if the key was used.
  handleKey(e: KeyInput): boolean {
    if (this._mode !== "HIEROGLYPHS") return this.handleAlphabeticKey(e);
    const key = e.key;
    switch (key) {
      case "Backspace":
        this.backspace();
        return true;
      case "Delete":
        this.delete();
        return true;
      case "Escape":
        this.escape();
        return true;
      case " ":
        if (!(this._code === "" && this._separator === " " && this.nextPossibility())) this.acceptSeparator(" ");
        return true;
      case "-":
      case "Enter":
        // As a space, but a following space won't change the sign.
        this.asTyping(() => this.accept(" ", { propose: true, cycle: false }));
        return true;
      case ":":
      case "*":
      case "&":
        this.acceptSeparator(key);
        return true;
    }
    if (key.length === 1 && !e.altKey) {
      this.typeCharacter(key);
      return true;
    }
    return false;
  }

  /// The keys in the alphabetic and line number modes: every character is a letter.
  private handleAlphabeticKey(e: KeyInput): boolean {
    switch (e.key) {
      case "Backspace":
        this.backspace();
        return true;
      case "Delete":
        this.delete();
        return true;
      case "Escape":
        this.escape();
        return true;
    }
    // One character (perhaps outside the BMP). With Alt, only the characters it
    // composes (macOS Option): Alt with a plain letter or digit is a browser shortcut.
    if ([...e.key].length !== 1 || (e.altKey === true && /^[A-Za-z0-9]$/.test(e.key))) return false;
    this.typeLetter(e.key, e.shiftKey === true, e.getModifierState?.("CapsLock") === true);
    return true;
  }

  // ---- Typing

  /// A separator completes the code being typed: the sign is inserted, and
  /// grouped with the previous quadrat according to the *previous*
  /// separator. Without a code, the previous separator groups the two
  /// quadrats before the cursor. Then `separator` becomes the current one.
  acceptSeparator(separator: string): void {
    this.asTyping(() => this.accept(separator, { propose: true, cycle: separator === " " }));
  }

  /// Types one character of a sign code.
  typeCharacter(character: string): void {
    this.asTyping(() => {
      this._code += character;
      this.retry = undefined;
      this.host.clearError();
      this.host.notify(false);
    });
  }

  /// Inserts a sign, as if its code had been typed and followed by a space:
  /// it is grouped with the separator just typed.
  insertSign(code: string): void {
    this.asTyping(() => {
      if (this._code !== "") this.accept(this._separator, { propose: true, cycle: this._separator === " " });
      this._code = code;
      this.accept(" ", { propose: false, cycle: false });
    });
  }

  /// Replaces the sign inserted by the last separator with the next
  /// possibility for the code which was typed (`i` can be A1, A26, M2...), and
  /// goes back to the first one after the last. Returns false if there is
  /// nothing to change: the last change wasn't the insertion of a sign.
  nextPossibility(): boolean {
    const retry = this.retry;
    const previous = this.host.textBeforeLastChange();
    if (retry === undefined || previous === undefined) return false;
    const index = (retry.index + 1) % retry.candidates.length;
    this.asTyping(() => {
      const items = this.host.read(retry.candidates[index]);
      if (items === undefined) return;
      // Go back to the text before the insertion: it is still on top of the undo stack.
      this.host.restoreText(previous.deepCopy());
      this.insertAndGroup(retry.start, retry.end, items, retry.separator);
      this.retry = { ...retry, index, end: retry.start + items.length };
      this.host.notify(true);
    });
    return true;
  }

  /// Forgets the code being typed, the separator and the selection.
  escape(): void {
    this.asTyping(() => {
      this.reset();
      this.host.clearSelection();
      this.host.notify(false);
    });
  }

  /// Erases, according to the context: the last letter of the code, the
  /// separator, the selection, or the quadrat before the cursor.
  backspace(): void {
    this.asTyping(() => {
      this.retry = undefined;
      if (this._code !== "") {
        this._code = this._code.slice(0, -1);
        this.host.notify(false);
        return;
      }
      if (this._separator !== " ") {
        this._separator = " ";
        this.host.notify(false);
        return;
      }
      const [start, end] = this.host.selectionRange();
      const caret = this.host.caret();
      if (start !== end) {
        this.host.saveForUndo();
        this.host.replaceRange(start, end, []);
      } else if (caret > 0) {
        const before = this.host.itemsBetween(caret - 1, caret)[0];
        this.host.saveForUndo();
        // Line numbers are erased letter by letter.
        if (before instanceof Superscript && before.text.length > 1) {
          this.host.replaceRange(caret - 1, caret, [new Superscript(before.text.slice(0, -1))]);
        } else {
          this.host.replaceRange(caret - 1, caret, []);
        }
      } else {
        return;
      }
      this.host.notify(true);
    });
  }

  /// Erases the selection, or the quadrat after the cursor. Does nothing
  /// while a code or a separator is being typed.
  delete(): void {
    if (this._code !== "" || this._separator !== " ") return;
    // An erasure from outside the typing: it ends it.
    const [start, end] = this.host.selectionRange();
    const caret = this.host.caret();
    if (start !== end) {
      this.host.saveForUndo();
      this.host.replaceRange(start, end, []);
    } else if (caret < this.host.length()) {
      this.host.saveForUndo();
      this.host.replaceRange(caret, caret + 1, []);
    } else {
      return;
    }
    this.host.notify(true);
  }

  /// Types a letter, in an alphabetic or line number mode (in hieroglyphs,
  /// does nothing). In transliteration, Caps-Lock gives a capital, while
  /// Shift chooses the letter (see the module's documentation): `shiftDown`
  /// and `capsLock` only matter there. The letter replaces the selection.
  typeLetter(letter: string, shiftDown = false, capsLock = false): void {
    if (this._mode === "HIEROGLYPHS") return;
    this.asTyping(() => {
      this.retry = undefined;
      this._separator = " ";
      const [start, end] = this.host.selectionRange();
      if (this._mode === "LINE_NUMBER") {
        const before = start === end ? this.host.itemsBetween(start - 1, start)[0] : undefined;
        this.host.saveForUndo();
        if (before instanceof Superscript) {
          this.host.replaceRange(start - 1, start, [new Superscript(before.text + letter)]);
        } else {
          this.host.replaceRange(start, end, [new Superscript(letter)]);
        }
        this.host.notify(true);
        return;
      }
      const transliteration = this._mode === "TRANSLITERATION" || this._mode === "UPPERCASE_TRANSLITERATION";
      // The MdC mark of capitals: capitals come from Caps-Lock (or the mode),
      // and '^' is a dead key on some keyboards.
      if (transliteration && letter === "^") return;
      let capital = false;
      if (transliteration && capsLock && /\p{L}/u.test(letter)) {
        // With Caps-Lock, macOS gives 'X' with or without Shift.
        letter = shiftDown ? letter.toUpperCase() : letter.toLowerCase();
        capital = true;
      }
      if (this._mode === "UPPERCASE_TRANSLITERATION") {
        this._mode = "TRANSLITERATION";
        capital = true;
      }
      const characters = AlphabeticCharacter.fromMdcText(SCRIPT_LETTER[this._mode]!, (capital ? "^" : "") + letter);
      if (characters.length === 0) return;
      this.host.saveForUndo();
      this.host.replaceRange(start, end, characters);
      this.host.notify(true);
    });
  }

  // ---- For the session

  /// After a move of the cursor, adapts the mode to the text around it:
  /// typing after a word continues the word, typing after hieroglyphs types
  /// hieroglyphs. The item before the cursor decides; at the start of a
  /// line, the item after it. Other items (tabs, comments...) don't change
  /// the mode. Doesn't tell the listeners: the move does.
  followCaret(): void {
    const caret = this.host.caret();
    let reference: TopItem | undefined = this.host.itemsBetween(caret - 1, caret)[0];
    if (caret === 0 || reference === undefined || reference.isBreak()) {
      reference = this.host.itemsBetween(caret, caret + 1)[0];
    }
    if (reference instanceof AlphabeticCharacter) {
      const mode = MODE_FOR_SCRIPT[reference.script];
      if (mode !== undefined) this._mode = mode;
    } else if (reference instanceof Cadrat) {
      this._mode = "HIEROGLYPHS";
    } else if (reference instanceof Superscript) {
      this._mode = "LINE_NUMBER";
    }
  }

  /// Ends the sign being typed by putting it in the text, as a space would
  /// (without cycling). Commands which insert something after what is being
  /// typed (a line break, a tab) call this first (`commitTyping` in JSesh).
  commit(): void {
    this.asTyping(() => {
      this.retry = undefined;
      this.accept(" ", { propose: true, cycle: false });
    });
  }

  /// Called by the session after each change of its text, cursor or
  /// selection. A change which this object didn't make ends the typing in
  /// progress: the possibilities are forgotten and the separator becomes a
  /// space; the code being typed is kept.
  externalChange(): void {
    if (this.ownChanges > 0) return;
    this.retry = undefined;
    this._separator = " ";
  }

  /// Forgets the whole typing, the code included (when the whole text is replaced).
  reset(): void {
    this._code = "";
    this._separator = " ";
    this.retry = undefined;
  }

  // ---- Internals

  /// Runs `change`; the changes of the text and the cursor it makes don't end the typing.
  private asTyping(change: () => void): void {
    this.ownChanges++;
    try {
      change();
    } finally {
      this.ownChanges--;
    }
  }

  /// `acceptSeparator`. With `propose`, the sign is the first possibility for the code (otherwise, the code itself);
  /// with `cycle`, it can then be replaced by the next ones.
  private accept(separator: string, { propose, cycle }: { propose: boolean; cycle: boolean }): void {
    let retry: Retry | undefined;
    if (this._code !== "") {
      const candidates = propose ? this.possibilities(this._code) : [this._code];
      const items = this.host.read(candidates[0] ?? this._code);
      if (items === undefined) return;
      this.host.saveForUndo();
      const [start, end] = this.host.selectionRange();
      this.insertAndGroup(start, end, items, this._separator);
      if (cycle && candidates.length > 1) {
        retry = { candidates, index: 0, separator: this._separator, start, end };
      }
      this._code = "";
    } else if (this._separator !== " ") {
      this.host.saveForUndo();
      this.groupBeforeCaret(this._separator);
    }
    this._separator = separator;
    this.retry = retry;
    this.host.notify(true);
  }

  /// Replaces the range with `items`, grouped with the previous quadrat according to `separator`.
  private insertAndGroup(start: number, end: number, items: readonly TopItem[], separator: string): void {
    this.host.replaceRange(start, end, items);
    if (separator !== " " && items.length === 1) this.groupBeforeCaret(separator);
  }

  private groupBeforeCaret(separator: string): void {
    const caret = this.host.caret();
    const start = caret - 2;
    if (start < 0) return;
    const group = this.host.buildGroup(this.host.itemsBetween(start, caret), separator);
    if (group !== undefined) this.host.replaceRange(start, caret, group);
  }
}
