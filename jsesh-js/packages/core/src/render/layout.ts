/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

/// Computes the size and position of views: port of
/// `jsesh.render.layout.Layout` with `QuadratLayout`, `LineLayout`,
/// `ColumnLayout` and `LineAccumulator`, and of `jsesh.render.view.ViewBuilder`.
///
/// The code follows Java closely (names included), so that the two can be
/// compared view by view.

import type { CartouchePart, KerningAxis, LineAlignment, TextDirection, TextOrientation } from "../model/constants.js";
import { isHorizontalInsertion, isStartInsertion, isTopInsertion, isVerticalInsertion, SymbolCodes } from "../model/constants.js";
import {
  AbsoluteGroup,
  AlphabeticCharacter,
  Cartouche,
  HorizontalListElement,
  ModelElementAdapter,
  type BasicItemList,
  Cadrat,
  type ComplexLigature,
  type HBox,
  type HieroglyphicText,
  type Hieroglyph,
  HRule,
  RunningAnnotation,
  type Insert,
  type Stack,
  type Kerning,
  type Ligature,
  LineBreak,
  type MdcComment,
  type ModelElement,
  type Modifier,
  type ModifiersList,
  type Overwrite,
  PageBreak,
  type Philology,
  type SubCadrat,
  type Superscript,
  AbsoluteTab,
  Tab,
  Zone,
  MarginNote,
  type MarginNoteParameters,
  isTextBlock,
  type TextBlock,
  ZoneContent,
  ZONE_UNSET,
  Picture,
  pictureSize,
  zoneFills,
  isInFreeZone,
  zoneScaleFactor,
  type ZoneParameters,
} from "../model/model.js";
import { HieroglyphDrawer, scaleZone, type LigatureZone } from "./glyphs.js";
import {
  enlargedFrame,
  fitInsertion,
  placedBox,
  type HorizontalSide,
  type VerticalSide,
} from "./insert/insertion-fitter.js";
import { cartoucheLoopCurve, cartoucheLoopOutside, hwtHasSquare, hwtObstacle } from "./cartouches.js";
import type { PathSegment } from "./path.js";
import type { Spaces } from "./insert/view-outline-extractor.js";
import { Kerner } from "./insert/kerner.js";
import type { Outline } from "./insert/shape-mask.js";
import { ViewOutlineExtractor } from "./insert/view-outline-extractor.js";
import { transformPath } from "./path.js";
import {
  computeCartouchePartLength,
  computeCartoucheSecondaryLength,
  isWrapping,
  isPaginated,
  layoutSettingsChanges,
  maxColumnHeight,
  maxLineWidth,
  NO_PAGE,
  pageStride,
  percentUnit,
  philologyWidth,
  quadratDirection,
  smallTextFont,
  withStyle,
  type JSeshStyle,
  documentRight,
  startMargin,
} from "./style.js";
import { hasKerning, kerningOf, KerningPacker } from "./kerning-packer.js";
import { displayString, TextRun, type TextMeasurer } from "./text.js";
import { MDCView, Rect, type Point } from "./view.js";
import { NO_PICTURES, type PictureProvider } from "./pictures.js";


/// Everything the layout needs.
export interface LayoutContext {
  style: JSeshStyle;
  drawer: HieroglyphDrawer;
  measurer: TextMeasurer;
  /// The pictures of the text (`%picture`); none by default.
  pictures?: PictureProvider;
}

/// Builds the view tree of a model element (port of `ViewBuilder`). With
/// `start` and `end`, only these children of the element are laid out.
export function buildView(element: ModelElement, context: LayoutContext, start = 0, end = element.numberOfChildren): MDCView {
  const layout = new Layout(context);
  let topLevel = true;
  let currentView: MDCView | null = null;

  const builder = new (class extends ModelElementAdapter {
    override visitModifier(_mod: Modifier): void {
      throw new Error("this method shouldn't be called");
    }

    override visitModifiersList(_l: ModifiersList): void {
      throw new Error("this method shouldn't be called");
    }

    override visitDefault(t: ModelElement): void {
      const result = new MDCView(t);
      layout.preLayoutHook(result);
      const [a, b] = topLevel ? [start, end] : [0, t.numberOfChildren];
      topLevel = false;
      for (let i = a; i < b; i++) {
        t.getChildAt(i).accept(this);
        result.add(currentView!);
      }
      layout.layout(result);
      layout.postLayoutHook(result);
      currentView = result;
    }

    override visitHieroglyph(h: Hieroglyph): void {
      const result = new MDCView(h);
      layout.preLayoutHook(result);
      layout.layout(result);
      currentView = result;
    }
  })();
  // Builds the view of a part of the model in the middle of a layout, with the layout in its
  // current state (see `Layout.setSubViewBuilder`).
  layout.setSubViewBuilder((e) => {
    const saved = currentView;
    topLevel = false;
    e.accept(builder);
    const result = currentView!;
    currentView = saved;
    return result;
  });
  element.accept(builder);
  return currentView!;
}

/// The style in which the content of a zone is laid out and drawn
/// (`JSeshRenderContext.forZone`).
///
/// Settings which the zone doesn't set are inherited from the enclosing
/// style (see `layoutSettingsChanges`, shared with the document preferences). A
/// zone has no margins, and is never paged (a page break in a zone is a line break).
///
/// A zone in lines wraps at its width, if it has one. It never inherits the
/// wrapping width of the enclosing text. A zone in columns aligns its columns in its
/// height, if it has one. The alignment of its lines is never ignored.
///
/// The `scale` of a zone is not part of this style: the content is laid out at full size, and
/// its view is scaled afterwards. So the lengths of the zone are in its own quadrats.
///
/// A zone which fills its line (`fill=yes`) is laid out as if it had the length computed by its
/// parent as `width` (or `height`): `forcedWidth` and `forcedHeight` are then the size of its
/// content, in layout units (before its scale), or NaN to use the settings.
export function zoneStyle(parent: JSeshStyle, p: ZoneParameters, forcedWidth = NaN, forcedHeight = NaN): JSeshStyle {
  const unit = zoneLengthUnit(parent);
  const orientation = p.settings.layout ?? parent.options.textOrientation;
  const width = !Number.isNaN(forcedWidth) ? forcedWidth : p.width !== ZONE_UNSET ? (p.width * unit) : 0;
  const height = !Number.isNaN(forcedHeight) ? forcedHeight : p.height !== ZONE_UNSET ? (p.height * unit) : 0;
  const geometry: Partial<JSeshStyle["geometry"]> = {
    leftMargin: 0,
    topMargin: 0,
    page: NO_PAGE,
    wrapWidth: orientation === "HORIZONTAL" ? width : 0,
    columnHeight: orientation !== "HORIZONTAL" ? height : 0,
  };
  const base = withStyle(parent, {
    options: {
      paged: false,
      // A zone keeps its own width, even when the text is wrapped to the width of an editor.
      ignoreLineAlignment: false,
    },
    geometry,
  });
  return withStyle(base, layoutSettingsChanges(p.settings, parent.geometry.unit));
}

/// The unit of the lengths of [ZoneParameters]: one percent of the unit of the
/// document (the height of a quadrat).
export function zoneLengthUnit(style: JSeshStyle): number {
  return percentUnit(style.geometry);
}

/// The space between the frame of a zone and its content, frame included.
export function zoneFramePadding(style: JSeshStyle): number {
  return style.geometry.cartoucheMargin + style.geometry.cartoucheLineWidth;
}

/// The length of the content of a zone, before its scale, when the zone has a given outer length
/// (frame included). `parentStyle` is the style of the parent of the zone.
function forcedInnerLength(p: ZoneParameters, outerLength: number, parentStyle: JSeshStyle): number {
  const padding = p.frame ? zoneFramePadding(parentStyle) : 0;
  return Math.max(0, outerLength - 2 * padding) / zoneScaleFactor(p);
}

/// Port of `Layout`: computes the size of a view, and the position and scale
/// of its subviews (which are already laid out).
class Layout {
  private currentView!: MDCView;
  /// True if small signs are centered (it changes in cartouches).
  private centerSigns: boolean;
  private currentTextOrientation: TextOrientation;
  private currentTextDirection: TextDirection;
  private inAbsoluteGroup = false;
  private style: JSeshStyle;
  /// The styles of the enclosing zones, saved while the content of a zone is
  /// laid out with its own style (see [preLayoutHook]).
  private readonly savedZoneStyles: JSeshStyle[] = [];
  /// The values of [centerSigns] in the enclosing zones, saved with [savedZoneStyles].
  private readonly savedZoneCenterSigns: boolean[] = [];
  private readonly hieroglyphsDrawer: HieroglyphDrawer;
  private readonly measurer: TextMeasurer;
  readonly pictures: PictureProvider;
  private readonly aux = new LayoutAux(this);
  /// The lengths given by their parents to the zones which fill their line, while they are laid
  /// out again (see [fillZone]): the outer length (frame included) along the lines of the parent.
  private readonly forcedLengths = new Map<TextBlock, number>();
  /// Builds the view of a model element and of its descendants with this layout, in its current
  /// state (see [setSubViewBuilder]).
  private subViewBuilder: ((element: ModelElement) => MDCView) | undefined;

  constructor(context: LayoutContext) {
    this.style = context.style;
    this.hieroglyphsDrawer = context.drawer;
    this.measurer = context.measurer;
    this.pictures = context.pictures ?? NO_PICTURES;
    this.currentTextOrientation = this.style.options.textOrientation;
    this.currentTextDirection = this.style.options.textDirection;
    this.centerSigns = this.style.options.smallSignCentered;
  }

  layout(view: MDCView): void {
    this.currentView = view;
    // The two directions differ in retrograde writing.
    view.direction = view.model.followsQuadratDirection()
      ? quadratDirection(this.style.options)
      : this.currentTextDirection;
    view.orientation = this.currentTextOrientation;
    view.model.accept(this.aux);
  }

  /// Gives the layout a way to build the view of a part of the model, in the middle of a layout.
  /// It is needed by the zones which fill their line: their content is built again once their
  /// parent knows their length. Without it, they keep their natural size.
  setSubViewBuilder(builder: (element: ModelElement) => MDCView): void {
    this.subViewBuilder = builder;
  }

  /// The outer length given to a zone by its parent, while it is laid out again to fill its line.
  forcedLength(zone: Zone): number | undefined {
    return this.forcedLengths.get(zone);
  }

  /// Called before the subviews are built.
  preLayoutHook(view: MDCView): void {
    if (view.model instanceof Cartouche) this.centerSigns = true;
    else if (view.model instanceof AbsoluteGroup) this.inAbsoluteGroup = true;
    else if (view.model instanceof ZoneContent && isTextBlock(view.model.parent)) {
      // The content of a zone, and everything in it, is laid out with the
      // zone's own settings, until postLayoutHook.
      const zone = view.model.parent;
      this.savedZoneStyles.push(this.style);
      this.savedZoneCenterSigns.push(this.centerSigns);
      const forced = this.forcedLengths.get(zone);
      if (forced === undefined) {
        this.setStyle(zoneStyle(this.style, zone.parameters));
      } else {
        // A zone which fills its line is laid out as if it had this length as width (or height).
        const inner = forcedInnerLength(zone.parameters, forced, this.style);
        this.setStyle(
          this.currentTextOrientation === "HORIZONTAL"
            ? zoneStyle(this.style, zone.parameters, inner, NaN)
            : zoneStyle(this.style, zone.parameters, NaN, inner),
        );
      }
      this.centerSigns = this.style.options.smallSignCentered;
    }
  }

  /// The cartouche which fills its tab cell or line (`<-ra->[fill]`), if the model is a quadrat
  /// made of it alone. The view of such a quadrat is a filling view (see `FillLayout`).
  static fillingCartouche(model: ModelElement): Cartouche | undefined {
    if (!(model instanceof Cadrat)) return undefined;
    const cartouche = model.loneCartouche();
    return cartouche !== undefined && cartouche.fill ? cartouche : undefined;
  }

  /// Lays out again a view which fills its line, at the length given by its parent (port of
  /// `Layout.fillZone`). It is either a zone, or a quadrat made of a cartouche which fills.
  ///
  /// The content of a zone is built again, as if the zone had this length as `width` (or
  /// `height`, in a parent in columns). A cartouche is stretched along the lines, and its content is
  /// justified. It is called by the layout of the parent, once all its lines are
  /// placed; the state of the layout is then the one in which the view was built. If `length` is
  /// not larger than its natural length, the view gets back its natural size.
  fillZone(zoneView: MDCView, length: number): void {
    if (this.subViewBuilder === undefined) return;
    const cartouche = Layout.fillingCartouche(zoneView.model);
    if (cartouche !== undefined) {
      this.fillCartouche(zoneView, length);
      return;
    }
    const zone = zoneView.model;
    if (!(zone instanceof Zone)) return;
    const natural = zoneView.naturalLength;
    const stretched = length > natural + FILL_EPSILON;
    const savedView = this.currentView;
    const savedCenterSigns = this.centerSigns;
    this.centerSigns = this.style.options.smallSignCentered;
    if (stretched) this.forcedLengths.set(zone, length);
    try {
      zoneView.replaceSubView(0, this.subViewBuilder(zone.content));
      this.layout(zoneView);
    } finally {
      this.forcedLengths.delete(zone);
      this.currentView = savedView;
      this.centerSigns = savedCenterSigns;
    }
    zoneView.naturalLength = natural;
  }

  /// Lays out again the quadrat of a filling cartouche at a given length (port of
  /// `Layout.fillCartouche`). The quadrat is first built again at its natural size, then stretched
  /// along the lines only (see `stretchCartouche`): laying it out at a larger length would make the
  /// quadrat layout scale it down.
  private fillCartouche(quadratView: MDCView, length: number): void {
    const natural = quadratView.naturalLength;
    const savedView = this.currentView;
    const savedCenterSigns = this.centerSigns;
    this.centerSigns = this.style.options.smallSignCentered;
    try {
      const cadrat = quadratView.model as Cadrat;
      quadratView.replaceSubView(0, this.subViewBuilder!(cadrat.getHBox(0)));
      // The quadrat layout scales the view: it must start from scale 1.
      quadratView.reset();
      this.layout(quadratView);
    } finally {
      this.currentView = savedView;
      this.centerSigns = savedCenterSigns;
    }
    quadratView.naturalLength = natural;
    if (length > natural + FILL_EPSILON) {
      stretchCartouche(quadratView, length, this.currentTextOrientation === "HORIZONTAL");
    }
  }

  /// Gives its natural length to a quadrat made of a cartouche which fills.
  markFillingCartouche(view: MDCView, cadrat: Cadrat): void {
    if (Layout.fillingCartouche(cadrat) !== undefined) {
      view.naturalLength = this.currentTextOrientation === "HORIZONTAL" ? view.width : view.height;
    }
  }

  /// Called once the view is laid out.
  postLayoutHook(view: MDCView): void {
    if (view.model instanceof ZoneContent && this.savedZoneStyles.length > 0) {
      this.setStyle(this.savedZoneStyles.pop()!);
      this.centerSigns = this.savedZoneCenterSigns.pop()!;
    }
  }

  private setStyle(style: JSeshStyle): void {
    this.style = style;
    this.currentTextOrientation = style.options.textOrientation;
    this.currentTextDirection = style.options.textDirection;
  }

  // The visitor, as an inner class, shares the layout's state.
  get v(): MDCView {
    return this.currentView;
  }

  get s(): JSeshStyle {
    return this.style;
  }

  /// The style of the zone or text which encloses the zone being laid out (the one which gives
  /// the unit of the zone's lengths). Only meaningful while the content of a zone is laid out.
  get parentStyle(): JSeshStyle | undefined {
    return this.savedZoneStyles[this.savedZoneStyles.length - 1];
  }

  get drawer(): HieroglyphDrawer {
    return this.hieroglyphsDrawer;
  }

  get textMeasurer(): TextMeasurer {
    return this.measurer;
  }

  get orientation(): TextOrientation {
    return this.currentTextOrientation;
  }

  get centered(): boolean {
    return this.centerSigns;
  }

  set centered(c: boolean) {
    this.centerSigns = c;
  }

  get absoluteGroup(): boolean {
    return this.inAbsoluteGroup;
  }

  set absoluteGroup(b: boolean) {
    this.inAbsoluteGroup = b;
  }

  /// The scale from font units to points.
  computeScale(): number {
    return this.hieroglyphsDrawer.scaleFromFontToStyle(this.style);
  }

