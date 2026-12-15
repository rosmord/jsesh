/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

import { describe, expect, it } from "vitest";
import { readMdcDocument, writeMdcDocument } from "../src/document/document.js";
import { pictureRendering, picturesFromMap, picturesToMap } from "../src/document/pictures.js";
import { parseMdc } from "../src/mdcreader/builder.js";
import { Picture, Zone } from "../src/model/model.js";
import { signCodes } from "../src/render/codes.js";
import { HieroglyphDrawer } from "../src/render/glyphs.js";
import { buildView } from "../src/render/layout.js";
import { documentPictures } from "../src/render/pictures.js";
import { applyDocumentPreferences, DEFAULT_STYLE, withStyle, type JSeshStyle } from "../src/render/style.js";
import { drawSvg } from "../src/render/svg.js";
import { toMdc } from "../src/writer/writer.js";
import { fixturesAvailable, readFixture } from "./fixtures.js";
import { compareViews, glyphDataAvailable, nodeGlyphProvider, ReplayMeasurer, type JavaLayout } from "./layout-support.js";

describe("pictures in the header", () => {
  it("reads and writes pictures, keeping the data as is", () => {
    const pictures = {
      maxId: 3,
      pictures: [
        { code: "pic1", description: "Le mur est, « Lepsius »", svg: "PHN2Zy8+", rendering: "eyJ3Ijo0LCJoIjoyfQ==" },
        { code: "pic2", description: "", svg: "PHN2Zz48L3N2Zz4=", rendering: "eyJ3IjoxLCJoIjoxfQ==" },
      ],
    };
    const map = picturesToMap(pictures);
    expect(map["JSesh_max_picture_id"]).toBe("3");
    expect(map["JSesh_picture_pic2"]).toBe("v0 - PHN2Zz48L3N2Zz4= eyJ3IjoxLCJoIjoxfQ==");
    expect(picturesFromMap(map)).toEqual(pictures);
    expect(pictureRendering(pictures.pictures[0]!)).toEqual({ w: 4, h: 2 });
  });

  it("skips malformed pictures", () => {
    const read = picturesFromMap({
      JSesh_picture_pic1: "v0 - PHN2Zy8+",
      JSesh_picture_FOO: "v0 - PHN2Zy8+ e30=",
      JSesh_picture_pic2: "v0 - PHN2Zy8+ e30=",
      JSesh_picture_pic3: "v1 - PHN2Zy8+ e30=",
    });
    expect(read.pictures).toEqual([{ code: "pic2", description: "", svg: "PHN2Zy8+", rendering: "e30=" }]);
  });
});

describe("free zones and pictures in the model", () => {
  it("wraps the other items of a free zone in zones", () => {
    const text = parseMdc("%zone[layout=free](A1-B1-%picture[ref=pic1]-C1)");
    const free = text.getTopItemAt(0) as Zone;
    expect(free.parameters.free).toBe(true);
    expect(free.content.topItems.map((i) => i.constructor.name)).toEqual(["Zone", "Picture", "Zone"]);
    expect(toMdc(text)).toBe("%zone[layout=free](%zone(A1-B1)-%picture[ref=pic1]-%zone(C1))");
  });

  it("writes the position only in a free zone", () => {
    const text = parseMdc("%zone[layout=free](%zone[x=10,y=20](A1)-%picture[ref=pic1,x=5,width=300])-%picture[ref=pic1,x=5]");
    expect(toMdc(text)).toBe(
      "%zone[layout=free](%zone[x=10,y=20](A1)-%picture[ref=pic1,x=5,width=300])-%picture[ref=pic1]",
    );
    expect((text.getTopItemAt(1) as Picture).parameters.x).toBe(5);
  });
});

interface PicturesFixture {
  source: string;
  variants: Record<string, JavaLayout>;
}

const available = fixturesAvailable && glyphDataAvailable;
const fixture: PicturesFixture | undefined = available ? readFixture("pictures.json") : undefined;

/// The styles of `ExportFixtures.exportPictures` (other than the document's own).
const VARIANTS: Record<string, JSeshStyle> = {
  columnsRtl: withStyle(DEFAULT_STYLE, { options: { textOrientation: "VERTICAL", textDirection: "RIGHT_TO_LEFT" } }),
};

describe.skipIf(!available)("pictures, against Java", () => {
  it("reads the document written by Java, and writes the same pictures", () => {
    const document = readMdcDocument(fixture!.source, { failFast: true });
    expect(document.pictures?.maxId).toBe(2);
    const pictures = document.pictures!.pictures;
    expect(pictures.map((p) => p.code)).toEqual(["pic1", "pic2"]);
    expect(pictureRendering(pictures[0]!)).toEqual({ w: 400, h: 200 });
    expect(pictureRendering(pictures[1]!)).toEqual({ w: 30, h: 60 });
    const pictureLines = (text: string) => text.split("\n").filter((l) => /^\+\+JSesh_(picture_|max_picture)/.test(l));
    expect(pictureLines(writeMdcDocument(document))).toEqual(pictureLines(fixture!.source));
  });

  it.each(["default", "columnsRtl"])("lays out the document (%s)", async (variant) => {
    const document = readMdcDocument(fixture!.source, { failFast: true });
    const style = VARIANTS[variant] ?? applyDocumentPreferences(document.preferences, DEFAULT_STYLE);
    const provider = nodeGlyphProvider();
    await provider.loadShapes(signCodes(document.text, provider));
    const java = fixture!.variants[variant]!;
    const view = buildView(document.text, {
      style,
      drawer: new HieroglyphDrawer(provider),
      measurer: new ReplayMeasurer(java.measures),
      pictures: documentPictures(document.pictures),
    });
    expect(compareViews(view, java.view)).toBeNull();
  });

  it("draws the pictures of a free zone behind its zones, as images", async () => {
    const document = readMdcDocument(fixture!.source, { failFast: true });
    const style = applyDocumentPreferences(document.preferences, DEFAULT_STYLE);
    const provider = nodeGlyphProvider();
    await provider.loadShapes(signCodes(document.text, provider));
    const context = {
      style,
      drawer: new HieroglyphDrawer(provider),
      measurer: new ReplayMeasurer(fixture!.variants["default"]!.measures),
      pictures: documentPictures(document.pictures),
    };
    const svg = drawSvg(buildView(document.text, context), context);
    const images = [...svg.matchAll(/<image /g)].map((m) => m.index!);
    // pic1 and pic2 in the free zone, pic2 and pic1 in the line; pic9 is missing.
    expect(images).toHaveLength(4);
    expect(svg).toContain('href="data:image/svg+xml;base64,' + document.pictures!.pictures[0]!.svg + '"');
    // In the free zone, both pictures come before the first sign (`i`), although the text has a zone first.
    const firstSign = svg.indexOf("<use ");
    expect(images[0]!).toBeLessThan(firstSign);
    expect(images[1]!).toBeLessThan(firstSign);
  });
});
