/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

import { describe, expect, it } from "vitest";
import { caretArea, positionAt, type Area } from "../src/geometry.js";
import { EditorSession } from "../src/session.js";

/// Types a string as the editor would receive it.
function type(session: EditorSession, keys: string): void {
  for (const key of keys) session.handleKey({ key });
}

describe("EditorSession possibility lists", () => {
  const lists: Record<string, string[]> = { i: ["i", "A1", "M17"], t: ["t", "X1"] };
  const session = () => {
    const s = new EditorSession();
    s.possibilities = (code) => lists[code] ?? [code];
    return s;
  };

  it("replaces the sign with the next possibility on a new space, cycling", () => {
    const s = session();
    type(s, "i ");
    expect(s.state.mdc).toBe("i");
    type(s, " ");
    expect(s.state.mdc).toBe("A1");
    type(s, " ");
    expect(s.state.mdc).toBe("M17");
    type(s, " ");
    expect(s.state.mdc).toBe("i");
    expect(s.state.length).toBe(1);
  });

  it("keeps the grouping with the previous quadrat, and the other quadrats", () => {
    const s = session();
    type(s, "p-n:");
    type(s, "t  ");
    expect(s.state.mdc).toBe("p-n:X1");
    type(s, " ");
    expect(s.state.mdc).toBe("p-n:t");
  });

  it("undoes the insertion in one step", () => {
    const s = session();
    type(s, "n-i  ");
    expect(s.state.mdc).toBe("n-A1");
    s.undo();
    expect(s.state.mdc).toBe("n");
  });

  it("replaces a selection once", () => {
    const s = session();
    s.setMdc("n-p-d");
    s.moveCaret(2);
    s.moveCaret(1, true);
    type(s, "i  ");
    expect(s.state.mdc).toBe("n-A1-d");
  });

  it("stops cycling when something else happens", () => {
    const s = session();
    type(s, "i ");
    s.handleKey({ key: "ArrowLeft" });
    s.handleKey({ key: "ArrowRight" });
    type(s, " ");
    expect(s.state.mdc).toBe("i");
    type(s, "i-");
    type(s, "n ");
    expect(s.state.mdc).toBe("i-i-n");
  });

  it("does not cycle signs inserted with insertSign, or after - or :", () => {
    const s = session();
    s.insertSign("i");
    type(s, " ");
    expect(s.state.mdc).toBe("i");
    type(s, "i-");
    type(s, " ");
    expect(s.state.mdc).toBe("i-i");
    type(s, "i:");
    type(s, "t ");
    expect(s.state.mdc).toBe("i-i-i:t");
  });
});