  getGroupUnitScale(): number {
    return this.hieroglyphsDrawer.getGroupUnitLength() * this.computeScale();
  }

  /// @param spaces how spaces count as obstacles (see `Kerner`; true is `ALL`).
  kerner(spaces: Spaces | boolean = false): Kerner {
    return new Kerner(this.hieroglyphsDrawer, this.computeScale(), quadratDirection(this.style.options), spaces);
  }

  /// A packer which leaves the space between signs between the elements which are not kerned.
  packer(axis: KerningAxis): KerningPacker {
    return new KerningPacker(this.kerner(), axis, this.style.geometry.smallSkip);
  }
}

class LayoutAux extends ModelElementAdapter {
  constructor(private readonly l: Layout) {
    super();
  }

  override visitAbsoluteGroup(g: AbsoluteGroup): void {
    const v = this.l.v;
    for (let i = 0; i < v.numberOfSubviews; i++) {
      const subv = v.getSubView(i);
      const h = g.hieroglyphs[i]!;
      subv.resetPos();
      subv.position.x = h.x * this.l.getGroupUnitScale();
      subv.position.y = h.y * this.l.getGroupUnitScale();
    }
    v.fitToSubViews(false);
    this.l.absoluteGroup = false;
  }

  /// A character on its own. In a run of text, its width is then adjusted
  /// by [TextRun.layoutRuns], and its position set by its parent's layout.
  override visitAlphabeticCharacter(c: AlphabeticCharacter): void {
    const style = this.l.s;
    const m = this.l.textMeasurer.characterMetrics(style.fonts, c.script, displayString(c, style.fonts));
    const v = this.l.v;
    v.width = m.advance;
    // The font's ascent and descent, so that all characters of a run share
    // the same box and baseline.
    v.height = m.ascent + m.descent;
    // The baseline is alphabeticTextBaseline above the quadrats' bottom line.
    const g = style.geometry;
    v.deltaBaseY = (g.maxCadratHeight - g.alphabeticTextBaseline) - m.ascent;
  }

  /// Comments are not displayed.
  override visitComment(_c: MdcComment): void {
    this.l.v.reset();
    this.l.v.resetPos();
  }

  /// Lays out the subviews one after another, in the text orientation,
  /// keeping each run of text together, on one line.
  private layoutWithRuns(runs: TextRun[], horizontal: boolean, skip: number): void {
    const v = this.l.v;
    const mirrored = v.direction !== "LEFT_TO_RIGHT";
    const n = v.numberOfSubviews;
    let totalMain = 0;
    let maxCross = 0;
    let units = 0;
    let runIndex = 0;
    for (let i = 0; i < n; ) {
      let main: number;
      let cross: number;
      const run = runs[runIndex];
      if (run !== undefined && run.start === i) {
        runIndex++;
        let h = 0;
        for (const rv of run.views(v)) h = Math.max(h, rv.height);
        main = horizontal ? run.width : h;
        cross = horizontal ? h : run.width;
        i = run.end;
      } else {
        const sv = v.getSubView(i++);
        main = horizontal ? sv.width : sv.height;
        cross = horizontal ? sv.height : sv.width;
      }
      totalMain += main;
      maxCross = Math.max(maxCross, cross);
      units++;
    }
    totalMain += skip * (units - 1);
    if (horizontal) {
      v.width = totalMain;
      v.height = maxCross;
    } else {
      v.width = maxCross;
      v.height = totalMain;
    }
    let pos = 0;
    runIndex = 0;
    for (let i = 0; i < n; ) {
      const run = runs[runIndex];
      if (run !== undefined && run.start === i) {
        runIndex++;
        const views = run.views(v);
        let lineHeight = 0;
        views.forEach((rv, k) => {
          rv.resetPos();
          if (horizontal) {
            rv.position = { x: pos + run.layoutOffset(k, mirrored), y: 0 };
          } else {
            const x0 = (maxCross - run.width) / 2;
            rv.position = { x: x0 + run.layoutOffset(k, mirrored), y: pos };
          }
          lineHeight = Math.max(lineHeight, rv.height);
        });
        pos += (horizontal ? run.width : lineHeight) + skip;
        i = run.end;
      } else {
        const sv = v.getSubView(i++);
        sv.resetPos();
        if (horizontal) {
          sv.position = { x: pos, y: 0 };
          pos += sv.width + skip;
        } else {
          sv.position = { x: (maxCross - sv.width) / 2, y: pos };
          pos += sv.height + skip;
        }
      }
    }
  }

  override visitBasicItemList(l: BasicItemList): void {
    const style = this.l.s;
    const runs = TextRun.layoutRuns(this.l.v, style.fonts, this.l.textMeasurer);
    const horizontal = style.options.textOrientation === "HORIZONTAL";
    if (runs.length > 0) {
      this.layoutWithRuns(runs, horizontal, style.geometry.smallSkip);
    } else if (hasKerning(this.l.v)) {
      this.layoutKernedList(horizontal);
    } else if (horizontal) {
      this.visitDefault(l);
    } else {
      this.l.v.stackTop(style.geometry.smallSkip);
      this.l.v.centerSubViewHorizontally();
    }
  }

  /// Lays out a list of elements with kerning operators, one after another in the text
  /// orientation. The result is the same as without them, except for the kerning.
  private layoutKernedList(horizontal: boolean): void {
    const v = this.l.v;
    const cross = horizontal ? v.maximalHeightOfSubView : v.maximalWidthOfSubView;
    for (const sub of v.subviews) {
      sub.resetPos();
      const kerning = kerningOf(sub) !== undefined;
      if (horizontal) sub.position.y = kerning ? (cross - sub.height) / 2 : 0;
      else sub.position.x = (cross - sub.width) / 2;
    }
    const length = this.l.packer(horizontal ? "HORIZONTAL" : "VERTICAL").pack(v);
    v.width = horizontal ? length : cross;
    v.height = horizontal ? cross : length;
  }

  override visitCadrat(c: Cadrat): void {
    new QuadratLayout(this.l.s, this.l.drawer, this.l.kerner(), this.l.centered, this.l.orientation).layout(this.l.v, c);
    // A quadrat made of a cartouche which fills is a filling view, but, unlike a running
    // annotation, it has a real natural length: it pushes the tab stops, and is then stretched to
    // the width of the widest.
    this.l.markFillingCartouche(this.l.v, c);
  }

  /// A cartouche: its content, and space for the frame. A cartouche has only
  /// one subview.
  override visitCartouche(c: Cartouche): void {
    const style = this.l.s;
    const v = this.l.v;
    const subView = v.firstSubView;
    // Dimension along the main axis, and the other one.
    let longDim = 0;
    const smallDim = 2 * computeCartoucheSecondaryLength(style, c.type);
    const dSmall = computeCartoucheSecondaryLength(style, c.type);
    longDim += computeCartouchePartLength(style, c.type, c.startPart);
    const dLong = longDim;
    longDim += computeCartouchePartLength(style, c.type, c.endPart);
    const g = style.geometry;
    if (this.l.orientation === "HORIZONTAL") {
      v.width = subView.width + longDim;
      v.height = Math.max(subView.height + smallDim, g.maxCadratHeight + smallDim);
      subView.position = { x: dLong, y: dSmall };
    } else {
      v.height = subView.height + longDim;
      if (subView.width < (g.maxCadratWidth + smallDim)) {
        v.width = g.maxCadratWidth + smallDim;
      } else {
        v.width = subView.width + smallDim;
      }
      const innerMargin = (v.width - subView.width) / 2;
      subView.position = { x: innerMargin, y: dLong };
    }
    if (hasKernableEnds(c) && c.kernLoops) this.kernCartoucheEnds(c, subView);
    // Align the cartouche's content with the text.
    if (this.l.orientation === "HORIZONTAL") {
      v.deltaBaseY = -dSmall;
      v.deltaBaseX = 0;
    } else {
      v.deltaBaseY = 0;
      v.deltaBaseX = -dSmall;
    }
    // Reset the centering, changed by preLayoutHook.
    this.l.centered = style.options.smallSignCentered;
  }

  /// The obstacle which an end of a cartouche is for the signs, if any.
  private cartoucheEndObstacle(
    c: Cartouche,
    part: CartouchePart,
    lowSide: boolean,
    horizontal: boolean,
    length: number,
    cross: number,
  ): PathSegment[] | null {
    if (part === 0) return null;
    const style = this.l.s;
    if (c.type === "HWT") return hwtHasSquare(part) ? hwtObstacle(style, part, lowSide, horizontal, length, cross) : null;
    return cartoucheLoopOutside(cartoucheLoopCurve(style, c.type, part, lowSide, horizontal, length, cross), lowSide, horizontal);
  }

  /// Lets the content of a cartouche slip into its ends (port of `Layout.kernCartoucheEnds`).
  ///
  /// The ends of a regular cartouche or of a circular enclosure behave as if `%hkern` (`%vkern` in
  /// columns) was active between the content and the loop: a small sign in the middle of the line
  /// gets closer to the end than the chord of the loop, but never closer than the usual margin to
  /// the curve. The ends of a hwt enclosure with a square do the same: the square is an obstacle
  /// (considered as filled), and signs which stay clear of it slip into the corner, up to the end
  /// line. The cartouche gets shorter accordingly. The drawing does not change: it only depends on
  /// the size of the view.
  ///
  /// The cartouche is supposed to be laid out as if the content was against the chords. Positions
  /// are in layout coordinates: the start of the cartouche is at the low end, also in right-to-left
  /// text.
  private kernCartoucheEnds(c: Cartouche, content: MDCView): void {
    const style = this.l.s;
    const v = this.l.v;
    const g = style.geometry;
    const horizontal = this.l.orientation === "HORIZONTAL";
    const axis: KerningAxis = horizontal ? "HORIZONTAL" : "VERTICAL";
    const cross = horizontal ? v.height : v.width;
    const hwt = c.type === "HWT";
    // The same margin as between the cartouche body and its content.
    const skip = hwt ? g.cartoucheMargin + g.cartoucheLineWidth : g.cartoucheMargin + g.cartoucheLineWidth / 2;
    // An explicit space at the start or the end is room the user asked for. In a hwt, the space of
    // a stack such as `t:.` is only there to lift the sign: it does not count.
    const kerner = this.l.kerner(hwt ? "STANDALONE" : "ALL");
    const endLength = computeCartouchePartLength(style, c.type, c.endPart);
    const startLength = computeCartouchePartLength(style, c.type, c.startPart);
    const contentLength = horizontal ? content.width : content.height;
    let contentStart = horizontal ? content.position.x : content.position.y;
    const startObstacle = this.cartoucheEndObstacle(c, c.startPart, true, horizontal, contentStart + contentLength + endLength, cross);
    if (startObstacle !== null) {
      const startShift = kerner.shiftTowardsShape([content], startObstacle, true, axis, skip, contentStart);
      contentStart -= startShift;
      if (horizontal) content.position.x = contentStart;
      else content.position.y = contentStart;
    }
    // The end is drawn against the end of the (moved) content.
    let length = contentStart + contentLength + endLength;
    const endObstacle = this.cartoucheEndObstacle(c, c.endPart, false, horizontal, length, cross);
    if (endObstacle !== null) {
      // The chords must not cross.
      length -= kerner.shiftTowardsShape([content], endObstacle, false, axis, skip, contentStart + contentLength - startLength);
    }
    if (horizontal) v.width = length;
    else v.height = length;
  }

  override visitComplexLigature(ligature: ComplexLigature): void {
    const zones: (LigatureZone | undefined)[] = [];
    for (let i = 0; i < 3; i++) {
      const scale = this.l.computeScale();
      const scale1 =
        ligature.hieroglyph.relativeSize !== 100 ? (scale * (ligature.hieroglyph.relativeSize / 100)) : scale;
      const z = this.l.drawer.getLigatureZone(i, ligature.hieroglyph.code);
      zones.push(z === undefined ? undefined : scaleZone(z, scale1));
    }
    const v = this.l.v;
    let index = 0;
    // Subviews: before group, hieroglyph, after group.
    if (ligature.beforeGroup !== null) {
      // Without a zone, ^^^ means "*".
      if (zones[0] !== undefined) placeView(zones[0], v.getSubView(index));
      index++;
    }
    // The hieroglyph stays at 0,0, with scale 1.
    index++;
    if (ligature.afterGroup !== null) {
      const afterGroupView = v.getSubView(index);
      // A "bottom" zone is preferred to the "after" zone.
      if (zones[2] !== undefined) placeView(zones[2], afterGroupView);
      else if (zones[1] !== undefined) placeView(zones[1], afterGroupView);
    }
    // Zones may have negative coordinates.
    v.fitToSubViews(true);
  }

  override visitDefault(_t: ModelElement): void {
    const style = this.l.s;
    const v = this.l.v;
    if (v.numberOfSubviews !== 0) {
      if (style.options.textOrientation === "HORIZONTAL") {
        // Elements one after another.
        v.width = v.sumOfSubViewsWidths + (style.geometry.smallSkip * (v.numberOfSubviews - 1));
        v.height = v.maximalHeightOfSubView;
        v.distributeHorizontally();
      } else {
        // Elements one on top of the other.
        const height = v.sumOfSubViewsHeights + (style.geometry.smallSkip * (v.numberOfSubviews - 1));
        v.width = v.maximalWidthOfSubView;
        v.height = height;
        v.distributeFromTopToBottom();
      }
    }
  }

  override visitHBox(b: HBox): void {
    const style = this.l.s;
    const v = this.l.v;
    const h = v.maximalHeightOfSubView;
    // Enlarge high signs which stand alone, as in sw*(i*i:Z2) in columns,
    // where sw should be as high as the whole quadrat.
    for (const subView of v.subviews) {
      const group = subView.model as HorizontalListElement;
      let shouldEnlarge = false;
      if (group.containsOnlyOneSign()) {
        if (subView.height > style.geometry.largeSignSizeRatio * this.l.drawer.getHeightOfA1()) {
          shouldEnlarge = true;
        }
      }
      if (shouldEnlarge) {
        // Only for signs which are not explicitly scaled.
        const hiero = group.getLoneSign();
        if (hiero.relativeSize === 100) subView.reScale(h / subView.height);
      }
      new ViewVerticalEnlarger().enlarge(subView, h);
    }
    const w = v.sumOfSubViewsWidths + ((v.numberOfSubviews - 1) * style.geometry.smallSkip);
    v.height = h;
    v.width = w;
    // The positions are set by the quadrat.
    for (const subView of v.subviews) new ViewVerticalEnlarger().enlarge(subView, h);
    // With kerning, the horizontal positions are fixed here, as kerned elements must stay
    // together. Elements are aligned on the bottom line, as in the cadrat.
    if (b.containsKerning()) {
      for (const subView of v.subviews) {
        subView.position.y = kerningOf(subView) !== undefined ? h / 2 : (h - subView.height);
      }
      v.width = this.l.packer("HORIZONTAL").pack(v);
    }
  }

  /// Kerning operators take no room: their place only depends on the elements around them.
  override visitKerning(_k: Kerning): void {
    this.l.v.width = 0;
    this.l.v.height = 0;
  }

