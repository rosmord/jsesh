/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

/// Builds the document model from the parser's AST: port of
/// `jsesh.mdcreader.AstModelBuilder` and `MDCParserModelGenerator`.

import type {
  AstBasicItem,
  AstBasicItemList,
  AstHieroglyph,
  AstHorizontalListElement,
  AstInnerGroup,
  AstModifierList,
  AstOptionList,
  AstTopItem,
  AstTopItemList,
  CartouchePart as AstCartouchePart,
  CartoucheType as AstCartoucheType,
} from "../parser/ast.js";
import { hasOption, optionInt, optionString } from "../parser/ast.js";
import { isLayoutSettingName, parseFlag, parseLayoutSetting, type TextLayoutSettings } from "../model/layout-settings.js";
import { parseMdcAst, type MdcParserOptions } from "../parser/parser.js";
import type { PhilologyKind, SignSubType } from "../parser/symbols.js";
import {
  SymbolCodes,
  lineAlignmentFromMdc,
  type CartouchePart,
  type CartoucheType,
  type LineAlignment,
} from "../model/constants.js";
import {
  AbsoluteGroup,
  AlphabeticCharacter,
  BasicItemList,
  Cadrat,
  Cartouche,
  ComplexLigature,
  HBox,
  HieroglyphicText,
  Hieroglyph,
  HorizontalListElement,
  HRule,
  InnerGroup,
  Insert,
  Stack,
  Kerning,
  Ligature,
  LineBreak,
  MdcComment,
  Modifier,
  ModifiersList,
  Overwrite,
  PageBreak,
  Philology,
  SubCadrat,
  Superscript,
  AbsoluteTab,
  Tab,
  TopItem,
  TopItemState,
  RunningAnnotation,
  Zone,
  MarginNote,
  DEFAULT_MARGIN_NOTE_PARAMETERS,
  type MarginNoteParameters,
  ZoneContent,
  ZONE_UNSET,
  TAB_AUTO,
  zoneParameters,
  DEFAULT_ZONE_PARAMETERS,
  Picture,
  PICTURE_UNSET,
  pictureParameters,
  type BasicItem,
  type ZoneParameters,
} from "../model/model.js";

/// Parses MdC text into a [HieroglyphicText].
///
/// Throws an `MdcSyntaxError` if the text is not correct.
export function parseMdc(mdc: string, options: MdcParserOptions = {}): HieroglyphicText {
  return new AstModelBuilder().buildText(parseMdcAst(mdc, options).topItems);
}

const CARTOUCHE_TYPES: Record<AstCartoucheType, CartoucheType> = {
  CARTOUCHE: "CARTOUCHE",
  SEREKH: "SEREKH",
  HWT: "HWT",
  CASTLE: "CASTLE",
  CIRCULAR_ENCLOSURE: "CIRCULAR_ENCLOSURE",
};

const CARTOUCHE_PARTS: Record<AstCartouchePart, CartouchePart> = { NONE: 0, FIRST: 1, SECOND: 2, THIRD: 3 };

const PHILOLOGY_CODES: Record<PhilologyKind, number> = {
  ERASED_SIGNS: SymbolCodes.ERASEDSIGNS,
  EDITOR_ADDITION: SymbolCodes.EDITORADDITION,
  EDITOR_SUPERFLUOUS: SymbolCodes.EDITORSUPERFLUOUS,
  PREVIOUSLY_READABLE: SymbolCodes.PREVIOUSLYREADABLE,
  SCRIBE_ADDITION: SymbolCodes.SCRIBEADDITION,
  MINOR_ADDITION: SymbolCodes.MINORADDITION,
  DUBIOUS: SymbolCodes.DUBIOUS,
};

const PLAIN_SIGN_TYPES: Record<string, number> = {
  MDC_CODE: SymbolCodes.MDCCODE,
  RED_POINT: SymbolCodes.REDPOINT,
  BLACK_POINT: SymbolCodes.BLACKPOINT,
  SMALL_TEXT: SymbolCodes.SMALLTEXT,
  HALF_SPACE: SymbolCodes.HALFSPACE,
  FULL_SPACE: SymbolCodes.FULLSPACE,
  FULL_SHADE: SymbolCodes.FULLSHADE,
  VERTICAL_SHADE: SymbolCodes.VERTICALSHADE,
  QUARTER_SHADE: SymbolCodes.QUATERSHADE,
  HORIZONTAL_SHADE: SymbolCodes.HORIZONTALSHADE,
};