describe("EditorSession typing", () => {
  it("makes a quadrat per sign when separated by - or space", () => {
    const s = new EditorSession();
    type(s, "nfr-A1 ");
    expect(s.state.mdc).toBe("nfr-A1");
    expect(s.state.length).toBe(2);
    expect(s.state.caret).toBe(2);
  });

  it("stacks with ':'", () => {
    const s = new EditorSession();
    type(s, "p:t ");
    expect(s.state.mdc).toBe("p:t");
    expect(s.state.length).toBe(1);
  });

  it("makes a ligature with '&' and a line break with '!'", () => {
    const s = new EditorSession();
    type(s, "a&b !");
    expect(s.state.mdc.trim()).toBe("a&b-!");
  });

  it("shows the code being typed, and erases it with Backspace", () => {
    const s = new EditorSession();
    type(s, "nf");
    expect(s.state.code).toBe("nf");
    s.handleKey({ key: "Backspace" });
    expect(s.state.code).toBe("n");
    s.handleKey({ key: "Escape" });
    expect(s.state.code).toBe("");
  });

  it("reports an unreadable code without changing the text", () => {
    const s = new EditorSession();
    type(s, "nfr ");
    s.typeCharacter("(");
    s.handleKey({ key: " " });
    expect(s.state.error).toMatch(/Can't read/);
    expect(s.state.mdc).toBe("nfr");
  });

  it("inserts a sign as if typed, grouping with the previous separator", () => {
    const s = new EditorSession();
    type(s, "p:");
    s.insertSign("t");
    expect(s.state.mdc).toBe("p:t");
  });
});

describe("EditorSession editing", () => {
  it("undoes and redoes", () => {
    const s = new EditorSession();
    s.setMdc("nfr-A1");
    s.handleKey({ key: "Backspace" });
    expect(s.state.mdc).toBe("nfr");
    expect(s.state.canUndo).toBe(true);
    s.undo();
    expect(s.state.mdc).toBe("nfr-A1");
    expect(s.state.canRedo).toBe(true);
    s.redo();
    expect(s.state.mdc).toBe("nfr");
  });

  it("moves the cursor and selects with shift", () => {
    const s = new EditorSession();
    s.setMdc("a-b-c");
    s.handleKey({ key: "Home" });
    s.handleKey({ key: "ArrowRight", shiftKey: true });
    s.handleKey({ key: "ArrowRight", shiftKey: true });
    expect(s.state).toMatchObject({ caret: 2, selection: 2, selectionStart: 0, selectionEnd: 2 });
    s.handleKey({ key: "Delete" });
    expect(s.state.mdc).toBe("c");
  });

  it("groups the selection, makes cartouches and toggles red", () => {
    const s = new EditorSession();
    s.setMdc("p-t");
    s.group(":");
    expect(s.state.mdc).toBe("p:t");
    s.cartouche();
    expect(s.state.mdc).toContain("<");
    s.undo();
    s.toggleRed();
    expect(s.state.mdc).toContain("$r");
  });

  it("leaves browser shortcuts alone", () => {
    const s = new EditorSession();
    expect(s.handleKey({ key: "c", metaKey: true })).toBe(false);
    expect(s.handleKey({ key: "F5" })).toBe(false);
  });
});

describe("EditorSession observers", () => {
  it("notifies, and caches the state between changes", () => {
    const s = new EditorSession();
    const changes: boolean[] = [];
    const stop = s.subscribe((c) => changes.push(c.layout));
    s.setMdc("a-b");
    const state = s.state;
    expect(s.state).toBe(state);
    s.handleKey({ key: "ArrowLeft" });
    expect(s.state).not.toBe(state);
    expect(changes).toEqual([true, false]);
    stop();
    s.undo();
    expect(changes.length).toBe(2);
  });
});

describe("geometry", () => {
  const areas: Area[] = [
    { x: 0, y: 0, width: 10, height: 20 },
    { x: 10, y: 0, width: 10, height: 20 },
  ];
  const flow = { vertical: false, rightToLeft: false };

  it("finds the position closest to a point", () => {
    expect(positionAt(areas, 1, 5, flow)).toBe(0);
    expect(positionAt(areas, 8, 5, flow)).toBe(1);
    expect(positionAt(areas, 100, 5, flow)).toBe(2);
    expect(positionAt([], 3, 3, flow)).toBe(0);
  });

  it("flips the halves in right-to-left text", () => {
    expect(positionAt(areas, 1, 5, { vertical: false, rightToLeft: true })).toBe(1);
  });

  it("places the caret before the next item, or after the last one", () => {
    expect(caretArea(areas, 1, flow, 20, 6)).toMatchObject({ x: 8, y: 0 });
    expect(caretArea(areas, 2, flow, 20, 6)).toMatchObject({ x: 20 });
    expect(caretArea([], 0, flow, 20, 6)).toMatchObject({ x: 6, y: 6, height: 20 });
  });
});

describe("EditorSession dynamic tabs", () => {
  const session = (mdc: string, caret?: number) => {
    const s = new EditorSession();
    s.setMdc(mdc, { undoable: false });
    if (caret !== undefined) s.moveCaret(caret);
    return s;
  };

  it("inserts a tab at the cursor", () => {
    const s = session("A1-B1", 1);
    s.insertTab();
    expect(s.state.mdc).toBe("A1-%tab-B1");
    expect(s.state.caret).toBe(2);
    s.undo();
    expect(s.state.mdc).toBe("A1-B1");
  });

  it("moves the tab before the cursor to the next stop, in one undoable step", () => {
    const s = session("A1-%tab-B1", 2);
    expect(s.moveTabToNextStop()).toBe(true);
    expect(s.state.mdc).toBe("A1-%tab[n=2]-B1");
    // The cursor stays.
    expect(s.state.caret).toBe(2);
    s.undo();
    expect(s.state.mdc).toBe("A1-%tab-B1");
  });

  it("finds the tab just after the cursor, or the first one in the selection", () => {
    const after = session("A1-%tab-B1", 1);
    expect(after.moveTabToNextStop()).toBe(true);
    expect(after.state.mdc).toBe("A1-%tab[n=2]-B1");
    const selected = session("%tab-A1-%tab-B1", 4);
    selected.handleKey({ key: "ArrowLeft", shiftKey: true });
    selected.handleKey({ key: "ArrowLeft", shiftKey: true });
    selected.handleKey({ key: "ArrowLeft", shiftKey: true });
    selected.handleKey({ key: "ArrowLeft", shiftKey: true });
    expect(selected.moveTabToNextStop()).toBe(true);
    // The first tab of the selection is the one moved.
    expect(selected.state.mdc).toBe("%tab[n=2]-A1-%tab-B1");
  });

  it("only works on the line of the tab", () => {
    const s = session("%tab-A1-!%tab-B1", 1);
    expect(s.moveTabToNextStop()).toBe(true);
    expect(s.state.mdc).toBe("%tab[n=2]-A1-!\n%tab-B1");
  });

  it("does nothing, and says so, without a tab near the cursor, or if the tab can't move", () => {
    const s = session("A1-B1-%tab", 1);
    expect(s.moveTabToNextStop()).toBe(false);
    expect(s.state.canUndo).toBe(false);
    const first = session("%tab-A1", 1);
    expect(first.moveTabToPreviousStop()).toBe(false);
    expect(first.state.canUndo).toBe(false);
  });

  it("sets the alignment of the cell before the tab", () => {
    const s = session("A1-%tab-B1", 2);
    expect(s.setTabAlignment("END")).toBe(true);
    expect(s.state.mdc).toBe("A1-%tab[align=end]-B1");
    // Already so: nothing changes.
    expect(s.setTabAlignment("END")).toBe(false);
    expect(s.setTabAlignment("START")).toBe(true);
    expect(s.state.mdc).toBe("A1-%tab-B1");
  });
});

describe("EditorSession margin notes", () => {
  const session = (mdc: string, caret?: number) => {
    const s = new EditorSession();
    s.setMdc(mdc, { undoable: false });
    if (caret !== undefined) s.moveCaret(caret);
    return s;
  };

  it("reads the settings of the note before the cursor", () => {
    const s = session("A1-%inmargin[pos=end,scale=80](+lnote+s)-B1", 2);
    expect(s.marginNoteParameters()).toEqual({ position: "end", scale: 80, sep: 10 });
  });

  it("has no settings when there is no note near the cursor", () => {
    const s = session("A1-%inmargin(+lnote+s)-B1-C1", 3);
    expect(s.marginNoteParameters()).toBeUndefined();
    expect(s.setMarginNoteParameters({ position: "end", scale: 80, sep: 10 })).toBe(false);
  });

  it("changes the settings, keeping the content, in one undoable step", () => {
    const s = session("A1-%inmargin(+lnote+s)-B1", 2);
    expect(s.setMarginNoteParameters({ position: "end", scale: 80, sep: 15 })).toBe(true);
    expect(s.state.mdc).toBe("A1-%inmargin[pos=end,scale=80,sep=15](+lnote+s)-B1");
    expect(s.state.caret).toBe(2);
    s.undo();
    expect(s.state.mdc).toBe("A1-%inmargin(+lnote+s)-B1");
  });

  it("finds the note after the cursor, or in the selection", () => {
    const after = session("A1-%inmargin(+lnote+s)-B1", 1);
    expect(after.setMarginNoteParameters({ position: "start", scale: 70, sep: 10 })).toBe(true);
    expect(after.state.mdc).toBe("A1-%inmargin[scale=70](+lnote+s)-B1");
    const selected = session("A1-%inmargin(+lnote+s)-B1", 0);
    selected.moveCaret(3, true);
    expect(selected.setMarginNoteParameters({ position: "end", scale: 50, sep: 10 })).toBe(true);
    expect(selected.state.mdc).toBe("A1-%inmargin[pos=end](+lnote+s)-B1");
  });

  it("does nothing if the settings don't change, and normalises out-of-range values", () => {
    const s = session("A1-%inmargin(+lnote+s)-B1", 2);
    expect(s.setMarginNoteParameters({ position: "start", scale: 50, sep: 10 })).toBe(false);
    expect(s.setMarginNoteParameters({ position: "start", scale: 0, sep: -3 })).toBe(false);
    expect(s.state.canUndo).toBe(false);
  });
});