  override visitHieroglyph(h: Hieroglyph): void {
    const style = this.l.s;
    const g = style.geometry;
    const v = this.l.v;
    const drawer = this.l.drawer;
    switch (h.type) {
      case SymbolCodes.SMALLTEXT: {
        const r = this.l.textMeasurer.smallTextDimensions(smallTextFont(style), h.getSmallText());
        v.height = r.height;
        v.width = r.width;
        break;
      }
      case SymbolCodes.FULLSHADE:
      case SymbolCodes.FULLSPACE:
        v.width = g.maxCadratWidth;
        v.height = g.maxCadratHeight;
        break;
      case SymbolCodes.QUATERSHADE:
      case SymbolCodes.HALFSPACE:
        v.width = g.maxCadratWidth / 2;
        v.height = g.maxCadratHeight / 2;
        break;
      case SymbolCodes.VERTICALSHADE:
        v.width = g.maxCadratWidth / 2;
        v.height = g.maxCadratHeight;
        break;
      case SymbolCodes.HORIZONTALSHADE:
        v.width = g.maxCadratWidth;
        v.height = g.maxCadratHeight / 2;
        break;
      case SymbolCodes.BEGINERASE:
      case SymbolCodes.ENDERASE:
      case SymbolCodes.REDPOINT:
      case SymbolCodes.BLACKPOINT:
      case SymbolCodes.BEGINEDITORADDITION:
      case SymbolCodes.ENDEDITORADDITION:
      case SymbolCodes.BEGINEDITORSUPERFLUOUS:
      case SymbolCodes.ENDEDITORSUPERFLUOUS:
      case SymbolCodes.BEGINPREVIOUSLYREADABLE:
      case SymbolCodes.ENDPREVIOUSLYREADABLE:
      case SymbolCodes.BEGINMINORADDITION:
      case SymbolCodes.ENDMINORADDITION:
      case SymbolCodes.BEGINSCRIBEADDITION:
      case SymbolCodes.ENDSCRIBEADDITION:
      case SymbolCodes.BEGINDUBIOUS:
      case SymbolCodes.ENDDUBIOUS: {
        // Either a fixed shape (one quadrat high), or a shape which takes its
        // height from the surrounding signs (then small for now).
        const fixed = h.relativeSize !== 100 || this.l.absoluteGroup || h.isAloneInQuadrat() || h.angle !== 0;
        if (!fixed) v.yStretchable = true;
        const rect = drawer.getBBox(h.code, h.angle, fixed);
        v.width = rect?.width ?? 0;
        v.height = rect?.height ?? 0;
        break;
      }
      case SymbolCodes.MDCCODE: {
        const code = h.code;
        if (drawer.isKnown(code)) {
          const s = drawer.getBBox(code, h.angle, true)!;
          v.height = s.height * this.l.computeScale();
          v.width = s.width * this.l.computeScale();
        } else {
          const r = this.l.textMeasurer.smallTextDimensions(smallTextFont(style), code);
          v.height = r.height;
          v.width = r.width;
        }
        break;
      }
    }
    if (h.relativeSize !== 100) v.reScale(h.relativeSize / 100);
  }

  /// At least one quadrat wide, and as wide as the page or the zone if there is one. Without a
  /// width to fill, [LineLayout] widens the rule to the width of the text, once all the lines
  /// are known.
  override visitHRule(_h: HRule): void {
    const g = this.l.s.geometry;
    let width = g.maxCadratWidth;
    if (this.l.orientation === "HORIZONTAL" && isWrapping(g)) width = Math.max(width, maxLineWidth(g));
    this.l.v.width = width;
    this.l.v.height = this.l.s.geometry.wideLineWidth;
  }

  /// A running annotation is a line along the text: `percent` % of a quadrat long, and one
  /// quadrat across. With `size=fill` its natural length is 0, and it is stretched by
  /// [FillLayout] (to the rest of its line, or of its tab cell).
  override visitRunningAnnotation(a: RunningAnnotation): void {
    const g = this.l.s.geometry;
    const length = a.fill ? 0 : (a.percent * zoneLengthUnit(this.l.s));
    if (this.l.orientation === "HORIZONTAL") {
      this.l.v.width = length;
      this.l.v.height = g.maxCadratHeight;
    } else {
      this.l.v.width = g.maxCadratWidth;
      this.l.v.height = length;
    }
    if (a.fill) this.l.v.naturalLength = 0;
  }

  /// Layout of an insertion: the inserted group is fitted into the free space of the main sign,
  /// according to the actual shapes of both.
  ///
  /// The result is given in *drawing* coordinates, as the signs are drawn (this matters for
  /// right-to-left text, where views are mirrored). The sub views' positions are then converted to
  /// layout coordinates.
  ///
  /// Right-to-left text must be drawn as the exact mirror image of left-to-right text, but the fit
  /// (which rasterises the shapes on a grid anchored on the left of the frame) is not symmetric. So,
  /// as in Java's `InsertPlacer`, the fit is always computed in the left-to-right orientation: in
  /// right-to-left text, the outlines are mirrored back before the fit, and the result is
  /// mirrored afterwards.
  override visitInsert(insert: Insert): void {
    const v = this.l.v;
    // The sub views are in reading order, and the target may be either of them.
    const mainView = v.getSubView(insert.target - 1);
    const insertedView = v.getSubView(2 - insert.target);
    const rightToLeft = v.direction === "RIGHT_TO_LEFT";

    const direction = insert.direction;
    let horizontal: HorizontalSide = "CENTER";
    if (isHorizontalInsertion(direction)) {
      // In the left-to-right orientation of the fit, "start" is on the left.
      horizontal = isStartInsertion(direction) ? "LEFT" : "RIGHT";
    }
    let vertical: VerticalSide = "CENTER";
    if (isVerticalInsertion(direction)) vertical = isTopInsertion(direction) ? "TOP" : "BOTTOM";

    const outlineExtractor = new ViewOutlineExtractor(this.l.drawer, this.l.computeScale(), v.direction);
    const mainWidth = mainView.width;
    const insertedWidth = insertedView.width;
    const mainBox = new Rect(0, 0, mainWidth, mainView.height);
    const insertedBox = new Rect(0, 0, insertedWidth, insertedView.height);
    let mainShapes = outlineExtractor.outlines(mainView);
    let insertedShapes = outlineExtractor.outlines(insertedView);
    if (rightToLeft) {
      mainShapes = mirrorOutlines(mainShapes, mainWidth);
      insertedShapes = mirrorOutlines(insertedShapes, insertedWidth);
    }
    let frame = enlargedFrame(mainBox, insertedBox, horizontal, vertical, insert.dw, insert.dh);
    let placement = fitInsertion({
      target: mainShapes,
      frame,
      inserted: insertedShapes,
      insertedBox,
      horizontal,
      vertical,
    });
    if (rightToLeft) {
      // Back to drawing coordinates: the frame is mirrored across the main element's box. A point
      // x of the (drawn) inserted element is the point insertedWidth - x of the fitted one, which
      // went to tx + s (insertedWidth - x), mirrored into mainWidth - tx - s insertedWidth + s x.
      frame = new Rect(mainWidth - frame.maxX, frame.y, frame.width, frame.height);
      placement = {
        ...placement,
        translateX: mainWidth - placement.translateX - placement.scale * insertedWidth,
      };
    }

    insertedView.reScale(placement.scale);
    const placed = placedBox(placement, insertedBox);
    // The whole group: the (possibly enlarged) frame and the inserted element.
    const whole = frame.union(placed);
    v.width = whole.width;
    v.height = whole.height;

    let mainX = mainBox.x - whole.minX;
    let insertedX = placed.minX - whole.minX;
    if (rightToLeft) {
      // Drawing mirrors layout positions across the view's width.
      mainX = v.width - mainX - mainView.width;
      insertedX = v.width - insertedX - insertedView.width;
    }
    mainView.position = { x: mainX, y: mainBox.y - whole.minY };
    insertedView.position = { x: insertedX, y: placed.minY - whole.minY };
  }

  override visitLigature(l: Ligature): void {
    const v = this.l.v;
    const drawer = this.l.drawer;
    const codes = l.hieroglyphs.map((h) => h.code);
    const pos = drawer.getPositions(codes);
    if (pos !== undefined) {
      // Predefined ligature, for unscaled signs.
      pos.forEach((posAtk, k) => {
        const subv = v.getSubView(k);
        const signScale = this.l.computeScale();
        const x = (posAtk.x * signScale) * this.l.getGroupUnitScale();
        const y = (posAtk.y * signScale) * this.l.getGroupUnitScale();
        subv.resetPos();
        subv.reScale(posAtk.scale / 100);
        subv.position = { x, y };
      });
    } else if (l.numberOfChildren === 2) {
      // First consider that the first sign is larger, and put the second
      // "below" it.
      let largerSignIndex = 0;
      let smallerSignIndex = 1;
      let ligatureZonePosition = 2;
      // If the second sign is larger, use it and link *before* it.
      if (v.getSubView(1).height * 0.8 > v.getSubView(0).height) {
        largerSignIndex = 1;
        smallerSignIndex = 0;
        ligatureZonePosition = 0;
      }
      const largerCode = l.hieroglyphs[largerSignIndex]!.code;
      // If the larger sign has no zone 2, try zone 1.
      if (ligatureZonePosition === 2 && drawer.getLigatureZone(ligatureZonePosition, largerCode) === undefined) {
        ligatureZonePosition = 1;
      }
      const ligatureZone = drawer.getLigatureZone(ligatureZonePosition, largerCode);
      if (ligatureZone !== undefined) {
        v.getSubView(largerSignIndex).resetPos();
        placeView(scaleZone(ligatureZone, this.l.computeScale()), v.getSubView(smallerSignIndex));
      }
    } else if (l.numberOfChildren === 3) {
      // A ligature centered on the second sign.
      const code = l.hieroglyphs[1]!.code;
      const r1 = drawer.getLigatureZone(0, code);
      const r2 = drawer.getLigatureZone(1, code);
      if (r1 !== undefined && r2 !== undefined) {
        v.getSubView(1).resetPos();
        placeView(scaleZone(r1, this.l.computeScale()), v.getSubView(0));
        placeView(scaleZone(r2, this.l.computeScale()), v.getSubView(2));
      }
    }
    v.fitToSubViews(true);
  }

  /// The skip after a line break is decided by the text layout.
  override visitLineBreak(_b: LineBreak): void {
    this.l.v.width = 0;
    this.l.v.height = this.l.s.geometry.maxCadratHeight;
  }

  override visitOverwrite(_o: Overwrite): void {
    const v = this.l.v;
    v.width = Math.max(v.getSubView(0).width, v.getSubView(1).width);
    v.height = Math.max(v.getSubView(0).height, v.getSubView(1).height);
    v.centerSubViewHorizontally();
    v.centerSubViewsVertically();
  }

  /// Layout of a stack: the two groups are centered one over the other, as for an overwrite.
  ///
  /// Each group is first calibrated on its own, as a quadrat would be: if it is larger than the
  /// maximal quadrat height (maximal width in columns), it is scaled down, and the other group is
  /// left alone. Otherwise the enclosing quadrat would shrink the whole stack.
  override visitStack(_s: Stack): void {
    const v = this.l.v;
    const g = this.l.s.geometry;
    for (let i = 0; i < 2; i++) {
      const subView = v.getSubView(i);
      const scale =
        this.l.orientation === "HORIZONTAL" ? g.maxCadratHeight / subView.height : g.maxCadratWidth / subView.width;
      if (scale < 1) subView.reScale(scale);
    }
    v.width = Math.max(v.getSubView(0).width, v.getSubView(1).width);
    v.height = Math.max(v.getSubView(0).height, v.getSubView(1).height);
    v.centerSubViewHorizontally();
    v.centerSubViewsVertically();
  }

  override visitPageBreak(_b: PageBreak): void {}

  override visitPhilology(p: Philology): void {
    const v = this.l.v;
    const subView = v.firstSubView;
    const margin = philologyWidth(p.type) + this.l.s.geometry.smallSkip;
    subView.position = { x: margin, y: 0 };
    v.width = (margin * 2) + subView.width;
    v.height = subView.height;
  }

  override visitSubCadrat(_c: SubCadrat): void {
    const v = this.l.v;
    v.width = v.sumOfSubViewsWidths;
    v.height = v.maximalHeightOfSubView;
    v.distributeHorizontally();
  }

  override visitSuperscript(s: Superscript): void {
    const style = this.l.s;
    const dims = this.l.textMeasurer.smallTextDimensions(smallTextFont(style), s.text);
    this.l.v.width = dims.width;
    this.l.v.height = Math.max(style.geometry.maxCadratHeight, dims.height + style.geometry.smallSkip * 2);
  }

  /// Tab stops are handled by the text layout.
  override visitAbsoluteTab(_t: AbsoluteTab): void {}

  /// Tabs are handled when laying out the top items.
  override visitTab(_t: Tab): void {}

  override visitHieroglyphicText(_t: HieroglyphicText): void {
    this.layoutTopItems();
  }

  /// The content of a zone is laid out as a text, in the zone's style (see
  /// [Layout.preLayoutHook]).
  override visitZoneContent(content: ZoneContent): void {
    if (content.isFree) this.layoutFreeItems(content);
    else this.layoutTopItems();
  }

  /// Places the items of a free zone (zones and pictures) at their own position, `x` and `y`, in
  /// percent of a quadrat. The content is as large as the bounding box of the items, from the
  /// origin. The drawing mirrors right-to-left free zones, so that `x` is the distance from the
  /// right edge (port of `Layout.layoutFreeItems`). The position of a turned zone is the one of
  /// the box around it.
  private layoutFreeItems(content: ZoneContent): void {
    const v = this.l.v;
    const unit = zoneLengthUnit(this.l.s);
    let width = 0;
    let height = 0;
    for (let i = 0; i < v.numberOfSubviews; i++) {
      const sub = v.getSubView(i);
      const item = content.getTopItemAt(i);
      let x = 0;
      let y = 0;
      if (item instanceof Zone || item instanceof Picture) {
        const p = item.parameters;
        x = (p.x === ZONE_UNSET ? 0 : p.x) * unit;
        y = (p.y === ZONE_UNSET ? 0 : p.y) * unit;
      }
      sub.resetPos();
      sub.position = { x, y };
      // A turned zone occupies the box around it (see visitZone).
      width = Math.max(width, x + sub.outerWidth);
      height = Math.max(height, y + sub.outerHeight);
    }
    v.width = width;
    v.height = height;
  }

  /// A picture has the size given by its parameters, or its own size (one SVG unit is one
  /// point). A picture which can't be found is one quadrat wide and high, unless its parameters
  /// give a size.
  override visitPicture(picture: Picture): void {
    const style = this.l.s;
    const quadrat = style.geometry.maxCadratHeight;
    const data = this.l.pictures.picture(picture.ref);
    const [w, h] = pictureSize(
      picture.parameters,
      data?.width ?? quadrat,
      data?.height ?? quadrat,
      1,
      zoneLengthUnit(style),
    );
    this.l.v.width = w;
    this.l.v.height = h;
  }

  /// A zone is its content, of natural or fixed size, plus the frame's
  /// padding. It is aligned so that its content starts where the quadrats of
  /// the line (or column) start. A zone of a free zone may be turned: its view keeps its own
  /// size, and is turned in its parent (see [MDCView.rotation]).
  override visitZone(zone: Zone): void {
    const style = this.l.s;
    const p = zone.parameters;
    const v = this.l.v;
    const content = v.firstSubView;
    const unit = zoneLengthUnit(style);
    const padding = p.frame ? zoneFramePadding(style) : 0;
    let width = p.width !== ZONE_UNSET ? (p.width * unit) : content.width;
    let height = p.height !== ZONE_UNSET ? (p.height * unit) : content.height;
    const horizontalParent = this.l.orientation === "HORIZONTAL";
    const forced = this.l.forcedLength(zone);
    if (forced !== undefined) {
      // Stretched by its parent, to fill its line.
      const inner = forcedInnerLength(p, forced, style);
      if (horizontalParent) width = inner;
      else height = inner;
    }
    if (zone.content.numberOfChildren === 0) {
      // An empty zone stays visible, and can be clicked into.
      width = Math.max(width, style.geometry.maxCadratHeight);
      height = Math.max(height, style.geometry.maxCadratHeight);
    }
    // The content takes the whole inner area, so that right-to-left content
    // is mirrored across the zone's width, not its own.
    content.width = width;
    content.height = height;
    if (p.scale !== ZONE_UNSET) {
      // The content is laid out at full size, in the zone's own quadrats: its view is scaled.
      content.reScale(zoneScaleFactor(p));
      width = content.width;
      height = content.height;
    }
    content.resetPos();
    content.position = { x: padding, y: padding };
    v.width = width + 2 * padding;
    v.height = height + 2 * padding;
    if (!zoneFills(p, horizontalParent)) v.naturalLength = NaN;
    else if (forced === undefined) v.naturalLength = horizontalParent ? v.width : v.height;
    // In a free zone, the zone is placed by its x and y only, and may be turned (around its
    // centre, frame included).
    const inFreeZone = isInFreeZone(zone);
    v.rotation = inFreeZone ? p.rotation : 0;
    const shift = inFreeZone ? 0 : p.shift * unit;
    if (this.l.orientation === "HORIZONTAL") {
      v.deltaBaseX = 0;
      v.deltaBaseY = shift - padding;
    } else {
      v.deltaBaseX = shift - padding;
      v.deltaBaseY = 0;
    }
  }

