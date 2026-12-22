/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

/// A zone can change the centring of small signs (`centresmallsigns`), for its own
/// content only (mirrors `ZoneLayoutTest.aZoneCanCentreSmallSigns` in Java).

import { beforeAll, describe, expect, it } from "vitest";
import { parseMdc } from "../src/mdcreader/builder.js";
import { Cadrat, Hieroglyph } from "../src/model/model.js";
import { signCodes } from "../src/render/codes.js";
import { HieroglyphDrawer } from "../src/render/glyphs.js";
import { buildView } from "../src/render/layout.js";
import { DEFAULT_STYLE, withStyle, type JSeshStyle } from "../src/render/style.js";
import type { MDCView } from "../src/render/view.js";
import { glyphDataAvailable, nodeGlyphProvider, ReplayMeasurer } from "./layout-support.js";

async function layOut(mdc: string, style: JSeshStyle): Promise<MDCView> {
  const provider = nodeGlyphProvider();
  const text = parseMdc(mdc);
  await provider.loadShapes(signCodes(text, provider));
  return buildView(text, { style, drawer: new HieroglyphDrawer(provider), measurer: new ReplayMeasurer([]) });
}

/// The free space under the line of each quadrat made of a lone `t`, in the order of the
/// text (0 when the sign sits on the bottom of its quadrat).
function spacesUnderT(view: MDCView, result: number[] = []): number[] {
  const m = view.model;
  if (
    m instanceof Cadrat &&
    m.numberOfHBoxes === 1 &&
    m.getHBox(0).elements.length === 1 &&
    m.getHBox(0).elements[0] instanceof Hieroglyph &&
    (m.getHBox(0).elements[0] as Hieroglyph).code === "t"
  ) {
    const line = view.firstSubView;
    result.push(view.internalHeight - line.position.y - line.height);
    return result;
  }
  for (const sub of view.subviews) spacesUnderT(sub, result);
  return result;
}

describe.skipIf(!glyphDataAvailable)("centring small signs in a zone", () => {
  beforeAll(() => {
    nodeGlyphProvider();
  });

  it("can be turned on by a zone", async () => {
    const spaces = spacesUnderT(await layOut("t-%zone[centresmallsigns=yes](t)-t", DEFAULT_STYLE));
    expect(spaces).toHaveLength(3);
    expect(spaces[0]).toBeCloseTo(0);
    expect(spaces[1]).toBeGreaterThan(1);
    expect(spaces[2]).toBeCloseTo(0);
  });

  it("can be turned off by a zone", async () => {
    const centred = withStyle(DEFAULT_STYLE, { options: { smallSignCentered: true } });
    const spaces = spacesUnderT(await layOut("t-%zone[centresmallsigns=no](t)-t", centred));
    expect(spaces).toHaveLength(3);
    expect(spaces[0]).toBeGreaterThan(1);
    expect(spaces[1]).toBeCloseTo(0);
    expect(spaces[2]).toBeGreaterThan(1);
  });
});
