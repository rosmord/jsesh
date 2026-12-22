/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

/// The ends of a cartouche behave as if there was a kerning between the loop and the content: small
/// signs slip into the bulge of the loop; `[kern=no]` turns it off; spaces are respected. The
/// numbers are compared with Java by the fixture tests; these ones check the properties (they
/// port `CartoucheKerningLayoutTest`).

import { describe, expect, it } from "vitest";
import type { TextDirection, TextOrientation } from "../src/model/constants.js";
import { parseMdc } from "../src/mdcreader/builder.js";
import { Cartouche, type ModelElement } from "../src/model/model.js";
import { signCodes } from "../src/render/codes.js";
import { HieroglyphDrawer } from "../src/render/glyphs.js";
import { buildView } from "../src/render/layout.js";
import { ApproximateTextMeasurer } from "../src/render/measurers.js";
import { DEFAULT_STYLE, computeCartouchePartLength, withStyle } from "../src/render/style.js";
import type { MDCView } from "../src/render/view.js";
import { toMdc } from "../src/writer/writer.js";
import { glyphDataAvailable, nodeGlyphProvider } from "./layout-support.js";

function cartoucheOf(mdc: string): Cartouche {
  let e: ModelElement = parseMdc(mdc);
  while (!(e instanceof Cartouche)) e = e.getChildAt(0);
  return e;
}

describe("the kern option of cartouches", () => {
  it("is on by default, and read from the options", () => {
    expect(cartoucheOf("<-A1->").kernLoops).toBe(true);
    expect(cartoucheOf("<-A1->[kern]").kernLoops).toBe(true);
    expect(cartoucheOf("<-A1->[kern=yes]").kernLoops).toBe(true);
    expect(cartoucheOf("<-A1->[fill]").kernLoops).toBe(true);
    expect(cartoucheOf("<-A1->[kern=no]").kernLoops).toBe(false);
    const both = cartoucheOf("<-A1->[fill,kern=no]");
    expect(both.fill).toBe(true);
    expect(both.kernLoops).toBe(false);
    expect(cartoucheOf("<-A1->[kern=no]").deepCopy().kernLoops).toBe(false);
  });

  it.each(["<-A1->[kern=no]", "<-A1-B1->[fill,kern=no]", "<s1-A1-s2>[kern=no]", "<-A1->[fill]", "<-A1->"])(
    "survives a write and read cycle: %s",
    (mdc) => {
      const written = toMdc(parseMdc(mdc));
      expect(toMdc(parseMdc(written))).toBe(written);
      expect(written.includes("kern=no")).toBe(mdc.includes("kern=no"));
    },
  );

  it("is not written when on", () => {
    expect(toMdc(parseMdc("<-A1->[fill,kern=yes]"))).toBe("<-A1->[fill]");
  });
});