  /// A margin note is its content, scaled. Its place outside the line is given by the layout of
  /// its parent (see [MarginNotePlacer]).
  override visitMarginNote(marginNote: MarginNote): void {
    const v = this.l.v;
    const content = v.firstSubView;
    let width = content.width;
    let height = content.height;
    if (marginNote.content.numberOfChildren === 0) {
      // An empty margin note can be clicked into.
      width = Math.max(width, this.l.s.geometry.maxCadratHeight);
      height = Math.max(height, this.l.s.geometry.maxCadratHeight);
    }
    content.width = width;
    content.height = height;
    content.reScale(zoneScaleFactor(marginNote.parameters));
    content.resetPos();
    v.width = content.width;
    v.height = content.height;
    v.deltaBaseX = 0;
    v.deltaBaseY = 0;
  }

  /// The minimal space between a tab cell and the next tab stop, in a zone: its `tabgap`, or
  /// else the space between signs.
  ///
  /// `parentStyle` is the style of the enclosing zone or text (which gives the unit of the zone's
  /// lengths), `zoneStyle` the style of the content of the zone.
  private tabGap(p: ZoneParameters, parentStyle: JSeshStyle, zoneStyle: JSeshStyle): number {
    if (p.tabGap !== ZONE_UNSET) return p.tabGap * zoneLengthUnit(parentStyle);
    return zoneStyle.geometry.smallSkip;
  }

  /// Lays out the top items of a text or of a zone (the subviews of the
  /// current view) in lines or columns.
  private layoutTopItems(): void {
    const style = this.l.s;
    const v = this.l.v;
    const topItemLayout: TopItemLayout =
      this.l.orientation === "HORIZONTAL"
        ? new LineLayout(v, style, this.l.kerner())
        : new ColumnLayout(v, style, this.l.kerner());
    const runs = TextRun.layoutRuns(v, style.fonts, this.l.textMeasurer);
    const parentStyle = this.l.parentStyle;
    if (v.model instanceof ZoneContent && isTextBlock(v.model.parent) && parentStyle !== undefined) {
      topItemLayout.enableTabs(this.tabGap(v.model.parent.parameters, parentStyle, style));
    }
    // Lines are not stretched when their alignment is ignored; columns always keep their alignment.
    const layout = this.l;
    topItemLayout.enableFill(
      (zv, length) => layout.fillZone(zv, length),
      this.l.orientation !== "HORIZONTAL" || !style.options.ignoreLineAlignment,
    );
    let runIndex = 0;
    topItemLayout.startLayout();
    let i = 0;
    while (i < v.numberOfSubviews) {
      const run = runs[runIndex];
      if (run !== undefined && run.start === i) {
        // A run of text is placed as a block.
        runIndex++;
        const views = run.views(v);
        for (const rv of views) rv.resetPos();
        topItemLayout.layoutTextRun(run, views);
        i = run.end;
      } else {
        const sv = v.getSubView(i++);
        sv.resetPos();
        topItemLayout.layoutElement(sv);
      }
    }
    topItemLayout.endLayout();
    v.width = topItemLayout.documentArea.width;
    v.height = topItemLayout.documentArea.height;
    v.separators = topItemLayout.separatorPositions();
  }
}

/// Enlarges views vertically: sets the stretchable parts of sub-cadrats to
/// the height of their hbox.
class ViewVerticalEnlarger extends ModelElementAdapter {
  private height = 0;
  private view!: MDCView;

  enlarge(subView: MDCView, h: number): void {
    this.height = h;
    this.view = subView;
    subView.model.accept(this);
  }

  override visitSubCadrat(_c: SubCadrat): void {
    const basicElementsListView = this.view.firstSubView;
    let changed = false;
    for (const elementView of basicElementsListView.subviews) {
      if (elementView.yStretchable) {
        elementView.height = this.height;
        elementView.distributeFromTopToBottom();
        changed = true;
      }
    }
    if (changed) {
      basicElementsListView.fitToSubViews(false);
      this.view.fitToSubViews(false);
    }
  }

  override visitHieroglyph(_h: Hieroglyph): void {
    if (this.view.yStretchable) this.view.height = this.height;
  }
}

/// Places a view in a ligature zone, scaled down to fit it.
function placeView(z: LigatureZone, subView: MDCView): void {
  subView.scaleToFitDimensions(z.width, z.height);
  let xpos: number;
  let ypos: number;
  if (z.horizontalGravity === "START") xpos = z.x;
  else if (z.horizontalGravity === "END") xpos = z.x + z.width - subView.width;
  else xpos = z.x + (z.width - subView.width) / 2;
  if (z.verticalGravity === "TOP") ypos = z.y;
  else if (z.verticalGravity === "BOTTOM") ypos = z.y + z.height - subView.height;
  else ypos = z.y + (z.height - subView.height) / 2;
  subView.position = { x: xpos, y: ypos };
}

/// Port of `QuadratLayout`: the layout of a quadrat, which depends on its
/// context.
class QuadratLayout {
  private currentView!: MDCView;

  constructor(
    private readonly style: JSeshStyle,
    private readonly hieroglyphsDrawer: HieroglyphDrawer,
    private readonly kerner: Kerner,
    private readonly centerSigns: boolean,
    private readonly currentTextOrientation: TextOrientation,
  ) {}

  layout(currentView: MDCView, c: Cadrat): void {
    this.currentView = currentView;
    if (c.getKerningAxis() !== undefined) {
      this.layoutKerningOnly(c);
      return;
    }
    const g = this.style.geometry;
    currentView.yStretchable = true;
    currentView.xStretchable = true;
    // Quadrats get their maximal height at the top level of lines, and their
    // maximal width at the top level of columns.
    let honourMaxWidth: boolean;
    let honourMaxHeight: boolean;
    if (this.currentTextOrientation === "HORIZONTAL") {
      honourMaxHeight = true;
      honourMaxWidth = false;
    } else {
      honourMaxHeight = false;
      honourMaxWidth = true;
    }
    const embedded = c.isEmbedded();
    if (embedded) {
      honourMaxHeight = false;
      honourMaxWidth = false;
    }
    const maxWidth = g.maxCadratWidth;
    // No hbox should be too wide, except if there is only one (a "flat"
    // quadrat) or if one contains a wide sign.
    const wide = c.isWide();
    // Lines made only of kerning operators (as in p:%vkern:q) don't count.
    const lineCount = c.hBoxes.filter((b) => b.getKerningAxis() === undefined).length;
    const kerningLines = lineCount !== c.numberOfHBoxes;
    // In horizontal text, the width limit is optional. In columns, it always applies.
    const limitWidthOfHBoxes =
      this.currentTextOrientation !== "HORIZONTAL" || this.style.options.honourMaxQuadratWidthInLines;
    const limitWidth = honourMaxWidth || (limitWidthOfHBoxes && lineCount !== 1 && !wide);
    // With uniform scaling, the quadrat is built at its natural size, then scaled as a whole at
    // the end. Otherwise, each hbox is scaled to the maximal width now, and the quadrat is scaled
    // to the maximal height at the end.
    const uniform = limitWidth && this.style.options.uniformQuadratScaling;
    if (limitWidth && !uniform) {
      for (const sub of currentView.subviews) sub.scaleForMaxWidth(maxWidth);
    }
    // The width which a quadrat fills when it should be as wide as possible. In uniform mode, it
    // is the natural width if the quadrat is too wide: the final scale brings it back to maxWidth.
    const fullWidth = uniform ? Math.max(maxWidth, currentView.maximalWidthOfSubView) : maxWidth;
    if (wide) {
      // Stretched quadrats.
      const maxw = honourMaxWidth ? fullWidth : currentView.maximalWidthOfSubView;
      for (let k = 0; k < currentView.numberOfSubviews; k++) {
        if (c.getHBox(k).isWide()) currentView.getSubView(k).scaleToWidth(maxw);
      }
    } else {
      // Keep the width, but scale wide lone signs so that they fill their
      // line (for instance, a lone "n" in a column).
      let width = currentView.maximalWidthOfSubView;
      if (honourMaxWidth && !embedded && width < fullWidth) width = fullWidth;
      if (this.style.options.fitLoneSigns) this.fitLoneSignsToColumnWidth(c, width);
    }
    let uniformScale = 1;
    if (kerningLines) {
      uniformScale = this.layoutWithKerningLines(c, honourMaxWidth, honourMaxHeight, embedded, fullWidth, maxWidth, uniform);
    } else {
      // Height: the sum of the hboxes' heights, and the spaces between them.
      let h = currentView.sumOfSubViewsHeights;
      h += ((currentView.numberOfSubviews - 1) * g.smallSkip);
      if (uniform) uniformScale = this.uniformScale(currentView.maximalWidthOfSubView, h, honourMaxHeight, maxWidth);
      // In lines, a quadrat which is not high enough gets some space (if it's
      // too high, it will be scaled).
      // (With uniform scaling, this is the height before scaling.)
      const minHeight = g.maxCadratHeight / uniformScale;
      if (honourMaxHeight && h < minHeight) h = minHeight;
      currentView.height = h;
      // Width.
      let w = currentView.maximalWidthOfSubView;
      if (honourMaxWidth && !embedded && w < fullWidth) w = fullWidth;
      currentView.width = w;
      if (currentView.numberOfSubviews > 1) {
        currentView.distributeFromTopToBottom();
      } else if (this.centerSigns) {
        currentView.centerSubViewsVertically();
      } else {
        currentView.stickSubViewsTo("BOTTOM");
      }
      this.layoutLines(c, w);
    }
    if (uniform) {
      if (uniformScale < 1) currentView.reScale(uniformScale);
    } else {
      const h = currentView.height;
      if (honourMaxHeight && h > g.maxCadratHeight) currentView.reScale(g.maxCadratHeight / h);
    }
  }

  /// The scale which brings a quadrat as a whole within the maximal width, and within the maximal
  /// height if it applies (at most 1).
  private uniformScale(width: number, height: number, honourMaxHeight: boolean, maxWidth: number): number {
    let scale = 1;
    if (width > maxWidth) scale = maxWidth / width;
    const maxHeight = this.style.geometry.maxCadratHeight;
    if (honourMaxHeight && height > maxHeight) scale = Math.min(scale, maxHeight / height);
    return scale;
  }

  /// Places the elements of each line of the quadrat, once its width is known (this makes the
  /// quadrat square).
  private layoutLines(c: Cadrat, w: number): void {
    const currentView = this.currentView;
    for (let k = 0; k < currentView.numberOfSubviews; k++) {
      const sub = currentView.getSubView(k);
      if (sub.width < w) sub.width = w;
      if (c.getHBox(k).containsKerning()) {
        // Kerned elements are moved together; vertical positions are already set.
        const packer = this.packer("HORIZONTAL");
        const blocks = packer.blocks(sub);
        if (blocks.length > 1) {
          packer.distribute(sub, blocks, sub.internalWidth);
        } else if (blocks.length > 0) {
          const block = blocks[0]!;
          packer.moveBlockTo(sub, block, (sub.internalWidth - packer.blockLength(sub, block)) / 2);
        }
      } else if (sub.numberOfSubviews === 1) {
        sub.centerSubViewHorizontally();
      } else {
        sub.distributeHorizontally();
        // Align the bottom lines of the elements.
        sub.stickSubViewsTo("BOTTOM");
      }
    }
  }

  /// Lays out a quadrat with lines made only of kerning operators, as in `p:%vkern:q`.
  ///
  /// Such lines take no room. A `%vkern` line kerns the lines around it, which then move
  /// together; they are only known once the content of the lines is placed.
  ///
  /// `fullWidth` is the width a quadrat fills when it should be as wide as possible, `maxWidth` its
  /// maximal width. Returns the scale the caller should apply to the whole quadrat if `uniform`
  /// (1 otherwise).
  private layoutWithKerningLines(
    c: Cadrat,
    honourMaxWidth: boolean,
    honourMaxHeight: boolean,
    embedded: boolean,
    fullWidth: number,
    maxWidth: number,
    uniform: boolean,
  ): number {
    const currentView = this.currentView;
    const g = this.style.geometry;
    const naturalWidth = currentView.maximalWidthOfSubView;
    let w = naturalWidth;
    if (honourMaxWidth && !embedded && w < fullWidth) w = fullWidth;
    currentView.width = w;
    this.layoutLines(c, w);

    for (const sub of currentView.subviews) sub.position.x = 0;
    const packer = this.packer("VERTICAL");
    let h = packer.pack(currentView);
    const scale = uniform ? this.uniformScale(naturalWidth, h, honourMaxHeight, maxWidth) : 1;
    const minHeight = g.maxCadratHeight / scale;
    if (honourMaxHeight && h < minHeight) h = minHeight;
    currentView.height = h;

    const blocks = packer.blocks(currentView);
    if (blocks.length > 1) {
      packer.distribute(currentView, blocks, currentView.internalHeight);
    } else if (blocks.length > 0) {
      const block = blocks[0]!;
      const free = currentView.internalHeight - packer.blockLength(currentView, block);
      packer.moveBlockTo(currentView, block, this.centerSigns ? free / 2 : free);
    }
    return scale;
  }

  /// Lays out a quadrat made only of kerning operators, as in `p-%hkern-q`.
  ///
  /// It takes no room along the text, but at the top level it gets the size of a quadrat across
  /// it, so that kerning marks can be drawn in the middle of the line.
  private layoutKerningOnly(c: Cadrat): void {
    const g = this.style.geometry;
    let w = 0;
    let h = 0;
    if (!c.isEmbedded()) {
      if (this.currentTextOrientation === "HORIZONTAL") h = g.maxCadratHeight;
      else w = g.maxCadratWidth;
    }
    const currentView = this.currentView;
    currentView.width = w;
    currentView.height = h;
    for (const sub of currentView.subviews) sub.position = { x: (w / 2), y: (h / 2) };
  }

  private packer(axis: KerningAxis): KerningPacker {
    return new KerningPacker(this.kerner, axis, this.style.geometry.smallSkip);
  }

  private fitLoneSignsToColumnWidth(c: Cadrat, width: number): void {
    const g = this.style.geometry;
    const currentView = this.currentView;
    for (let k = 0; k < currentView.numberOfSubviews; k++) {
      if (currentView.getSubView(k).numberOfSubviews !== 1) continue;
      const elt = c.getHBox(k).children[0] as HorizontalListElement;
      if (!elt.containsOnlyOneSign()) continue;
      const hiero = elt.getLoneSign();
      const subSubView = currentView.getSubView(k).getSubView(0);
      // A lone, unscaled, low broad sign: enlarge it, and its hbox.
      const heightOfA1 = this.hieroglyphsDrawer.getHeightOfA1();
      if (
        hiero.relativeSize === 100 &&
        subSubView.internalWidth >= g.largeSignSizeRatio * heightOfA1 &&
        subSubView.internalHeight <= g.smallSignSizeRatio * heightOfA1
      ) {
        subSubView.reScale(width / subSubView.width);
        currentView.getSubView(k).fitToSubViews(true);
      }
    }
  }
}

/// Port of `LineAccumulator`: a line or a column being built. It keeps track of its
/// size and views, and of the point where the next view goes.
/// A dynamic tab (`%tab`) of a line: the cell before it ends before the unit `unitIndex`.
interface TabMark {
  /// The index of the first unit after the tab.
  unitIndex: number;
  /// The tab stop index.
  index: number;
  /// The alignment of the cell before the tab.
  alignment: LineAlignment;
  /// The (empty) view of the tab.
  view: MDCView;
}

/// The end tab of the last cell of a line, which has none.
const LAST_CELL = -1;

/// A tab cell: the units between two tabs (or between the start of the line and the first tab,
/// or between the last tab and the end of the line).
interface TabCell {
  /// The index of the tab stop where the cell starts.
  startTab: number;
  /// The index of the tab stop where the cell ends, or [LAST_CELL].
  endTab: number;
  /// The alignment of the cell (meaningless for the last cell: it takes the alignment of the line).
  alignment: LineAlignment;
  units: MDCView[][];
}

class LineAccumulator {
  readonly currentPoint: Point = { x: 0, y: 0 };
  /// The dynamic tabs of the line, in order.
  private readonly tabMarks: TabMark[] = [];
  private readonly zoneArea: Rect;
  private readonly views: MDCView[] = [];
  /// The views, grouped in units moved as a whole by justification (a run
  /// of text is one unit).
  private readonly units: MDCView[][] = [];
  /// The view of the line break which ends a column, if any: it gives the column a minimal
  /// size, but is not part of its visible content.
  private columnEnd: MDCView | undefined;