/// The sign type for a hieroglyph's subtype. A philological bracket read as a
/// sign gets `kind * 2` (begin) or `kind * 2 + 1` (end).
function signTypeCode(subtype: SignSubType): number {
  if (typeof subtype === "string") return PLAIN_SIGN_TYPES[subtype]!;
  const base = PHILOLOGY_CODES[subtype.kind];
  return subtype.begin ? base * 2 : base * 2 + 1;
}

/// Port of `AstModelBuilder` (JSesh dialect: the MacScribe `r` modifier
/// compatibility is not supported).
class AstModelBuilder {
  private readonly currentState = new TopItemState();

  buildText(list: AstTopItemList): HieroglyphicText {
    return new HieroglyphicText(this.buildTopItems(list));
  }

  /// Builds the items of a text or of a zone, giving each one the current
  /// red/shaded state.
  ///
  /// Toggles are read in sequence, across zone limits: `$r-A1-%zone(A2)`
  /// makes A2 red.
  private buildTopItems(list: AstTopItemList): TopItem[] {
    const result: TopItem[] = [];
    for (const item of list.items) {
      for (const topItem of this.buildTopItem(item)) {
        // A zone has no state of its own: its content has.
        if (item.nodeType !== "Zone" && item.nodeType !== "MarginNote") {
          topItem.state = this.currentState.duplicate();
        }
        result.push(topItem);
      }
    }
    return result;
  }

  /// Toggles and `+s` build nothing; alphabetic text builds one item per
  /// character.
  private buildTopItem(item: AstTopItem): TopItem[] {
    switch (item.nodeType) {
      case "Superscript":
        // Remove protection characters (only in front of "\" and "-").
        return [new Superscript(item.text.replace(/\\(\\|-)/g, "$1"))];
      case "LineBreak":
        return [new LineBreak(item.skip, lineAlignmentOf(item.options))];
      case "PageBreak":
        return [new PageBreak(lineAlignmentOf(item.options))];
      case "AbsoluteTab":
        return [new AbsoluteTab(item.stopWidth)];
      case "Tab":
        return [new Tab(optionInt(item.options, "n", TAB_AUTO), lineAlignmentOf(item.options))];
      case "HRule":
        return [new HRule(item.lineType, item.startPos, item.endPos)];
      case "RunningAnnotation":
        // `size=fill`, or a length in percents of a quadrat. A missing or invalid size is one quadrat.
        return [
          optionString(item.options, "size", "") === "fill"
            ? RunningAnnotation.filling(item.kind)
            : new RunningAnnotation(item.kind, optionInt(item.options, "size", RunningAnnotation.DEFAULT_PERCENT)),
        ];
      case "Zone": {
        const parameters = zoneParametersOf(item.options);
        const items = this.buildTopItems(item.list);
        return [new Zone(parameters, new ZoneContent(parameters.free ? wrapForFreeZone(items) : items))];
      }
      case "Picture":
        // `ref` (the code of the picture), `x`, `y`, `width` and `height`.
        return [
          new Picture(
            pictureParameters({
              ref: optionString(item.options, "ref", ""),
              x: optionInt(item.options, "x", PICTURE_UNSET),
              y: optionInt(item.options, "y", PICTURE_UNSET),
              width: optionInt(item.options, "width", PICTURE_UNSET),
              height: optionInt(item.options, "height", PICTURE_UNSET),
            }),
          ),
        ];
      case "MarginNote":
        return [new MarginNote(marginNoteParametersOf(item.options), new ZoneContent(this.buildTopItems(item.list)))];
      default:
        return this.buildBasicItem(item);
    }
  }

