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

  const javaNames = (suffix: string): Record<string, string> => {
    const text = readFileSync(join(labels, `labels${suffix}.properties`), "utf-8");
    return Object.fromEntries(
      [...text.matchAll(/^palette\.gardinerFamily\.(\w+)=(.*)$/gm)].map((m) => [m[1], m[2]]),
    );
  };

  it.skipIf(!existsSync(labels)).each(["ar", "de", "es", "fr", "it", "pt", "sv"])("has JSesh's names (%s)", (language) => {
    const english = javaNames("");
    const java = javaNames(`_${language}`);
    const names = familyNamesFor(language);
    expect(Object.keys(java)).toHaveLength(29);
    expect(Object.keys(names).sort()).toEqual(Object.keys(java).sort());
    for (const [family, name] of Object.entries(java)) {
      // A label still in English is not translated yet: the web version may have its own.
      if (name === english[family]) expect(names[family], family).toBeTruthy();
      else expect(names[family], family).toBe(name);
    }
  });
});