  constructor(minWidth: number, minHeight: number) {
    this.zoneArea = new Rect(0, 0, minWidth, minHeight);
  }

  add(view: MDCView): void {
    view.position = { x: this.currentPoint.x + view.deltaBaseX, y: this.currentPoint.y + view.deltaBaseY };
    this.zoneArea.add(new Rect(view.position.x, view.position.y, view.width, view.height));
    this.views.push(view);
    this.units.push([view]);
  }

  /// Adds the view of the line break which ends a column. It is placed as in [add], but the
  /// alignment of the column ignores it (it is moved with the column, as the line break of a
  /// line, which has no width).
  addColumnEnd(view: MDCView): void {
    view.position = { x: this.currentPoint.x + view.deltaBaseX, y: this.currentPoint.y + view.deltaBaseY };
    this.zoneArea.add(new Rect(view.position.x, view.position.y, view.width, view.height));
    this.views.push(view);
    this.columnEnd = view;
  }

  get lastView(): MDCView | undefined {
    return this.views[this.views.length - 1];
  }

  /// Adds a view kerned with the previous one: they will be moved together when the zone is
  /// justified. The view is placed as in [add].
  addKerned(view: MDCView): void {
    const last = this.units[this.units.length - 1];
    if (last === undefined) {
      this.add(view);
      return;
    }
    view.position = { x: this.currentPoint.x + view.deltaBaseX, y: this.currentPoint.y + view.deltaBaseY };
    this.zoneArea.add(new Rect(view.position.x, view.position.y, view.width, view.height));
    this.views.push(view);
    last.push(view);
  }

  /// Adds a run of views which must stay together; `xOffsets` are their
  /// positions relative to the current point.
  addRun(runViews: MDCView[], xOffsets: number[]): void {
    runViews.forEach((view, k) => {
      view.position = {
        x: this.currentPoint.x + xOffsets[k]! + view.deltaBaseX,
        y: this.currentPoint.y + view.deltaBaseY,
      };
      this.zoneArea.add(new Rect(view.position.x, view.position.y, view.width, view.height));
      this.views.push(view);
    });
    this.units.push([...runViews]);
  }

  /// Adds a dynamic tab (`%tab`): it ends the current tab cell.
  ///
  /// The view of the tab is placed at the current point, but doesn't count in the size of the
  /// line; [placeTabViews] moves it to its tab stop. An index which is not greater than the
  /// previous one is replaced by the previous one plus one.
  addTab(view: MDCView, requestedIndex: number, alignment: LineAlignment): number {
    const previous = this.tabMarks.length === 0 ? 0 : this.tabMarks[this.tabMarks.length - 1]!.index;
    const index = Tab.resolveIndex(requestedIndex, previous);
    if (requestedIndex > 0 && requestedIndex <= previous) {
      console.warn(`%tab[n=${requestedIndex}] after tab stop ${previous} in the same line: using ${index}`);
    }
    view.position = { x: this.currentPoint.x + view.deltaBaseX, y: this.currentPoint.y + view.deltaBaseY };
    this.views.push(view);
    this.tabMarks.push({ unitIndex: this.units.length, index, alignment, view });
    return index;
  }

  /// True if the line contains dynamic tabs.
  hasTabs(): boolean {
    return this.tabMarks.length > 0;
  }

  /// The tab cells of the line, in order; the last one is the cell after the last tab (possibly
  /// empty).
  tabCells(): TabCell[] {
    const cells: TabCell[] = [];
    let startTab = 0;
    let from = 0;
    for (const m of this.tabMarks) {
      cells.push({ startTab, endTab: m.index, alignment: m.alignment, units: this.units.slice(from, m.unitIndex) });
      startTab = m.index;
      from = m.unitIndex;
    }
    cells.push({ startTab, endTab: LAST_CELL, alignment: "START", units: this.units.slice(from) });
    return cells;
  }

  /// Moves the views of the tabs to their tab stops. `origin` is the start of the line (or the
  /// top of the column), `tabPositions` the position of each tab stop from the origin.
  placeTabViews(origin: number, tabPositions: number[], vertical: boolean): void {
    for (const m of this.tabMarks) {
      if (vertical) m.view.position.y = origin + tabPositions[m.index]!;
      else m.view.position.x = origin + tabPositions[m.index]!;
    }
  }

  /// The area the zone would have if it included `view` at the current point.
  computeNewSizeWith(view: MDCView): Rect {
    const area = this.zoneArea.clone();
    area.add(new Rect(this.currentPoint.x + view.deltaBaseX, this.currentPoint.y + view.deltaBaseY, view.width, view.height));
    return area;
  }

  get width(): number {
    return this.zoneArea.width;
  }

  get height(): number {
    return this.zoneArea.height;
  }

  isEmpty(): boolean {
    return this.zoneArea.isEmpty();
  }

  get minX(): number {
    return this.zoneArea.minX;
  }

  get minY(): number {
    return this.zoneArea.minY;
  }

  get maxX(): number {
    return this.zoneArea.maxX;
  }

  moveCurrentPoint(dx: number, dy: number): void {
    this.currentPoint.x += dx;
    this.currentPoint.y += dy;
  }

  translateBy(p: Point): void {
    for (const v of this.views) {
      v.position.x += p.x;
      v.position.y += p.y;
    }
  }

  /// Places the content of the line in the width given to it, as an alignment requires. The
  /// line is supposed to be at the start (its first view at `startMargin`).
  alignTo(alignment: LineAlignment, startMargin: number, width: number): void {
    this.alignAlong(false, alignment, startMargin, width);
  }

  /// Places the content of a column in the height given to it, as an alignment requires
  /// (`START` is the top). The column is supposed to be at the top (its first view at
  /// `topMargin`).
  alignVerticallyTo(alignment: LineAlignment, topMargin: number, height: number): void {
    this.alignAlong(true, alignment, topMargin, height);
  }

  private alignAlong(vertical: boolean, alignment: LineAlignment, start: number, length: number): void {
    switch (alignment) {
      case "START":
        break;
      case "END": {
        const extent = this.visibleExtent(vertical);
        if (extent) this.shift(vertical, start + length - extent[1]);
        break;
      }
      case "CENTER":
        this.centerIn(vertical, start, length);
        break;
      case "JUSTIFY":
        this.justifyTo(vertical, start, length);
        break;
    }
  }

  /// Justifies the line to `width` (after `startMargin`), by distributing the free space between
  /// its units. The line stays as it is if it has only one unit (there is nothing to distribute),
  /// or if it is already wider than `width`.
  justifyWidthTo(startMargin: number, width: number): void {
    this.justifyTo(false, startMargin, width);
  }

  private justifyTo(vertical: boolean, start: number, length: number): void {
    justifyUnits(this.units, vertical, start, length);
  }

  /// The first and last coordinate, along an axis, of the non-empty views, or null if there are
  /// none.
  private visibleExtent(vertical: boolean): [number, number] | null {
    let currentStart = Infinity;
    let currentEnd = -Infinity;
    for (const v of this.views) {
      const l = v === this.columnEnd ? 0 : viewLength(v, vertical);
      if (l > 0) {
        currentStart = Math.min(currentStart, coordinate(v, vertical));
        currentEnd = Math.max(currentEnd, coordinate(v, vertical) + l);
      }
    }
    return currentStart > currentEnd ? null : [currentStart, currentEnd];
  }

  /// The views of the line, in the order they were added.
  getViews(): readonly MDCView[] {
    return this.views;
  }

  /// The width of the visible content of the line.
  get visibleWidth(): number {
    const extent = this.visibleExtent(false);
    return extent ? extent[1] - extent[0] : 0;
  }

  /// The visible area of the line: the x extent of its non-empty views, and the given vertical
  /// extent; null if it has no non-empty views.
  visibleBounds(minY: number, height: number): Rect | null {
    const extent = this.visibleExtent(false);
    return extent ? new Rect(extent[0], minY, extent[1] - extent[0], height) : null;
  }

  /// The visible area of a column: the y extent of its non-empty views, and the given
  /// horizontal extent; null if it has no non-empty views.
  visibleVerticalBounds(minX: number, width: number): Rect | null {
    const extent = this.visibleExtent(true);
    return extent ? new Rect(minX, extent[0], width, extent[1] - extent[0]) : null;
  }

  private shift(vertical: boolean, delta: number): void {
    this.translateBy(vertical ? { x: 0, y: delta } : { x: delta, y: 0 });
  }

  private centerIn(vertical: boolean, start: number, length: number): void {
    const extent = this.visibleExtent(vertical);
    if (!extent) return;
    const centerMargin = start + (length - (extent[1] - extent[0])) / 2;
    this.shift(vertical, centerMargin - extent[0]);
  }
}

function coordinate(v: MDCView, vertical: boolean): number {
  return vertical ? v.position.y : v.position.x;
}

function viewLength(v: MDCView, vertical: boolean): number {
  return vertical ? v.height : v.width;
}

function unitMin(unit: MDCView[], vertical: boolean): number {
  return Math.min(...unit.map((v) => coordinate(v, vertical)));
}

function unitLength(unit: MDCView[], vertical: boolean): number {
  if (unit.length === 1) return viewLength(unit[0]!, vertical);
  return Math.max(...unit.map((v) => coordinate(v, vertical) + viewLength(v, vertical))) - unitMin(unit, vertical);
}

/// Justifies some units: distributes the free space of `length` between the non-empty ones.
function justifyUnits(units: MDCView[][], vertical: boolean, start: number, length: number): void {
  let minimalLength = 0;
  const nonEmptyUnits: MDCView[][] = [];
  for (const unit of units) {
    const l = unitLength(unit, vertical);
    minimalLength += l;
    if (l !== 0) nonEmptyUnits.push(unit);
  }
  const space = length - minimalLength;
  if (nonEmptyUnits.length > 1 && space > 0) {
    const skip = space / (nonEmptyUnits.length - 1);
    let pos = start;
    for (const unit of nonEmptyUnits) {
      moveUnitTo(unit, pos, vertical);
      pos += unitLength(unit, vertical) + skip;
    }
  }
}

/// The first and last coordinate, along an axis, of the non-empty views of some units, or null
/// if there are none.
function unitsExtent(units: MDCView[][], vertical: boolean): [number, number] | null {
  let currentStart = Infinity;
  let currentEnd = -Infinity;
  for (const unit of units) {
    for (const v of unit) {
      const l = viewLength(v, vertical);
      if (l > 0) {
        currentStart = Math.min(currentStart, coordinate(v, vertical));
        currentEnd = Math.max(currentEnd, coordinate(v, vertical) + l);
      }
    }
  }
  return currentStart > currentEnd ? null : [currentStart, currentEnd];
}

/// The length, along an axis, of the visible content of some units.
function unitsLength(units: MDCView[][], vertical: boolean): number {
  const extent = unitsExtent(units, vertical);
  return extent === null ? 0 : extent[1] - extent[0];
}

/// Places some units (a tab cell) in an interval, as an alignment requires. The units keep their
/// relative positions, except for `JUSTIFY`, which spreads the free space between them.
function placeUnits(units: MDCView[][], alignment: LineAlignment, start: number, length: number, vertical: boolean): void {
  const extent = unitsExtent(units, vertical);
  if (extent === null) return;
  const size = extent[1] - extent[0];
  let target = start;
  if (alignment === "END") target = start + length - size;
  else if (alignment === "CENTER") target = start + (length - size) / 2;
  const delta = target - extent[0];
  for (const unit of units) {
    for (const v of unit) {
      if (vertical) v.position.y += delta;
      else v.position.x += delta;
    }
  }
  if (alignment === "JUSTIFY") justifyUnits(units, vertical, start, length);
}

/// A line (or column) with tabs, for [TabLayout].
interface TabbedLine {
  /// The line, already at its final place.
  line: LineAccumulator;
  /// The coordinate where the line starts (tab stop 0).
  origin: number;
  /// The alignment of the cell after the last tab (the alignment of the line).
  lastCellAlignment: LineAlignment;
}

/// Port of `TabLayout`: places the tab cells of the lines (or columns) of a zone on their tab
/// stops (see [Tab]). Shared by [LineLayout] and [ColumnLayout], which call it at the end of the
/// layout, once all lines are placed, and before the alignment of the other lines.
///
/// 1. the stops are computed from the natural size of the cells: a cell which ends at stop *i*
///    pushes it to its start, plus its size, plus the tab gap. A stop is never before the
///    previous one. An empty cell doesn't push anything.
/// 2. each cell is moved, as a block, to its interval: from its start stop to its end stop minus
///    the gap; for the last cell of a line, from its start stop to the end of the table. The
///    running annotations which fill (`%haplography[size=fill]`) then take the rest of the
///    interval ([FillLayout.fillCell]).
///
/// Positions are along the x axis for lines, the y axis for columns, and are always computed from
/// the start of the line.
class TabLayout {
  /// `vertical` is true for columns; `gap` is the minimal space between a cell and the next tab
  /// stop.
  constructor(
    private readonly vertical: boolean,
    private readonly gap: number,
    /// Makes the running annotations which fill take the rest of their cell, if given.
    private readonly fill?: FillLayout,
  ) {}

  /// Computes the tab stops of the lines and places their cells.
  ///
  /// The last cell of each line is aligned in the interval which ends at the end of the table:
  /// `availableLength` (the length imposed by the parent) if it is positive, else the longest of
  /// the tabbed lines and of `untabbedLength` (the length of the longest line without tabs).
  apply(lines: TabbedLine[], availableLength: number, untabbedLength: number): number[] {
    const cells = lines.map((l) => l.line.tabCells());
    let maxIndex = 0;
    for (const lineCells of cells) for (const c of lineCells) maxIndex = Math.max(maxIndex, c.endTab);
    const tabPos = this.tabPositions(cells, maxIndex);
    let end = availableLength > 0 ? availableLength : untabbedLength;
    if (availableLength <= 0) {
      for (const lineCells of cells) {
        const last = lineCells[lineCells.length - 1]!;
        end = Math.max(end, tabPos[last.startTab]! + this.size(last));
      }
    }
    lines.forEach((l, i) => {
      for (const c of cells[i]!) {
        const start = tabPos[c.startTab]!;
        const isLast = c.endTab === LAST_CELL;
        const cellEnd = isLast ? end : tabPos[c.endTab]! - this.gap;
        const length = Math.max(cellEnd - start, this.size(c));
        const alignment = isLast ? l.lastCellAlignment : c.alignment;
        // A cell with an annotation which fills is full: no alignment needed.
        if (this.fill === undefined || !this.fill.fillCell(c.units, l.origin + start, length)) {
          placeUnits(c.units, alignment, l.origin + start, length, this.vertical);
        }
      }
      l.line.placeTabViews(l.origin, tabPos, this.vertical);
    });
    return tabPos;
  }

  /// The position of each tab stop, from 0 to `maxIndex`.
  private tabPositions(cells: TabCell[][], maxIndex: number): number[] {
    const endingAt: TabCell[][] = [];
    for (let i = 0; i <= maxIndex; i++) endingAt.push([]);
    for (const lineCells of cells) {
      for (const c of lineCells) if (c.endTab !== LAST_CELL) endingAt[c.endTab]!.push(c);
    }
    const tabPos: number[] = new Array<number>(maxIndex + 1).fill(0);
    for (let i = 1; i <= maxIndex; i++) {
      let pos = tabPos[i - 1]!;
      for (const c of endingAt[i]!) {
        const size = this.size(c);
        if (size > 0) pos = Math.max(pos, tabPos[c.startTab]! + size + this.gap);
      }
      tabPos[i] = pos;
    }
    return tabPos;
  }

  private size(c: TabCell): number {
    return unitsLength(c.units, this.vertical);
  }
}

/// Moves a unit rigidly so that its start (left or top) is at `pos`.
function moveUnitTo(unit: MDCView[], pos: number, vertical: boolean): void {
  const delta = pos - unitMin(unit, vertical);
  for (const v of unit) {
    if (vertical) v.position.y += delta;
    else v.position.x += delta;
  }
}

/// Port of `ZoneFiller`: lays out again a zone which fills its line at the length its parent
/// gives it (its outer length along the lines of the parent, frame included). A length which is
/// not larger than its natural length gives it back its natural size.
type ZoneFiller = (zoneView: MDCView, length: number) => void;