  private buildBasicItem(item: AstBasicItem): BasicItem[] {
    switch (item.nodeType) {
      case "Cadrat": {
        const cadrat = new Cadrat(item.hBoxes.map((b) => new HBox(b.elements.map((e) => this.buildElement(e)))));
        cadrat.shading = item.shading;
        // Cadrat options (%quadrat[...]) are ignored, as in Java.
        // `i-(mn:n)` is read as `i-mn:n`: useless sub-quadrats are only syntax.
        return [cadrat.withoutUselessSubCadrats() ?? cadrat];
      }
      case "AlphabeticText":
        return item.scriptCode === "+"
          ? [new MdcComment(item.text)]
          : AlphabeticCharacter.fromMdcText(item.scriptCode, item.text);
      case "Toggle":
        this.applyToggle(item.toggleType);
        return [];
      case "StartHieroglyphicText":
        return [];
    }
  }

  private applyToggle(toggle: string): void {
    const s = this.currentState;
    switch (toggle) {
      case "BLACK":
        s.isRed = false;
        break;
      case "BLACK_RED":
        s.isRed = !s.isRed;
        break;
      case "RED":
        s.isRed = true;
        break;
      case "SHADING_OFF":
        s.isShaded = false;
        break;
      case "SHADING_ON":
        s.isShaded = true;
        break;
      case "SHADING_TOGGLE":
        s.isShaded = !s.isShaded;
        break;
      // LACUNA, LINE_LACUNA, OMIT: not implemented, as in Java.
    }
  }

  private buildBasicItemList(list: AstBasicItemList): BasicItemList {
    const result = new BasicItemList();
    for (const item of list.items) {
      for (const b of this.buildBasicItem(item)) result.addBasicItem(b);
    }
    return result;
  }

  private buildElement(e: AstHorizontalListElement): HorizontalListElement {
    if (e.nodeType === "ComplexLigature") {
      return new ComplexLigature(
        e.beforeGroup === null ? null : this.buildInnerGroup(e.beforeGroup),
        this.buildHieroglyph(e.hieroglyph),
        e.afterGroup === null ? null : this.buildInnerGroup(e.afterGroup),
      );
    }
    return this.buildInnerGroup(e);
  }

  private buildInnerGroup(g: AstInnerGroup): InnerGroup {
    switch (g.nodeType) {
      case "Hieroglyph":
        return this.buildHieroglyph(g);
      case "Cartouche":
        return new Cartouche(
          CARTOUCHE_TYPES[g.type],
          CARTOUCHE_PARTS[g.startPart],
          CARTOUCHE_PARTS[g.endPart],
          this.buildBasicItemList(g.content),
          flagOf(g.options, "fill"),
          flagOr(g.options, "kern", true),
        );
      case "Ligature":
        return new Ligature(g.hieroglyphs.map((h) => this.buildHieroglyph(h)));
      case "AbsoluteGroup":
        return new AbsoluteGroup(g.hieroglyphs.map((h) => this.buildHieroglyph(h)));
      case "Overwrite":
        return new Overwrite(this.buildHieroglyph(g.first), this.buildHieroglyph(g.second));
      case "SubCadrat":
        return new SubCadrat(this.buildBasicItemList(g.content));
      case "Philology":
        // Only the opening kind is kept, as in Java.
        return new Philology(PHILOLOGY_CODES[g.openingKind], this.buildBasicItemList(g.content));
      case "Insert":
        // The AST's direction names are the model's.
        return new Insert(
          g.direction,
          new SubCadrat(this.buildBasicItemList(g.firstItems)),
          new SubCadrat(this.buildBasicItemList(g.secondItems)),
          g.target,
          optionInt(g.options, "dw", 0),
          optionInt(g.options, "dh", 0),
        );
      case "Stack":
        return new Stack(
          new SubCadrat(this.buildBasicItemList(g.firstItems)),
          new SubCadrat(this.buildBasicItemList(g.secondItems)),
        );
      case "Kerning":
        // The AST's axis names are the model's.
        return new Kerning(g.axis, optionsText(g.options));
    }
  }

  private buildHieroglyph(node: AstHieroglyph): Hieroglyph {
    const h = new Hieroglyph(node.code, this.buildModifiers(node.modifiers));
    h.setGrammar(node.isGrammar);
    h.setType(signTypeCode(node.type));
    h.setEndingCode(node.endingCode);
    if (node.x !== 0 || node.y !== 0 || node.scale !== 100) {
      h.setExplicitPosition(node.x, node.y, node.scale);
    }
    return h;
  }

