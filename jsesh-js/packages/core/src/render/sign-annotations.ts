/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

/// Annotations of the signs in the SVG output: port of
/// `jsesh.render.draw.SignAnnotator`, `SvgSignAnnotationOptions` and
/// `ConfigurableSignAnnotator`.
///
/// Each annotated sign is drawn in a `<g>` whose attributes are the
/// annotations (`data-jsesh-code`, `data-jsesh-sid`...).

import { isInFreeZone, zoneMdcOptions, type Hieroglyph, type Zone } from "../model/model.js";

/// Computes the attributes of the groups of signs and zones (full attribute
/// names, e.g. `data-jsesh-code`). An empty result means no group. The
/// groups of the signs of a zone are nested in the zone's.
export interface SignAnnotator {
  sign(h: Hieroglyph): Readonly<Record<string, string>>;
  /// None by default.
  zone?(z: Zone): Readonly<Record<string, string>>;
}

/// What [ConfigurableSignAnnotator] exports.
export interface SvgSignAnnotationOptions {
  /// Canonical Gardiner code, as `data-jsesh-code`.
  code?: boolean;
  /// Sign id (`\sid`), as `data-jsesh-sid`.
  sid?: boolean;
  /// Word and sentence ends, as `data-jsesh-ending` (`word` or `sentence`).
  ending?: boolean;
  /// Grammar mark (`=`), as `data-jsesh-grammar`.
  grammar?: boolean;
  /// Zones as groups, with their MdC options (`layout=columns,dir=rl`) as `data-jsesh-zone`.
  zone?: boolean;
  /// Comma-separated list of exported modifiers, e.g. `det, phon, ?=doubtful`.
  exportedModifiers?: string;
}

/// The default export: code, sign id and zones.
export const DEFAULT_SIGN_ANNOTATIONS: Readonly<SvgSignAnnotationOptions> = Object.freeze({ code: true, sid: true, zone: true });

/// The prefix of all attribute names.
export const SIGN_ANNOTATION_PREFIX = "data-jsesh-";

/// Names which can't be used for exported modifiers.
export const RESERVED_ANNOTATION_NAMES: ReadonlySet<string> = new Set(["code", "sid", "ending", "grammar", "zone"]);

const VALID_NAME = /^[a-z][a-z0-9-]*$/;

/// Parses a list of exported modifiers: modifier name → full attribute name.
/// Throws an `Error` (with an explanation) if the list is incorrect.
export function parseModifierList(list: string): Map<string, string> {
  const result = new Map<string, string>();
  const used = new Map<string, string>();
  for (const raw of list.split(",")) {
    const entry = raw.trim();
    if (entry === "") continue;
    const eq = entry.indexOf("=");
    const modifier = eq >= 0 ? entry.substring(0, eq).trim() : entry;
    const attribute = eq >= 0 ? entry.substring(eq + 1).trim() : entry.toLowerCase();
    if (modifier === "") throw new Error(`missing modifier name in "${entry}"`);
    if (!VALID_NAME.test(attribute)) {
      throw new Error(`invalid attribute name "${attribute}" (lower-case letters, digits and '-' only; use name=attribute)`);
    }
    if (RESERVED_ANNOTATION_NAMES.has(attribute)) throw new Error(`reserved attribute name "${attribute}"`);
    if (result.has(modifier)) throw new Error(`modifier "${modifier}" listed twice`);
    const previous = used.get(attribute);
    if (previous !== undefined) {
      throw new Error(`modifiers "${previous}" and "${modifier}" both give attribute "${attribute}"`);
    }
    used.set(attribute, modifier);
    result.set(modifier, SIGN_ANNOTATION_PREFIX + attribute);
  }
  return result;
}

/// JSesh's own annotator (`ConfigurableSignAnnotator`).
///
/// @param options what to export.
/// @param canonicalCode the canonical code of a sign code (the glyph
/// provider's `canonicalCode`).
/// @throws Error if the list of modifiers is incorrect.
export function configurableSignAnnotator(
  options: SvgSignAnnotationOptions,
  canonicalCode: (code: string) => string,
): SignAnnotator {
  const exported = parseModifierList(options.exportedModifiers ?? "");
  const p = SIGN_ANNOTATION_PREFIX;
  const sign = (h: Hieroglyph): Record<string, string> => {
    const result: Record<string, string> = {};
    const modifiers = h.modifiers;
    if (options.code) result[p + "code"] = canonicalCode(h.code);
    if (options.sid && modifiers.hasInteger("sid")) result[p + "sid"] = String(modifiers.getIntegerWithDefault("sid", 0));
    if (options.ending) {
      if (h.endingCode === "WORD_END") result[p + "ending"] = "word";
      else if (h.endingCode === "SENTENCE_END") result[p + "ending"] = "sentence";
    }
    if (options.grammar && h.grammar) result[p + "grammar"] = "true";
    for (const m of modifiers.modifiers) {
      const attribute = exported.get(m.name);
      if (attribute !== undefined && !(attribute in result)) result[attribute] = m.value === null ? "true" : String(m.value);
    }
    return result;
  };
  const zone = (z: Zone): Record<string, string> => (options.zone ? { [p + "zone"]: zoneMdcOptions(z.parameters, isInFreeZone(z)) } : {});
  return { sign, zone };
}