/// Lengths closer than this (in layout units) are the same.
const FILL_EPSILON = 1e-2;

/// Port of `FillLayout`: stretches the zones which fill their line (`%zone[fill=yes]`) in the
/// lines (or columns) of a text or a zone. Shared by [LineLayout] and [ColumnLayout].
///
/// The running annotations with `size=fill` (see [RunningAnnotation]) are filling views too: they
/// are simply made longer, as they have no content to lay out again. Unlike zones, they are also
/// stretched in the lines with tabs: [fillCell] makes them fill their tab cell.
///
/// 1. Before a view is placed, [prepare] gives a fill zone its natural length: a zone stretched
///    by a previous layout of the same views must not change where the lines are wrapped.
/// 2. At the end of the layout, before the alignment of the lines, [fillLine] shares the free
///    length of a line equally between its fill zones, and moves the views which follow them.
///    The line is then full, so its alignment has nothing left to do.
/// 3. [finish] gives back their natural size to the zones which had been stretched by a previous
///    layout, and were not stretched this time.
///
/// Along the lines of the parent: x for lines, y for columns.
/// Stretches a quadrat made of a cartouche, laid out at its natural size, to a given length along
/// the lines (its width in lines, its height in columns). The other dimension, and the scale of the
/// signs, are not changed. Port of `Layout.stretchCartouche`.
///
/// The extra length goes through the quadrat, its box and the cartouche, each in the coordinates
/// of its parent (each may be scaled), and the content of the cartouche is spread over it: the
/// first item stays at the start, the last one goes to the end, and the others are evenly spaced.
/// A lone item is centred.
function stretchCartouche(quadratView: MDCView, length: number, horizontal: boolean): void {
  const lengthOf = (v: MDCView): number => (horizontal ? v.width : v.height);
  let extra = length - lengthOf(quadratView);
  if (extra <= 0) return;
  // quadrat, box, cartouche, and the content of the cartouche.
  let view = quadratView;
  for (let depth = 0; depth < 4; depth++) {
    if (horizontal) view.width = view.width + extra;
    else view.height = view.height + extra;
    // In the coordinates of the subviews.
    extra /= horizontal ? view.xScale : view.yScale;
    if (depth < 3) {
      if (view.numberOfSubviews === 0) return;
      view = view.firstSubView;
    }
  }
  const items = view.subviews.filter((s) => lengthOf(s) > 0);
  items.forEach((item, i) => {
    const shift = items.length === 1 ? extra / 2 : (extra * i) / (items.length - 1);
    if (horizontal) item.position = { x: item.position.x + shift, y: item.position.y };
    else item.position = { x: item.position.x, y: item.position.y + shift };
  });
}

class FillLayout {
  /// The zones placed at their natural length by [prepare], with the length at which their
  /// content is laid out.
  private readonly laidOutLengths = new Map<MDCView, number>();

  constructor(
    private readonly vertical: boolean,
    private readonly filler: ZoneFiller,
    /// Are the zones stretched? When the alignment of the lines is ignored, they are not, but the
    /// zones stretched by a previous layout must still get their natural size back.
    readonly stretches: boolean,
  ) {}

  /// Is the view a running annotation which fills (`size=fill`)?
  private static isFillingAnnotation(view: MDCView): boolean {
    return view.isFilling && view.model instanceof RunningAnnotation;
  }

  /// Is the view a cartouche which fills (`<-ra->[fill]`)? It is a quadrat, laid out again when it
  /// is stretched, like a zone.
  private static isFillingCartouche(view: MDCView): boolean {
    return view.isFilling && Layout.fillingCartouche(view.model) !== undefined;
  }

  /// Is the view stretched to fill its tab cell?
  private static fillsCell(view: MDCView): boolean {
    return FillLayout.isFillingAnnotation(view) || FillLayout.isFillingCartouche(view);
  }

  /// Gives a filling view a new length: a zone or a cartouche is laid out again, an annotation is
  /// simply made longer.
  private resize(view: MDCView, length: number): void {
    if (view.model instanceof Zone || FillLayout.isFillingCartouche(view)) this.filler(view, length);
    else this.setLength(view, length);
  }

  /// How far the end of the filling views goes beyond the visible content of the line. A zone is
  /// visible, so this is never positive for it. An annotation has no length before it is
  /// stretched, so it is invisible, and the space before it (a gap) has to be taken from what it
  /// can fill.
  private overhang(line: LineAccumulator): number {
    const bounds = this.vertical ? line.visibleVerticalBounds(0, 0) : line.visibleBounds(0, 0);
    if (bounds === null) return 0;
    const visibleEnd = this.vertical ? bounds.maxY : bounds.maxX;
    let overhang = 0;
    for (const view of line.getViews()) {
      if (FillLayout.isFillingAnnotation(view)) {
        const start = this.vertical ? view.position.y : view.position.x;
        overhang = Math.max(overhang, start + view.naturalLength - visibleEnd);
      }
    }
    return overhang;
  }

  /// Makes the running annotations which fill (`size=fill`) take the rest of a tab cell, and
  /// moves the views which follow them. The cell is first moved to its start; the free length is
  /// then what is left up to its end, shared equally between the annotations. Zones which fill
  /// are left alone (they are ignored in the lines with tabs).
  ///
  /// `units` are the units of the cell, as the line accumulator holds them; `start` is where the
  /// cell starts, in the coordinates of the line; `length` the length of the cell. Returns true
  /// if the cell has an annotation which fills (so that it has been placed, and needs no
  /// alignment).
  fillCell(units: MDCView[][], start: number, length: number): boolean {
    if (!this.stretches) return false;
    const views = units.flat();
    const filling = views.filter((v) => FillLayout.fillsCell(v));
    if (filling.length === 0) return false;
    let first = Infinity;
    for (const view of views) first = Math.min(first, this.coordinate(view));
    for (const view of views) this.move(view, start - first);
    let end = -Infinity;
    for (const view of views) end = Math.max(end, this.coordinate(view) + this.length(view));
    const share = Math.max(0, start + length - end) / filling.length;
    let growth = 0;
    for (const view of views) {
      if (growth !== 0) this.move(view, growth);
      if (filling.includes(view)) {
        const laidOut = this.laidOutLengths.get(view);
        this.laidOutLengths.delete(view);
        const target = view.naturalLength + (share > FILL_EPSILON ? share : 0);
        if (FillLayout.isFillingCartouche(view)) {
          // Its content has to be laid out again, unless nothing has changed.
          if (laidOut !== undefined || target > view.naturalLength) this.resize(view, target);
        } else {
          this.setLength(view, target);
        }
        growth += target - view.naturalLength;
      }
    }
    return true;
  }

  /// Gives a fill zone its natural length before it is placed in its line.
  prepare(view: MDCView): void {
    if (!view.isFilling) return;
    const current = this.length(view);
    if (Math.abs(current - view.naturalLength) > FILL_EPSILON) {
      this.laidOutLengths.set(view, current);
      this.setLength(view, view.naturalLength);
    }
  }

  /// Shares the free length of a placed line (`free`: the length of the parent's line minus the
  /// visible length of this one) between its fill zones. Returns true if the line has changed.
  fillLine(line: LineAccumulator, free: number): boolean {
    const views = line.getViews();
    const count = views.filter((v) => v.isFilling).length;
    if (count === 0) return false;
    const share = Math.max(0, free - this.overhang(line)) / count;
    let growth = 0;
    let changed = false;
    for (const view of views) {
      if (growth !== 0) this.move(view, growth);
      if (!view.isFilling) continue;
      const natural = view.naturalLength;
      const target = share > FILL_EPSILON ? natural + share : natural;
      const laidOut = this.laidOutLengths.get(view);
      this.laidOutLengths.delete(view);
      if (laidOut !== undefined && Math.abs(laidOut - target) <= FILL_EPSILON) {
        // Already laid out at this length.
        this.setLength(view, laidOut);
      } else if (laidOut !== undefined || target > natural) {
        this.resize(view, target);
      }
      const viewGrowth = this.length(view) - natural;
      changed ||= viewGrowth !== 0;
      growth += viewGrowth;
    }
    return changed;
  }

  /// Gives back their natural size to the zones placed at their natural length by [prepare] and
  /// not stretched since.
  finish(): void {
    for (const view of this.laidOutLengths.keys()) this.resize(view, view.naturalLength);
    this.laidOutLengths.clear();
  }

  private length(v: MDCView): number {
    return this.vertical ? v.height : v.width;
  }

  private coordinate(v: MDCView): number {
    return this.vertical ? v.position.y : v.position.x;
  }

  private setLength(v: MDCView, length: number): void {
    if (this.vertical) v.height = length;
    else v.width = length;
  }

  private move(v: MDCView, delta: number): void {
    if (this.vertical) v.position.y += delta;
    else v.position.x += delta;
  }
}

/// Port of `TopItemLayout`: places the top items of the text.
interface TopItemLayout {
  startLayout(): void;
  /// Lays out the dynamic tabs (`%tab`) of the text, with this minimal space between a tab cell
  /// and the next tab stop. They are only laid out in zones; elsewhere, they are ignored.
  enableTabs(gap: number): void;
  /// Stretches the zones which fill their line (`%zone[fill=yes]`): `filler` lays out a zone again
  /// at the length it is given; with `stretch` false, the zones keep their natural size (when the
  /// alignment of the lines is ignored).
  enableFill(filler: ZoneFiller, stretch: boolean): void;
  layoutElement(subView: MDCView): void;
  layoutTextRun(run: TextRun, views: MDCView[]): void;
  endLayout(): void;
  readonly documentArea: Rect;
  /// The middle of the gap between each line (or column) and the next one,
  /// after layout (y for lines, x for columns). Used to draw separator rules.
  separatorPositions(): number[];
}

/// The middle of the gap between each extent (start, end) and the next one.
function separatorsBetween(extents: [number, number][]): number[] {
  const result: number[] = [];
  for (let i = 0; i + 1 < extents.length; i++) result.push((extents[i]![1] + extents[i + 1]![0]) / 2);
  return result;
}

/// The kerning state of [LineLayout] and [ColumnLayout], which handle top-level kerning the same
/// way, each along its own axis.
class TopLevelKerning {
  /// The elements of the current kerned group (since the last element which was not kerned).
  private readonly kernedGroup: MDCView[] = [];
  /// Is there a kerning operator of the layout's axis after the current kerned group?
  private pendingKerning = false;
  /// The kerning operators met since the last element; they are moved to the middle of the gap.
  private readonly kerningViews: MDCView[] = [];

  constructor(
    private readonly kerner: Kerner,
    private readonly axis: KerningAxis,
    private readonly skip: number,
  ) {}

  /// Is the next element to be kerned with the previous ones?
  get isPending(): boolean {
    return this.pendingKerning;
  }

  reset(): void {
    this.kernedGroup.length = 0;
    this.pendingKerning = false;
    this.kerningViews.length = 0;
  }

  /// Adds `subView` to the zone, kerned with the previous elements if needed. Returns false if
  /// it is a kerning operator, which takes no room (and is only placed later).
  add(zone: LineAccumulator, subView: MDCView): boolean {
    const kerning = kerningOf(subView);
    const horizontal = this.axis === "HORIZONTAL";
    if (kerning !== undefined) {
      this.pendingKerning ||= this.kernedGroup.length > 0 && kerning === this.axis;
      // In the unit of the previous element, so that justification keeps kerned elements together.
      zone.addKerned(subView);
      this.kerningViews.push(subView);
      return false;
    }
    if (this.pendingKerning) {
      // Place the view where it would go, and move it back.
      subView.position = { x: zone.currentPoint.x + subView.deltaBaseX, y: zone.currentPoint.y + subView.deltaBaseY };
      const shift = this.kerner.shift(this.kernedGroup, subView, this.axis, this.skip);
      if (horizontal) zone.moveCurrentPoint(-shift, 0);
      else zone.moveCurrentPoint(0, -shift);
      zone.addKerned(subView);
    } else {
      zone.add(subView);
    }
    const last = this.kernedGroup[this.kernedGroup.length - 1];
    if (last !== undefined) {
      if (horizontal) {
        const middle = (last.position.x + last.width + subView.position.x) / 2;
        for (const k of this.kerningViews) k.position.x = middle - k.width / 2;
      } else {
        const middle = (last.position.y + last.height + subView.position.y) / 2;
        for (const k of this.kerningViews) k.position.y = middle - k.height / 2;
      }
    }
    this.kerningViews.length = 0;
    if (!this.pendingKerning) this.kernedGroup.length = 0;
    this.pendingKerning = false;
    this.kernedGroup.push(subView);
    return true;
  }
}

/// Port of `LineLayout`: text in lines.
/// A line placed in the document: its views, and its vertical extent in document coordinates.
interface PlacedLine {
  line: LineAccumulator;
  top: number;
  height: number;
}

/// A margin note of a line (see [MarginNotePlacer]).
interface MarginNoteEntry {
  view: MDCView;
  /// The view it is anchored on, or undefined for the start of the line.
  anchor: MDCView | undefined;
  afterAnchor: boolean;
  /// Its position across the line.
  across: number;
  /// Its position along the line, if it has no anchor.
  lineStart: number;
}

/// Port of `MarginNotePlacer`: places the margin notes of the lines or columns of a text, which
/// take no room in them. *Along* is the axis of the lines, *across* the other one.
class MarginNotePlacer {
  private readonly pending: MDCView[] = [];
  private line: MarginNoteEntry[] = [];
  private readonly placed: MarginNoteEntry[] = [];
  private lastLineEnd = 0;
  private marginNoteEnd = 0;

  constructor(
    private readonly vertical: boolean,
    private readonly unit: number,
  ) {}

  add(view: MDCView): void {
    this.pending.push(view);
  }

  get hasPending(): boolean {
    return this.pending.length > 0;
  }

  anchor(anchor: MDCView | undefined, after = false): void {
    for (const view of this.pending) {
      this.line.push({ view, anchor, afterAnchor: after && anchor !== undefined, across: 0, lineStart: 0 });
    }
    this.pending.length = 0;
  }

  /// Places the margin notes of the current line across it, stacking those which would overlap,
  /// and returns the room they need before and after the line.
  arrange(start: number, end: number): { before: number; after: number } {
    let before = 0;
    let after = 0;
    const done: MarginNoteEntry[] = [];
    for (const e of this.line) {
      const p = parametersOf(e.view);
      const first = p.position === "start";
      const sep = p.sep * this.unit;
      const size = this.acrossSize(e.view);
      const along = this.along(e, 0);
      let edge = first ? start : end;
      for (const other of done) {
        if (parametersOf(other.view).position !== p.position) continue;
        const otherAlong = this.along(other, 0);
        if (along < otherAlong + this.length(other.view) && otherAlong < along + this.length(e.view)) {
          edge = first ? Math.min(edge, other.across) : Math.max(edge, other.across + this.acrossSize(other.view));
        }
      }
      if (first) {
        e.across = edge - sep - size;
        before = Math.max(before, start - e.across);
      } else {
        e.across = edge + sep;
        after = Math.max(after, e.across + size - end);
      }
      done.push(e);
    }
    return { before, after };
  }

  /// Where the current line must start, across the lines.
  lineStart(start: number, before: number, pageStart: number): number {
    let result = Math.max(start, this.marginNoteEnd);
    if (before > 0) result = Math.max(result, Math.max(this.lastLineEnd, this.marginNoteEnd, pageStart) + before);
    return result;
  }

  commit(start: number, size: number, after: number, offset: number, alongOffset: number): void {
    this.lastLineEnd = start + size;
    if (after > 0) this.marginNoteEnd = Math.max(this.marginNoteEnd, this.lastLineEnd + after);
    for (const e of this.line) {
      e.across += offset;
      e.lineStart = alongOffset;
      this.placed.push(e);
    }
    this.line = [];
  }

  /// Sets the final positions, once the elements of the lines are at their own.
  finish(documentArea: Rect): void {
    for (const e of this.placed) {
      const along = this.along(e, e.lineStart);
      const x = this.vertical ? e.across : along;
      const y = this.vertical ? along : e.across;
      e.view.position = { x, y };
      documentArea.add(new Rect(x, y, e.view.width, e.view.height));
    }
    this.placed.length = 0;
  }

  private along(e: MarginNoteEntry, defaultValue: number): number {
    const a = e.anchor;
    if (a === undefined) return defaultValue;
    const result = this.vertical ? a.position.y - a.deltaBaseY : a.position.x - a.deltaBaseX;
    return e.afterAnchor ? result + this.length(a) : result;
  }

