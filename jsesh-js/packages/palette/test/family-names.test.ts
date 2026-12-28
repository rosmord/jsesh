/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

import { existsSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";
import { familyNamesFor } from "../src/family-names.js";

const labels = join(import.meta.dirname, "../../../../jseshLabels/src/main/resources/jsesh/resources");

describe("familyNamesFor", () => {
  it("uses the primary language", () => {
    expect(familyNamesFor("fr-CA").G).toBe("Oiseaux");
    expect(familyNamesFor("PT-br").G).toBe("Aves");
  });

  it("has no names for English and unknown languages", () => {
    for (const language of ["en", "xx", "", "constructor"]) expect(familyNamesFor(language)).toEqual({});
  });

  it.skipIf(!existsSync(labels)).each(["ar", "de", "es", "fr", "it", "pt", "sv"])("has JSesh's names (%s)", (language) => {
    const text = readFileSync(join(labels, `labels_${language}.properties`), "utf-8");
    const expected = Object.fromEntries(
      [...text.matchAll(/^palette\.gardinerFamily\.(\w+)=(.*)$/gm)].map((m) => [m[1], m[2]]),
    );
    expect(Object.keys(expected)).toHaveLength(29);
    expect(familyNamesFor(language)).toEqual(expected);
  });
});
