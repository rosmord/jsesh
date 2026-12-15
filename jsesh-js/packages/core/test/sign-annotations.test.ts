/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

/// The annotations of the signs in the SVG output: the same cases as
/// `ConfigurableSignAnnotatorTest` and `SVGExporterTest` in Java.

import { describe, expect, it } from "vitest";
import { parseMdc } from "../src/mdcreader/builder.js";
import { Hieroglyph, type ModelElement, type Zone } from "../src/model/model.js";
import { ApproximateTextMeasurer } from "../src/render/measurers.js";
import { renderToSvg } from "../src/render/render.js";
import {
  configurableSignAnnotator,
  DEFAULT_SIGN_ANNOTATIONS,
  parseModifierList,
  type SvgSignAnnotationOptions,
} from "../src/render/sign-annotations.js";
import { JSESH_SVG_NAMESPACE } from "../src/render/svg.js";
import { glyphDataAvailable, nodeGlyphProvider } from "./layout-support.js";

function signs(mdc: string): Hieroglyph[] {
  const result: Hieroglyph[] = [];
  const collect = (e: ModelElement): void => {
    if (e instanceof Hieroglyph) result.push(e);
    e.children.forEach(collect);
  };
  collect(parseMdc(mdc));
  return result;
}

const ALL: SvgSignAnnotationOptions = { code: true, sid: true, ending: true, grammar: true };
const identity = (code: string): string => code;

function annotate(options: SvgSignAnnotationOptions, mdc: string, i: number): Readonly<Record<string, string>> {
  return configurableSignAnnotator(options, identity).sign(signs(mdc)[i]!);
}

describe("configurableSignAnnotator", () => {
  it("exports nothing without options", () => {
    expect(annotate({}, "A1\\sid3\\det", 0)).toEqual({});
  });

  it("exports the sign id", () => {
    expect(annotate(DEFAULT_SIGN_ANNOTATIONS, "A1\\sid345", 0)).toEqual({
      "data-jsesh-code": "A1",
      "data-jsesh-sid": "345",
    });
  });

  it("exports word and sentence ends", () => {
    expect(annotate(ALL, "n_G17  A1", 0)["data-jsesh-ending"]).toBe("word");
    expect(annotate(ALL, "n_G17  A1", 1)["data-jsesh-ending"]).toBe("sentence");
    expect(annotate(ALL, "n_G17  A1", 2)["data-jsesh-ending"]).toBeUndefined();
  });

  it("exports the grammar mark", () => {
    expect(annotate(ALL, "A1-=n", 1)["data-jsesh-grammar"]).toBe("true");
    expect(annotate(ALL, "A1-=n", 0)["data-jsesh-grammar"]).toBeUndefined();
  });

  it("exports the listed modifiers only", () => {
    expect(annotate({ exportedModifiers: "det" }, "A1\\det\\red", 0)).toEqual({ "data-jsesh-det": "true" });
    expect(annotate({ exportedModifiers: "phon" }, "A1\\det", 0)).toEqual({});
    expect(annotate({ exportedModifiers: "col" }, "A1\\col50", 0)).toEqual({ "data-jsesh-col": "50" });
    expect(annotate({ exportedModifiers: "?=doubtful" }, "A1\\?", 0)).toEqual({ "data-jsesh-doubtful": "true" });
    expect(annotate({ exportedModifiers: "Det" }, "A1\\Det", 0)).toEqual({ "data-jsesh-det": "true" });
  });

  it("describes free zones and the positions in them", () => {
    const free = parseMdc("%zone[layout=free](%zone[x=600,y=300](A1))").children[0] as Zone;
    const placed = free.content.children[0] as Zone;
    const annotator = configurableSignAnnotator(DEFAULT_SIGN_ANNOTATIONS, identity);
    expect(annotator.zone!(free)).toEqual({ "data-jsesh-zone": "layout=free" });
    expect(annotator.zone!(placed)).toEqual({ "data-jsesh-zone": "x=600,y=300" });
  });

  it("rejects incorrect lists", () => {
    expect(() => parseModifierList(" det , phon,?=doubtful ")).not.toThrow();
    for (const list of ["code", "sid", "zone", "x=grammar", "?", "x=Bad", "=x", "det, Det", "det, x=det"]) {
      expect(() => parseModifierList(list), list).toThrow();
    }
  });
});