  private length(v: MDCView): number {
    return this.vertical ? v.height : v.width;
  }

  private acrossSize(v: MDCView): number {
    return this.vertical ? v.width : v.height;
  }
}

function parametersOf(view: MDCView): MarginNoteParameters {
  return (view.model as MarginNote).marginNoteParameters;
}

class LineLayout extends ModelElementAdapter implements TopItemLayout {
  readonly documentArea = new Rect();
  private zone: LineAccumulator = new LineAccumulator(0, 0);
  /// The lines placed so far (with their vertical extent), and the alignment they will get in
  /// `endLayout`.
  private readonly alignedLines: PlacedLine[] = [];
  private readonly alignments: LineAlignment[] = [];
  /// The lines of the current logical line (from the previous line break): several when it is
  /// soft-wrapped. Their alignment is only known at the line break which ends it.
  private readonly currentLogicalLine: PlacedLine[] = [];
  /// The alignment of the last line ended by a line break: the last line of the text, if it
  /// has no line break, takes it.
  private previousAlignment: LineAlignment = "START";
  /// The vertical extent (top, bottom) of each line of text, for the separators.
  private readonly lineExtents: [number, number][] = [];
  /// Where the current zone will be placed.
  private zoneOriginPosition: Point = { x: 0, y: 0 };
  private readonly currentTextDirection: TextDirection;
  private subView!: MDCView;
  private marginNote!: MarginNotePlacer;
  /// True for the first line of a page, which gets the top margin.
  private addTopMargin = true;
  /// The page of the last line placed, when the text is paginated.
  private pageIndex = 0;
  /// In lines, only `%hkern` is meaningful.
  private readonly kerning: TopLevelKerning;
  /// The minimal space between a tab cell and the next tab stop, or negative if dynamic tabs are
  /// not laid out.
  private tabGap = -1;
  /// Has the current logical line been soft-wrapped? Only the tabs before its first soft wrap are
  /// active.
  private wrappedLogicalLine = false;
  /// The lines whose cells were placed by [TabLayout]: [alignLines] leaves them alone.
  private readonly tabbedLines = new Set<LineAccumulator>();
  /// The stretching of the zones which fill their line, if any (see [enableFill]).
  private fillLayout: FillLayout | undefined;

  constructor(
    private readonly documentView: MDCView,
    private readonly style: JSeshStyle,
    kerner: Kerner,
  ) {
    super();
    this.currentTextDirection = style.options.textDirection;
    this.kerning = new TopLevelKerning(kerner, "HORIZONTAL", style.geometry.smallSkip);
  }

  enableTabs(gap: number): void {
    this.tabGap = Math.max(0, gap);
  }

  private get tabsEnabled(): boolean {
    return this.tabGap >= 0;
  }

  enableFill(filler: ZoneFiller, stretch: boolean): void {
    this.fillLayout = new FillLayout(false, filler, stretch);
  }

  layoutElement(subView: MDCView): void {
    if (subView.model instanceof MarginNote) {
      // Out of the line.
      subView.position = { x: 0, y: 0 };
      this.marginNote.add(subView);
      return;
    }
    this.subView = subView;
    this.fillLayout?.prepare(subView);
    subView.position = { x: 0, y: 0 };
    subView.model.accept(this);
  }

  /// The run is placed in its own reading direction: mirrored here if the
  /// text is right to left, so that drawing mirrors it back.
  layoutTextRun(run: TextRun, views: MDCView[]): void {
    this.kerning.reset();
    const mirrored = this.currentTextDirection !== "LEFT_TO_RIGHT";
    const n = views.length;
    if (!isWrapping(this.style.geometry)) {
      this.placeRunPart(run, views, 0, n, mirrored);
      return;
    }
    // Wrapping: the run is cut at spaces and punctuation, or anywhere if a
    // word is too long for a line.
    const breakAfter: boolean[] = [];
    const space: boolean[] = [];
    for (const v of views) {
      const c = v.model as AlphabeticCharacter;
      breakAfter.push(TextRun.canBreakAfter(c));
      space.push(c.isSpace());
    }
    let from = 0;
    while (from < n) {
      const to = this.runPartEnd(run, from, breakAfter, space);
      this.placeRunPart(run, views, from, to, mirrored);
      from = to;
      if (from < n) this.wrapLine();
    }
  }

  /// Adds the characters `from` to `to - 1` of a run to the current line.
  private placeRunPart(run: TextRun, views: MDCView[], from: number, to: number, mirrored: boolean): void {
    this.zone.addRun(views.slice(from, to), run.layoutOffsets(mirrored, from, to));
    this.marginNote.anchor(views[from]);
    const width = run.partWidth(from, to);
    if (width !== 0) this.zone.moveCurrentPoint(width + this.style.geometry.smallSkip, 0);
  }

  /// Finds how much of a run, starting at the character `from`, goes on the
  /// current line. If nothing fits, the line is wrapped (unless it is empty).
  ///
  /// The part ends after a space or punctuation. If not even a word fits on an
  /// empty line, it is cut between any two characters. Trailing spaces may go
  /// beyond the end of the line.
  ///
  /// Returns the index after the last character to place on the line (greater than `from`).
  private runPartEnd(run: TextRun, from: number, breakAfter: boolean[], space: boolean[]): number {
    let end = this.fittingEnd(run, from, breakAfter, space, true);
    if (end > from) return end;
    if (!this.zone.isEmpty()) {
      this.wrapLine();
      end = this.fittingEnd(run, from, breakAfter, space, true);
      if (end > from) return end;
    }
    // The word is larger than a line.
    return Math.max(from + 1, this.fittingEnd(run, from, breakAfter, space, false));
  }

  /// The end of the largest part of a run, starting at `from`, which fits the
  /// room left on the current line. With `atBreaksOnly`, the part ends only
  /// after a space or punctuation (or at the end of the run).
  ///
  /// Returns the index after the last character of the part, or `from` if nothing fits.
  private fittingEnd(run: TextRun, from: number, breakAfter: boolean[], space: boolean[], atBreaksOnly: boolean): number {
    const available = this.maxLineWidth() - this.zone.currentPoint.x;
    const n = breakAfter.length;
    let best = from;
    for (let end = from + 1; end <= n; end++) {
      // Trailing spaces are not counted.
      let visibleEnd = end;
      while (visibleEnd > from + 1 && space[visibleEnd - 1]) visibleEnd--;
      if (run.partWidth(from, visibleEnd) > available) break;
      if (!atBreaksOnly || end === n || breakAfter[end - 1]) best = end;
    }
    return best;
  }

  endLayout(): void {
    const g = this.style.geometry;
    if (!this.zone.isEmpty() || this.marginNote.hasPending) {
      this.marginNote.anchor(this.zone.lastView, true);
      this.flushZone();
    }
    this.endLogicalLine(this.previousAlignment);
    this.fitRules();
    this.layoutTabs();
    this.fillZones();
    if (!this.style.options.ignoreLineAlignment) this.alignLines();
    this.marginNote.finish(this.documentArea);
    if (isPaginated(g.page)) {
      // The view covers all the pages.
      this.documentArea.add(new Rect(0, 0, g.page.pageWidth, this.pageIndex * pageStride(g.page) + g.page.pageHeight));
    }
    this.documentArea.addPoint(
      documentRight(g, this.documentArea.maxX, this.currentTextDirection),
      this.documentArea.minY + g.topMargin,
    );
  }

  /// Where the lines start (see [startMargin]).
  private get startMargin(): number {
    return startMargin(this.style.geometry, this.currentTextDirection);
  }

  /// Ends the current logical line: gives its alignment to its lines. When a justified logical
  /// line is soft-wrapped, its last line is placed at the start, as the last line of a paragraph.
  /// Otherwise, justification always applies.
  private endLogicalLine(alignment: LineAlignment): void {
    this.currentLogicalLine.forEach((line, i) => {
      let a = alignment;
      const lastOfWrapped = i > 0 && i === this.currentLogicalLine.length - 1;
      if (a === "JUSTIFY" && lastOfWrapped) a = "START";
      this.alignedLines.push(line);
      this.alignments.push(a);
    });
    this.currentLogicalLine.length = 0;
  }

  /// Widens the horizontal rules to the width of the text, when there is no page nor zone width to
  /// fill (see `visitHRule`, which sets their width otherwise). The width of the text is the one
  /// of its longest line, the rules counting for their minimal width. A rule alone on its line (the
  /// normal case) gets that width; a rule which follows other elements gets what is left.
  private fitRules(): void {
    const g = this.style.geometry;
    if (isWrapping(g)) return;
    let width = 0;
    let hasRule = false;
    for (const l of this.alignedLines) {
      hasRule ||= l.line.getViews().some((v) => v.model instanceof HRule);
      const bounds = l.line.visibleBounds(0, 0);
      if (bounds) width = Math.max(width, bounds.maxX - this.startMargin);
    }
    if (!hasRule) return;
    for (const l of this.alignedLines) {
      let changed = false;
      for (const v of l.line.getViews()) {
        if (!(v.model instanceof HRule)) continue;
        const fitted = width - (v.position.x - this.startMargin);
        if (fitted > v.width) {
          v.width = fitted;
          changed = true;
        }
      }
      if (!changed) continue;
      const bounds = l.line.visibleBounds(l.top, l.height);
      if (bounds) this.documentArea.add(bounds);
    }
  }

  /// Places the cells of the lines which have tabs on their tab stops (see [TabLayout]). The cell
  /// after the last tab takes the alignment of the line, in the width of the parent if it has
  /// one, else in the width of the longest line.
  private layoutTabs(): void {
    if (!this.tabsEnabled) return;
    const g = this.style.geometry;
    const margin = this.startMargin;
    const ignoreAlignment = this.style.options.ignoreLineAlignment;
    const lines: TabbedLine[] = [];
    let untabbedWidth = 0;
    this.alignedLines.forEach((placed, i) => {
      const line = placed.line;
      if (line.hasTabs()) {
        lines.push({ line, origin: margin, lastCellAlignment: ignoreAlignment ? "START" : this.alignments[i]! });
        this.tabbedLines.add(line);
      } else {
        const bounds = line.visibleBounds(0, 0);
        if (bounds) untabbedWidth = Math.max(untabbedWidth, bounds.maxX - margin);
      }
    });
    if (lines.length === 0) return;
    const available = isWrapping(g) ? this.maxLineWidth() : 0;
    new TabLayout(false, this.tabGap, this.fillLayout).apply(lines, available, untabbedWidth);
    for (const l of this.alignedLines) {
      if (!this.tabbedLines.has(l.line)) continue;
      const bounds = l.line.visibleBounds(l.top, l.height);
      if (bounds) this.documentArea.add(bounds);
    }
  }

  /// Stretches the zones which fill their line (see [FillLayout]): each line is filled up to the
  /// width of the parent if it has one (a page, or a zone with a width), else up to the width of
  /// the longest line. The lines with tabs are left alone.
  private fillZones(): void {
    const fill = this.fillLayout;
    if (fill === undefined) return;
    if (fill.stretches) {
      const g = this.style.geometry;
      const margin = this.startMargin;
      let width = 0;
      if (isWrapping(g)) {
        width = this.maxLineWidth();
      } else {
        for (const l of this.alignedLines) {
          const bounds = l.line.visibleBounds(0, 0);
          if (bounds) width = Math.max(width, bounds.maxX - margin);
        }
      }
      for (const l of this.alignedLines) {
        if (this.tabbedLines.has(l.line)) continue;
        const bounds = l.line.visibleBounds(0, 0);
        const used = bounds ? bounds.maxX - margin : 0;
        if (fill.fillLine(l.line, width - used)) {
          const filled = l.line.visibleBounds(l.top, l.height);
          if (filled) this.documentArea.add(filled);
        }
      }
    }
    fill.finish();
  }

  /// Places the lines according to their alignment, in the width of the parent if it has one (a
  /// page, or a zone with a width), else in the width of the longest line.
  private alignLines(): void {
    if (!this.alignments.some((a) => a !== "START")) return;
    const g = this.style.geometry;
    let width = 0;
    if (isWrapping(g)) {
      width = this.maxLineWidth();
    } else {
      // The right side of the visible content of the longest line (lines are placed at the margin).
      for (const l of this.alignedLines) {
        const bounds = l.line.visibleBounds(0, 0);
        if (bounds) width = Math.max(width, bounds.maxX - this.startMargin);
      }
    }
    this.alignedLines.forEach((l, i) => {
      const alignment = this.alignments[i]!;
      if (alignment === "START" || this.tabbedLines.has(l.line)) return;
      l.line.alignTo(alignment, this.startMargin, width);
      const bounds = l.line.visibleBounds(l.top, l.height);
      if (bounds) this.documentArea.add(bounds);
    });
  }

  /// The width available for the content of a line when wrapping, i.e. the
  /// wrapping width, minus the margins on both sides.
  private maxLineWidth(): number {
    return maxLineWidth(this.style.geometry);
  }

  /// Should the current line be wrapped before adding something which would
  /// extend it up to `x`? A line is never wrapped when empty: an element too
  /// large for the wrapping width is placed alone on its line.
  private wouldOverflow(x: number): boolean {
    return isWrapping(this.style.geometry) && !this.zone.isEmpty() && x > this.maxLineWidth();
  }

  /// Ends the current line because of soft wrapping, and starts the next one.
  private wrapLine(): void {
    this.kerning.reset();
    this.wrappedLogicalLine = true;
    const verticalSkip = this.zone.height + this.zone.minY + this.style.geometry.lineSkip;
    this.flushZone();
    this.startNextZone(verticalSkip);
  }

  /// Creates the zone for the next line, `verticalSkip` below the top of the
  /// line which has just been flushed.
  private startNextZone(verticalSkip: number): void {
    this.zone = new LineAccumulator(0, this.style.geometry.maxCadratHeight);
    this.zoneOriginPosition.y += verticalSkip;
    this.addTopMargin = false;
  }

  separatorPositions(): number[] {
    return separatorsBetween(this.lineExtents);
  }

  startLayout(): void {
    this.alignedLines.length = 0;
    this.alignments.length = 0;
    this.currentLogicalLine.length = 0;
    this.tabbedLines.clear();
    this.wrappedLogicalLine = false;
    this.previousAlignment = "START";
    this.pageIndex = 0;
    this.marginNote = new MarginNotePlacer(false, percentUnit(this.style.geometry));
    this.lineExtents.length = 0;
    this.addTopMargin = true;
    this.documentView.reset();
    this.documentView.direction = this.currentTextDirection;
    this.initZoneForPage();
  }

  private initZoneForPage(): void {
    this.zone = new LineAccumulator(0, this.style.geometry.maxCadratHeight);
    this.zoneOriginPosition = { x: 0, y: 0 };
  }

  /// Moves the current line to the top of the next page if it doesn't fit in the current one.
  /// A line which is alone on its page stays, however tall (`LineLayout.avoidPageBottom`).
  private avoidPageBottom(marginy: number, after: number): void {
    const page = this.style.geometry.page;
    const pageTop = this.pageIndex * pageStride(page);
    const top = this.zoneOriginPosition.y + marginy;
    const bottom = top + this.zone.height + Math.max(0, after - page.marginBottom);
    const limit = pageTop + page.pageHeight - page.marginBottom;
    if (bottom > limit && top > pageTop + page.marginTop + 1e-3) {
      this.pageIndex++;
      this.zoneOriginPosition.y = this.pageIndex * pageStride(page) + page.marginTop - marginy;
    }
  }

  /// Moves the current line down if its margin notes need more room.
  private makeRoomForMarginNote(marginy: number, before: number): void {
    const page = this.style.geometry.page;
    const pageTop = isPaginated(page) ? this.pageIndex * pageStride(page) : 0;
    const top = this.zoneOriginPosition.y + marginy;
    this.zoneOriginPosition.y += this.marginNote.lineStart(top, before, pageTop) - top;
  }