describe.skipIf(!glyphDataAvailable)("cartouche loop kerning layout", () => {
  const LOOP = computeCartouchePartLength(DEFAULT_STYLE, "CARTOUCHE", 1);
  const END = computeCartouchePartLength(DEFAULT_STYLE, "CARTOUCHE", 2);

  async function cartouche(mdc: string, orientation: TextOrientation = "HORIZONTAL", direction: TextDirection = "LEFT_TO_RIGHT"): Promise<MDCView> {
    const style = withStyle(DEFAULT_STYLE, { options: { textOrientation: orientation, textDirection: direction } });
    const provider = nodeGlyphProvider();
    const text = parseMdc(mdc);
    await provider.loadShapes(signCodes(text, provider));
    let view = buildView(text, { style, drawer: new HieroglyphDrawer(provider), measurer: new ApproximateTextMeasurer() });
    while (!(view.model instanceof Cartouche)) view = view.firstSubView;
    return view;
  }

  it("lets a small sign slip into the bulge", async () => {
    const c = await cartouche("<-ra-wsr-s-C10->");
    expect(c.firstSubView.position.x).toBeLessThan(LOOP - 1);
    expect(c.firstSubView.position.x).toBeGreaterThanOrEqual(0);
  });

  it("keeps the usual layout for a tall sign", async () => {
    const c = await cartouche("<-A1->");
    expect(c.firstSubView.position.x).toBeCloseTo(LOOP, 6);
    expect(c.width).toBeCloseTo(LOOP + c.firstSubView.width + END, 6);
  });

  it("kerns the end too", async () => {
    const c = await cartouche("<-mn-ra->");
    const content = c.firstSubView;
    expect(c.width).toBeLessThan(content.position.x + content.width + END - 1);
  });

  it("never makes a cartouche shorter than its two chords", async () => {
    const c = await cartouche("<-ra->");
    expect(c.width).toBeGreaterThanOrEqual(2 * LOOP - 1e-6);
  });

  it("has the same size in right-to-left text", async () => {
    for (const mdc of ["<-ra-wsr-s-C10->", "<-mn-ra->", "<-A1->"]) {
      expect((await cartouche(mdc, "HORIZONTAL", "RIGHT_TO_LEFT")).width).toBeCloseTo((await cartouche(mdc)).width, 6);
    }
  });

  it("kerns along the column", async () => {
    const c = await cartouche("<-ra-wsr-s-C10->", "VERTICAL");
    expect(c.firstSubView.position.y).toBeLessThan(LOOP - 1);
    expect(c.firstSubView.position.y).toBeGreaterThanOrEqual(0);
  });

  it("keeps the chords with [kern=no]", async () => {
    for (const direction of ["LEFT_TO_RIGHT", "RIGHT_TO_LEFT"] as const) {
      const c = await cartouche("<-ra-wsr-s-C10->[kern=no]", "HORIZONTAL", direction);
      expect(c.firstSubView.position.x).toBeCloseTo(LOOP, 6);
      expect(c.width).toBeCloseTo(LOOP + c.firstSubView.width + END, 6);
    }
    expect((await cartouche("<-ra-wsr-s-C10->[kern=no]", "VERTICAL")).firstSubView.position.y).toBeCloseTo(LOOP, 6);
  });

  it("respects a space at the end, and at the start", async () => {
    const end = await cartouche("<-d-..->");
    expect(end.width).toBeCloseTo(end.firstSubView.position.x + end.firstSubView.width + END, 6);
    expect((await cartouche("<-..-d->")).firstSubView.position.x).toBeCloseTo(LOOP, 6);
  });

  it("kerns circular enclosures too", async () => {
    const loop = computeCartouchePartLength(DEFAULT_STYLE, "CIRCULAR_ENCLOSURE", 1);
    const c = await cartouche("<g1-ra-wsr-s-C10-g2>");
    expect(c.firstSubView.position.x).toBeLessThan(loop - 1);
    expect(c.firstSubView.position.x).toBeGreaterThanOrEqual(0);
    expect((await cartouche("<g1-A1-g2>")).firstSubView.position.x).toBeCloseTo(loop, 6);
    expect((await cartouche("<g1-ra-wsr-s-C10-g2>[kern=no]")).firstSubView.position.x).toBeCloseTo(loop, 6);
    expect((await cartouche("<g1-ra-wsr-s-C10-g2>", "VERTICAL")).firstSubView.position.y).toBeLessThan(loop - 1);
    expect((await cartouche("<g1-ra-wsr-s-C10-g2>", "HORIZONTAL", "RIGHT_TO_LEFT")).width).toBeCloseTo(c.width, 6);
  });

  describe("hwt squares", () => {
    const unkernedWidth = async (mdc: string) => (await cartouche(mdc + "[kern=no]")).width;

    it("lets a sign above the square slip over it", async () => {
      const mdc = "<h1-H-bit-t:.-h2>";
      expect((await cartouche(mdc)).width).toBeLessThan((await unkernedWidth(mdc)) - 5);
      // Not with the square at the top, where the t is.
      const top = "<h1-H-bit-t:.-h3>";
      expect((await cartouche(top)).width).toBeGreaterThan((await unkernedWidth(top)) - 5);
      // The start works too.
      const start = "<h2-t:.-bit-h1>";
      expect((await cartouche(start)).firstSubView.position.x).toBeLessThan((await cartouche(start + "[kern=no]")).firstSubView.position.x - 5);
    });

    it("keeps the usual layout for a tall sign, or without a square", async () => {
      for (const mdc of ["<h1-H-h2>", "<h2-H-h3>"]) {
        expect(Math.abs((await cartouche(mdc)).width - (await unkernedWidth(mdc)))).toBeLessThan(1);
      }
      expect((await cartouche("<h1-ra-h1>")).width).toBeCloseTo(await unkernedWidth("<h1-ra-h1>"), 6);
    });

    it("respects a space of its own, but not the one of a stack", async () => {
      expect((await cartouche("<h1-t-..-h2>")).width).toBeCloseTo(await unkernedWidth("<h1-t-..-h2>"), 6);
      expect((await cartouche("<h1-t:..-h2>")).width).toBeLessThan((await unkernedWidth("<h1-t:..-h2>")) - 5);
    });

    it("has the same size in right-to-left text, and never crosses its ends", async () => {
      for (const mdc of ["<h1-H-bit-t:.-h2>", "<h1-H-bit-t:.-h3>", "<h3-ra-h2>"]) {
        expect((await cartouche(mdc, "HORIZONTAL", "RIGHT_TO_LEFT")).width).toBeCloseTo((await cartouche(mdc)).width, 6);
      }
      const parts = 2 * computeCartouchePartLength(DEFAULT_STYLE, "HWT", 2);
      expect((await cartouche("<h2-ra-h3>")).width).toBeGreaterThanOrEqual(parts - 1e-6);
    });

    it("kerns along the column", async () => {
      const c = await cartouche("<h2-ra-h3>", "VERTICAL");
      const unkerned = await cartouche("<h2-ra-h3>[kern=no]", "VERTICAL");
      expect(c.height).toBeLessThanOrEqual(unkerned.height + 1e-6);
      expect(c.width).toBeCloseTo(unkerned.width, 6);
    });
  });
});