/// The attributes of the `<g>` elements which carry annotations.
function groups(svg: string): Record<string, string>[] {
  return [...svg.matchAll(/<g((?: data-jsesh-[a-z-]+="[^"]*")+)>/g)].map((m) =>
    Object.fromEntries([...m[1]!.matchAll(/ (data-jsesh-[a-z-]+)="([^"]*)"/g)].map((a) => [a[1]!, a[2]!])),
  );
}

/// The codes of the signs' groups.
function codes(svg: string): string[] {
  return groups(svg)
    .map((g) => g["data-jsesh-code"])
    .filter((c): c is string => c !== undefined);
}

/// The `<g>` element which starts at `start`, with its content (balanced tags).
function elementAt(svg: string, start: number): string {
  let depth = 0;
  const re = /<(\/?)g\b[^>]*?(\/?)>/g;
  re.lastIndex = start;
  for (let m = re.exec(svg); m !== null; m = re.exec(svg)) {
    if (m[2] === "/") continue;
    depth += m[1] === "/" ? -1 : 1;
    if (depth === 0) return svg.substring(start, re.lastIndex);
  }
  throw new Error("unbalanced");
}

describe.skipIf(!glyphDataAvailable)("annotated SVG", () => {
  const options = () => ({ glyphs: nodeGlyphProvider(), measurer: new ApproximateTextMeasurer() });

  it("puts each sign in a group, with its canonical code", async () => {
    const svg = await renderToSvg("A1\\sid3-r-<-ra->", { ...options(), signAnnotations: DEFAULT_SIGN_ANNOTATIONS });
    expect(groups(svg)).toEqual([
      { "data-jsesh-code": "A1", "data-jsesh-sid": "3" },
      { "data-jsesh-code": "D21" },
      { "data-jsesh-code": "N5" },
    ]);
  });

  it("exports all options", async () => {
    const svg = await renderToSvg("A1\\sid3\\det-=n_G17", {
      ...options(),
      signAnnotations: { ...ALL, exportedModifiers: "det" },
    });
    const g = groups(svg);
    expect(g[0]).toEqual({ "data-jsesh-code": "A1", "data-jsesh-sid": "3", "data-jsesh-det": "true" });
    expect(g[1]).toEqual({ "data-jsesh-code": "N35", "data-jsesh-grammar": "true", "data-jsesh-ending": "word" });
  });

  it("puts zones in groups, with the groups of their signs inside", async () => {
    const svg = await renderToSvg("A1-%zone[layout=columns](B1-<-ra->)-A2", {
      ...options(),
      signAnnotations: DEFAULT_SIGN_ANNOTATIONS,
    });
    expect(svg).toContain('<g data-jsesh-zone="layout=columns">');
    // The signs of the zone are in its group; the others are not.
    expect(codes(elementAt(svg, svg.indexOf("<g data-jsesh-zone")))).toEqual([
      "B1",
      "N5",
    ]);
    expect(codes(svg)).toEqual(["A1", "B1", "N5", "A2"]);
    const zoneStart = svg.indexOf("data-jsesh-zone");
    expect(svg.indexOf('data-jsesh-code="A1"')).toBeLessThan(zoneStart);
    expect(svg.indexOf('data-jsesh-code="A2"')).toBeGreaterThan(zoneStart);
  });

  it("puts zones in groups only on request", async () => {
    const svg = await renderToSvg("%zone(B1)", { ...options(), signAnnotations: { code: true } });
    expect(svg).not.toContain("data-jsesh-zone");
    const withZones = await renderToSvg("%zone(B1)", { ...options(), signAnnotations: { zone: true } });
    expect(withZones).toContain('<g data-jsesh-zone="">');
  });

  it("has no group by default", async () => {
    expect(groups(await renderToSvg("A1-r", options()))).toEqual([]);
  });

  it("writes the MdC in the metadata", async () => {
    const svg = await renderToSvg("<-ra->", { ...options(), mdcMetadata: "<-ra->" });
    expect(svg).toContain(`xmlns:jsesh="${JSESH_SVG_NAMESPACE}"`);
    expect(svg).toContain("<metadata><jsesh:mdc>&#60;-ra-&#62;</jsesh:mdc></metadata>");
  });
});