  /// Adds the current zone to the page. `textLine`: is the zone a line of
  /// text (and not the mark of a page break)? Only lines are separated by rules.
  private flushZone(textLine = true): void {
    // Large signs (cartouches) can make the zone's top negative: the zone is
    // moved so that its real top is at least a margin below the previous line.
    const g = this.style.geometry;
    const marginx = this.startMargin;
    const marginy = this.addTopMargin ? g.topMargin : 0;
    const minx = this.zone.minX;
    const miny = this.zone.minY;
    let overhang = { before: 0, after: 0 };
    if (textLine) {
      overhang = this.marginNote.arrange(miny, miny + this.zone.height);
      this.makeRoomForMarginNote(marginy, overhang.before);
      if (isPaginated(g.page)) {
        const page = this.pageIndex;
        this.avoidPageBottom(marginy, overhang.after);
        if (page !== this.pageIndex) this.makeRoomForMarginNote(marginy, overhang.before);
      }
    }
    this.zoneOriginPosition.y = this.zoneOriginPosition.y + marginy - miny;
    this.zoneOriginPosition.x = marginx - minx;
    this.zone.translateBy(this.zoneOriginPosition);
    this.documentArea.add(
      new Rect(this.zoneOriginPosition.x + minx, this.zoneOriginPosition.y + miny, this.zone.width, this.zone.height),
    );
    if (textLine) {
      this.lineExtents.push([
        this.zoneOriginPosition.y + miny - overhang.before,
        this.zoneOriginPosition.y + miny + this.zone.height + overhang.after,
      ]);
      this.marginNote.commit(
        this.zoneOriginPosition.y + miny,
        this.zone.height,
        overhang.after,
        this.zoneOriginPosition.y,
        marginx,
      );
      this.currentLogicalLine.push({ line: this.zone, top: this.zoneOriginPosition.y + miny, height: this.zone.height });
    }
  }

  override visitLineBreak(b: LineBreak): void {
    this.kerning.reset();
    const g = this.style.geometry;
    // Top of the next line, relative to the top of this one.
    let verticalSkip = this.zone.height + this.zone.minY + g.lineSkip;
    if (b.spacing !== 100) verticalSkip = (verticalSkip * b.spacing) / 100;
    this.zone.add(this.subView);
    this.marginNote.anchor(this.subView);
    this.flushZone();
    this.endLogicalLine(b.alignment);
    this.previousAlignment = b.alignment;
    this.wrappedLogicalLine = false;
    this.startNextZone(verticalSkip);
  }

  override visitPageBreak(b: PageBreak): void {
    this.kerning.reset();
    const g = this.style.geometry;
    const dh = this.zone.height;
    // Paginated: the (empty) view of the break is placed at the end of its line.
    if (isPaginated(g.page)) {
      this.zone.add(this.subView);
      this.marginNote.anchor(this.subView);
    } else {
      this.marginNote.anchor(this.zone.lastView, true);
    }
    this.flushZone();
    this.endLogicalLine(b.alignment);
    this.previousAlignment = b.alignment;
    this.wrappedLogicalLine = false;
    if (isPaginated(g.page)) {
      // Pages are stacked: the next line goes to the top of the next page.
      this.pageIndex++;
      this.zone = new LineAccumulator(0, g.maxCadratHeight);
      this.zoneOriginPosition.y = this.pageIndex * pageStride(g.page);
    } else if (!this.style.options.paged) {
      // A zone with only the page break.
      this.zone = new LineAccumulator(0, 0);
      this.zoneOriginPosition.y += g.lineSkip + dh;
      this.subView.width = 32;
      this.subView.height = g.lineSkip;
      this.zone.add(this.subView);
      this.flushZone(false);
      this.zone = new LineAccumulator(0, g.maxCadratHeight);
    } else {
      this.initZoneForPage();
    }
    this.addTopMargin = true;
  }

  /// Tabs are relative to the current zone.
  override visitAbsoluteTab(tab: AbsoluteTab): void {
    this.kerning.reset();
    if (this.tabsEnabled && this.zone.hasTabs()) {
      // Absolute positions mean nothing after a dynamic tab.
      this.zone.add(this.subView);
      return;
    }
    const pos = tab.stopPos * this.style.geometry.tabUnitWidth;
    this.zone.currentPoint.x = pos;
    this.zone.currentPoint.y = 0;
    this.zone.add(this.subView);
  }

  /// A dynamic tab ends the current tab cell, if tabs are laid out, and if the logical line has
  /// not been soft-wrapped yet. Otherwise, it is an empty element.
  override visitTab(tab: Tab): void {
    this.kerning.reset();
    if (this.tabsEnabled && !this.wrappedLogicalLine) this.zone.addTab(this.subView, tab.index, tab.alignment);
    else this.zone.add(this.subView);
  }

  override visitDefault(_t: ModelElement): void {
    let dx = 0;
    // A view which fills has no width yet (a running annotation), but takes its gap.
    if (this.subView.width !== 0 || this.subView.isFilling) dx = this.subView.width + this.style.geometry.smallSkip;
    // A kerned element stays with the previous one: no wrapping before it.
    if (
      kerningOf(this.subView) === undefined &&
      !this.kerning.isPending &&
      this.subView.width !== 0 &&
      this.wouldOverflow(this.zone.computeNewSizeWith(this.subView).maxX)
    ) {
      this.wrapLine();
    }
    const advance = this.kerning.add(this.zone, this.subView);
    // A kerning operator is not an anchor.
    if (kerningOf(this.subView) === undefined) this.marginNote.anchor(this.subView);
    if (advance) this.zone.moveCurrentPoint(dx, 0);
  }
}

/// Port of `ColumnLayout`: text in columns.
class ColumnLayout extends ModelElementAdapter implements TopItemLayout {
  readonly documentArea = new Rect();
  private zone!: LineAccumulator;
  private zoneStart: Point = { x: 0, y: 0 };
  private style: JSeshStyle;
  private readonly currentTextDirection: TextDirection;
  private subView!: MDCView;
  private marginNote!: MarginNotePlacer;
  /// In columns, only `%vkern` is meaningful.
  private readonly kerning: TopLevelKerning;
  /// The horizontal extent (left, right) of each column, for the separators.
  private readonly columnExtents: [number, number][] = [];
  /// The columns placed so far (their views, the y where their content starts, and their
  /// horizontal extent), with the alignment they will get in [endLayout].
  private readonly placedColumns: { column: LineAccumulator; top: number; left: number; width: number }[] = [];
  /// Their alignments (same indexes as [placedColumns]).
  private readonly alignments: LineAlignment[] = [];
  /// The alignment of the last column ended by a line break: the last column of the text, if it
  /// has no line break, takes it.
  private previousAlignment: LineAlignment = "START";
  /// The minimal space between a tab cell and the next tab stop, or negative if dynamic tabs are
  /// not laid out.
  private tabGap = -1;
  /// The columns whose cells were placed by [TabLayout]: [alignColumns] leaves them alone.
  private readonly tabbedColumns = new Set<LineAccumulator>();
  /// The stretching of the zones which fill their column, if any (see [enableFill]).
  private fillLayout: FillLayout | undefined;

  constructor(
    private readonly documentView: MDCView,
    style: JSeshStyle,
    kerner: Kerner,
  ) {
    super();
    this.style = style;
    this.currentTextDirection = style.options.textDirection;
    this.kerning = new TopLevelKerning(kerner, "VERTICAL", style.geometry.smallSkip);
  }

  enableTabs(gap: number): void {
    this.tabGap = Math.max(0, gap);
  }

  private get tabsEnabled(): boolean {
    return this.tabGap >= 0;
  }

  enableFill(filler: ZoneFiller, stretch: boolean): void {
    this.fillLayout = new FillLayout(true, filler, stretch);
  }

  layoutElement(subView: MDCView): void {
    if (subView.model instanceof MarginNote) {
      // Out of the column.
      subView.position = { x: 0, y: 0 };
      this.marginNote.add(subView);
      return;
    }
    this.subView = subView;
    this.fillLayout?.prepare(subView);
    subView.model.accept(this);
  }

  /// A run of text is one horizontal line in the column (not aligned with
  /// the hieroglyphs' baseline).
  layoutTextRun(run: TextRun, views: MDCView[]): void {
    this.kerning.reset();
    const mirrored = this.currentTextDirection !== "LEFT_TO_RIGHT";
    let height = 0;
    for (const v of views) {
      v.deltaBaseY = 0;
      height = Math.max(height, v.height);
    }
    this.zone.addRun(views, run.layoutOffsets(mirrored));
    this.marginNote.anchor(views[0]);
    if (height !== 0) this.zone.moveCurrentPoint(0, height + this.style.geometry.smallSkip);
  }

  endLayout(): void {
    if (!this.zone.isEmpty() || this.marginNote.hasPending) {
      this.marginNote.anchor(this.zone.lastView, true);
      this.flushZone(this.previousAlignment);
    }
    this.layoutTabs();
    this.fillZones();
    this.alignColumns();
    this.marginNote.finish(this.documentArea);
    this.documentArea.addPoint(
      documentRight(this.style.geometry, this.documentArea.maxX, this.currentTextDirection),
      this.documentArea.minY,
    );
  }

  separatorPositions(): number[] {
    return separatorsBetween(this.columnExtents);
  }

  startLayout(): void {
    this.columnExtents.length = 0;
    this.placedColumns.length = 0;
    this.alignments.length = 0;
    this.tabbedColumns.clear();
    this.previousAlignment = "START";
    this.marginNote = new MarginNotePlacer(true, percentUnit(this.style.geometry));
    this.documentView.reset();
    this.style = withStyle(this.style, { options: { textOrientation: "VERTICAL" } });
    this.documentView.direction = this.currentTextDirection;
    this.zone = this.createNewZone();
    this.zoneStart = { x: startMargin(this.style.geometry, this.currentTextDirection), y: 0 };
  }

  private createNewZone(): LineAccumulator {
    const z = new LineAccumulator(0, 0);
    z.moveCurrentPoint(0, this.style.geometry.topMargin);
    return z;
  }

  /// Places the cells of the columns which have tabs on their tab stops (see [TabLayout]). The
  /// cell after the last tab takes the alignment of the column, in the height of the parent if it
  /// has one, else in the height of the longest column.
  private layoutTabs(): void {
    if (!this.tabsEnabled) return;
    const columns: TabbedLine[] = [];
    let untabbedHeight = 0;
    this.placedColumns.forEach((c, i) => {
      if (c.column.hasTabs()) {
        columns.push({ line: c.column, origin: c.top, lastCellAlignment: this.alignments[i]! });
        this.tabbedColumns.add(c.column);
      } else {
        const bounds = c.column.visibleVerticalBounds(0, 0);
        if (bounds) untabbedHeight = Math.max(untabbedHeight, bounds.maxY - c.top);
      }
    });
    if (columns.length === 0) return;
    new TabLayout(true, this.tabGap, this.fillLayout).apply(columns, maxColumnHeight(this.style.geometry), untabbedHeight);
    for (const c of this.placedColumns) {
      if (!this.tabbedColumns.has(c.column)) continue;
      const bounds = c.column.visibleVerticalBounds(c.left, c.width);
      if (bounds) this.documentArea.add(bounds);
    }
  }

  /// Stretches the zones which fill their column (see [FillLayout]): each column is filled down to
  /// the height of the parent if it has one (a page with a height, or a zone with a height), else
  /// down to the height of the longest column. The columns with tabs are left alone.
  private fillZones(): void {
    const fill = this.fillLayout;
    if (fill === undefined) return;
    if (fill.stretches) {
      let height = maxColumnHeight(this.style.geometry);
      if (height <= 0) {
        for (const c of this.placedColumns) {
          const bounds = c.column.visibleVerticalBounds(0, 0);
          if (bounds) height = Math.max(height, bounds.maxY - c.top);
        }
      }
      for (const c of this.placedColumns) {
        if (this.tabbedColumns.has(c.column)) continue;
        const bounds = c.column.visibleVerticalBounds(0, 0);
        const used = bounds ? bounds.maxY - c.top : 0;
        if (fill.fillLine(c.column, height - used)) {
          const filled = c.column.visibleVerticalBounds(c.left, c.width);
          if (filled) this.documentArea.add(filled);
        }
      }
    }
    fill.finish();
  }

  /// Places the columns according to their alignment, in the height of the parent if it has one
  /// (a page with a height, or a zone with a height), else in the height of the longest column.
  /// Unlike lines, columns keep their alignment when the text is wrapped to the width of an
  /// editor (their height doesn't depend on it).
  private alignColumns(): void {
    if (this.alignments.every((a) => a === "START")) return;
    let height = maxColumnHeight(this.style.geometry);
    if (height <= 0) {
      // The bottom of the visible content of the longest column.
      for (const c of this.placedColumns) {
        const bounds = c.column.visibleVerticalBounds(0, 0);
        if (bounds) height = Math.max(height, bounds.maxY - c.top);
      }
    }
    this.placedColumns.forEach((c, i) => {
      const alignment = this.alignments[i]!;
      if (alignment === "START" || this.tabbedColumns.has(c.column)) return;
      c.column.alignVerticallyTo(alignment, c.top, height);
      const bounds = c.column.visibleVerticalBounds(c.left, c.width);
      if (bounds) this.documentArea.add(bounds);
    });
  }

  private flushZone(alignment: LineAlignment): void {
    const overhang = this.marginNote.arrange(this.zone.minX, this.zone.minX + this.zone.width);
    this.zoneStart.x = this.marginNote.lineStart(this.zoneStart.x, overhang.before, 0);
    // zoneStart is the upper left corner of the column's box. The origin of its views differs
    // from it when something sticks out of the column (a frame, a shifted zone...).
    const origin = { x: this.zoneStart.x - this.zone.minX, y: this.zoneStart.y - this.zone.minY };
    this.zone.translateBy(origin);
    this.columnExtents.push([this.zoneStart.x - overhang.before, this.zoneStart.x + this.zone.width + overhang.after]);
    this.marginNote.commit(
      this.zoneStart.x,
      this.zone.width,
      overhang.after,
      origin.x,
      origin.y,
    );
    this.placedColumns.push({
      column: this.zone,
      top: origin.y + this.style.geometry.topMargin,
      left: this.zoneStart.x,
      width: this.zone.width,
    });
    this.alignments.push(alignment);
    this.documentArea.add(new Rect(this.zoneStart.x, this.zoneStart.y, this.zone.width, this.zone.height));
  }

  override visitLineBreak(b: LineBreak): void {
    this.endColumn(b.alignment);
  }

  /// Ends the current column (at a line break, or a page break).
  private endColumn(alignment: LineAlignment): void {
    this.kerning.reset();
    // A minimal height, else empty columns would have no height.
    this.subView.height = 0.1;
    this.subView.width = this.style.geometry.maxCadratWidth;
    this.zone.addColumnEnd(this.subView);
    this.marginNote.anchor(this.subView);
    this.flushZone(alignment);
    this.previousAlignment = alignment;
    this.zoneStart.x += this.zone.width + this.style.geometry.columnSkip;
    this.zone = this.createNewZone();
  }

  override visitPageBreak(b: PageBreak): void {
    if (!this.style.options.paged) this.endColumn(b.alignment);
  }

  override visitAbsoluteTab(t: AbsoluteTab): void {
    this.visitDefault(t);
  }

  /// A dynamic tab ends the current tab cell, if tabs are laid out. Otherwise, it is an empty
  /// element.
  override visitTab(t: Tab): void {
    this.kerning.reset();
    if (this.tabsEnabled) this.zone.addTab(this.subView, t.index, t.alignment);
    else this.visitDefault(t);
  }

  override visitDefault(_t: ModelElement): void {
    const advance = this.kerning.add(this.zone, this.subView);
    if (kerningOf(this.subView) === undefined) this.marginNote.anchor(this.subView);
    if (!advance) return;
    // A view which fills has no height yet (a running annotation), but takes its gap.
    if (this.subView.height !== 0 || this.subView.isFilling) {
      this.zone.moveCurrentPoint(0, this.subView.height + this.style.geometry.smallSkip);
    }
  }
}

/// Mirrors outlines across the vertical axis of a box of a given width.
function mirrorOutlines(outlines: Outline[], width: number): Outline[] {
  return outlines.map((o) => ({ ...o, path: transformPath(o.path, [-1, 0, 0, 1, width, 0]) }));
}

/// Can the content of this cartouche slip into its ends? Regular cartouches and circular enclosures
/// have loops, and hwt enclosures may have a small square in a corner.
function hasKernableEnds(c: Cartouche): boolean {
  switch (c.type) {
    case "CARTOUCHE":
    case "CIRCULAR_ENCLOSURE":
      return true;
    case "HWT":
      return hwtHasSquare(c.startPart) || hwtHasSquare(c.endPart);
    default:
      return false;
  }
}