  private buildModifiers(list: AstModifierList): ModifiersList {
    const result = new ModifiersList();
    for (const m of list.modifiers) result.includeModifier(new Modifier(m.name, m.value));
    return result;
  }
}

/// A boolean option: a bare `name` means yes, and `name=yes`/`name=no` are accepted too.
function flagOf(options: AstOptionList, name: string): boolean {
  if (!hasOption(options, name)) return false;
  const text = optionString(options, name, null);
  return text === null || (parseFlag(text) ?? false);
}

/// Like `flagOf`, but with the value to use when the option is not given.
function flagOr(options: AstOptionList, name: string, defaultValue: boolean): boolean {
  return hasOption(options, name) ? flagOf(options, name) : defaultValue;
}

/// The alignment given by the `align` option of a line or page break.
function lineAlignmentOf(options: AstOptionList): LineAlignment {
  return lineAlignmentFromMdc(optionString(options, "align", ""));
}

/// `pos` (`start`/`end`), `scale` and `sep`; unknown options and values are ignored.
function marginNoteParametersOf(options: AstOptionList): MarginNoteParameters {
  const d = DEFAULT_MARGIN_NOTE_PARAMETERS;
  const scale = optionInt(options, "scale", d.scale);
  const sep = optionInt(options, "sep", d.sep);
  return {
    position: optionString(options, "pos", "") === "end" ? "end" : "start",
    scale: scale > 0 ? scale : d.scale,
    sep: sep >= 0 ? sep : d.sep,
  };
}

/// Reads the shared layout settings (`layout`, `dir`, `linegap`, `fitsigns`...,
/// see `layout-settings.ts`) and the settings proper to zones: `scale`, `width`,
/// `height`, `tabgap`, `separator`, `frame`, `fill` (`yes`/`no`) and `shift`. Unknown options and
/// values are ignored.
/// The items of a free zone: zones and pictures are kept as they are, and each
/// run of other items is wrapped in a zone at (0, 0) (port of
/// `AstModelBuilder.wrapForFreeZone`).
function wrapForFreeZone(items: TopItem[]): TopItem[] {
  const result: TopItem[] = [];
  let run: TopItem[] = [];
  const flush = () => {
    if (run.length > 0) result.push(new Zone(DEFAULT_ZONE_PARAMETERS, new ZoneContent(run)));
    run = [];
  };
  for (const item of items) {
    if (ZoneContent.acceptedInFreeZone(item)) {
      flush();
      result.push(item);
    } else {
      run.push(item);
    }
  }
  flush();
  return result;
}

/// The settings of a zone; `layout=free` makes a free zone, and `x`, `y` are
/// its position in a parent free zone, and `rotation` its rotation there.
function zoneParametersOf(options: AstOptionList): ZoneParameters {
  const settings: Record<string, unknown> = {};
  let fill = false;
  let free = false;
  for (const option of options.options) {
    if (option.name === "layout" && option.value.nodeType !== "Flag" && option.value.value === "free") {
      free = true;
    }
    if (option.name === "fill") {
      // A bare `fill` is read as `fill=yes`.
      fill = option.value.nodeType === "Flag" || (parseFlag(String(option.value.value)) ?? false);
    }
    if (option.value.nodeType === "Flag" || !isLayoutSettingName(option.name)) continue;
    const value = parseLayoutSetting(option.name, String(option.value.value));
    if (value !== undefined) settings[option.name] = value;
  }
  const length = (name: string) => optionInt(options, name, ZONE_UNSET);
  return zoneParameters({
    settings: settings as TextLayoutSettings,
    scale: length("scale"),
    width: length("width"),
    height: length("height"),
    tabGap: length("tabgap"),
    separator: length("separator"),
    frame: hasOption(options, "frame"),
    fill,
    free,
    x: length("x"),
    y: length("y"),
    shift: optionInt(options, "shift", 0),
    rotation: optionInt(options, "rotation", 0),
  });
}

/// The options, written back as they would appear between brackets.
function optionsText(options: AstOptionList): string {
  return options.options
    .map((o) => (o.value.nodeType === "Flag" ? o.name : o.name + "=" + o.value.value))
    .join(",");
}
