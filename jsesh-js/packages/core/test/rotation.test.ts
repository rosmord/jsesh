/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

/// Zones turned in free zones (`%zone[layout=free](%zone[rotation=30](...))`). Their layout is
/// also compared with Java's in the layout fixtures; these tests check the model and the drawing.

import { describe, expect, it } from "vitest";
import { parseMdc } from "../src/mdcreader/builder.js";
import { Zone } from "../src/model/model.js";
import { signCodes } from "../src/render/codes.js";
import { HieroglyphDrawer } from "../src/render/glyphs.js";
import { buildView } from "../src/render/layout.js";
import { DEFAULT_STYLE, withStyle, type JSeshStyle } from "../src/render/style.js";
import { drawSvg } from "../src/render/svg.js";
import type { MDCView } from "../src/render/view.js";
import { toMdc } from "../src/writer/writer.js";
import { glyphDataAvailable, nodeGlyphProvider, ReplayMeasurer } from "./layout-support.js";

describe("the rotation of zones, in the model", () => {
  it("is brought between 0 and 359", () => {
    const free = parseMdc("%zone[layout=free](%zone[rotation=-90](A1)-%zone[rotation=360](A1))").getTopItemAt(0) as Zone;
    expect((free.content.getTopItemAt(0) as Zone).parameters.rotation).toBe(270);
    expect((free.content.getTopItemAt(1) as Zone).parameters.rotation).toBe(0);
    expect(toMdc(parseMdc("%zone[layout=free](%zone[rotation=-90](A1)-%zone[rotation=360](A1))"))).toBe(
      "%zone[layout=free](%zone[rotation=270](A1)-%zone(A1))",
    );
  });

  it("is only written in a free zone", () => {
    const text = parseMdc("%zone[rotation=45](A1)");
    expect((text.getTopItemAt(0) as Zone).parameters.rotation).toBe(45);
    expect(toMdc(text)).toBe("%zone(A1)");
  });
});

async function context(mdc: string, style: JSeshStyle = DEFAULT_STYLE) {
  const text = parseMdc(mdc);
  const provider = nodeGlyphProvider();
  await provider.loadShapes(signCodes(text, provider));
  const ctx = { style, drawer: new HieroglyphDrawer(provider), measurer: new ReplayMeasurer([]) };
  return { text, ctx, view: buildView(text, ctx) };
}

/// The view of the content of the first zone of the text.
function freeContent(view: MDCView): MDCView {
  return view.getSubView(0).firstSubView;
}

describe.skipIf(!glyphDataAvailable)("the rotation of zones, laid out and drawn", () => {
  it("makes the zone occupy the box around it", async () => {
    const { view } = await context("%zone[layout=free](%zone[x=100,y=50,rotation=90](A1-B1-C1))");
    const content = freeContent(view);
    const zone = content.getSubView(0);
    expect(zone.rotation).toBe(90);
    expect(zone.outerWidth).toBeCloseTo(zone.height, 6);
    expect(zone.outerHeight).toBeCloseTo(zone.width, 6);
    const box = content.getSubViewBounds(0);
    expect(box.width).toBeCloseTo(zone.height, 6);
    expect(content.width).toBeCloseTo(box.x + zone.height, 6);
    expect(content.height).toBeCloseTo(box.y + zone.width, 6);
  });

  it("doesn't turn a zone outside a free zone", async () => {
    const { view } = await context("%zone[rotation=90](A1-B1-C1)");
    expect(view.getSubView(0).rotation).toBe(0);
  });

  it("draws the turned zone in its box", async () => {
    const { view, ctx } = await context("%zone[layout=free](%zone[rotation=90](A1-B1-C1))");
    const zone = freeContent(view).getSubView(0);
    // Turned by 90° clockwise: x' = h - y, y' = x.
    const m = zone.rotationTransform;
    expect(m[0]).toBeCloseTo(0, 9);
    expect(m[1]).toBeCloseTo(1, 9);
    expect(m[2]).toBeCloseTo(-1, 9);
    expect(m[3]).toBeCloseTo(0, 9);
    expect(m[4]).toBeCloseTo(zone.height, 6);
    expect(m[5]).toBeCloseTo(0, 6);
    expect(drawSvg(view, ctx)).toMatch(/transform="matrix\(0 1 -1 0 [^)]*\)"/);
  });

  it("turns the hatched areas of a turned zone", async () => {
    const style = withStyle(DEFAULT_STYLE, { painting: { shadingStyle: "LINE_HATCHING" } });
    const turned = await context("%zone[layout=free](%zone[rotation=30](A1#1234))", style);
    const hatching = (svg: string) => /<path d="([^"]*)" fill="url\(#[^"]*-hatching\)"\/>/.exec(svg)?.[1];
    const d = hatching(drawSvg(turned.view, turned.ctx));
    // Turned polygons (moveTo, three lineTo; one for each quarter), not upright rectangles (h/v).
    expect(d).toMatch(/^(M[^LhvZ]*L[^LhvZ]*L[^LhvZ]*L[^LhvZ]*Z){4}$/);
    const upright = await context("%zone[layout=free](%zone(A1#1234))", style);
    expect(hatching(drawSvg(upright.view, upright.ctx))).toMatch(/h.*v/);
  });
});
