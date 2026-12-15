/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 */

/// Computes how much two groups can be kerned: port of `jsesh.render.layout.insert.Kerner`.
///
/// It tells how far the second group can be moved back towards the first, along the kerning axis,
/// so that their signs end up about `skip` apart where they are closest.
///
/// The computation uses the actual outlines of the signs (see [ViewOutlineExtractor]). The cross axis is
/// cut into [BANDS] bands. In each band, the *profile* of the first group is its furthest extent
/// along the axis, and the profile of the second group is its nearest one. Both are exact for the
/// flattened outlines. The first profile is spread over the bands closer than `skip`, along a disc,
/// so that the remaining space is close to an actual (Euclidean) distance between the shapes.
///
/// Views are given with their positions in the layout coordinates of a common parent. In
/// right-to-left text, layout coordinates are the mirror of drawing coordinates; outlines are
/// mirrored back accordingly.

import type { KerningAxis, TextDirection } from "../../model/constants.js";
import type { HieroglyphDrawer } from "../glyphs.js";
import { concatenate, IDENTITY, translation, type Matrix, type PathSegment } from "../path.js";
import type { MDCView } from "../view.js";
import { flattenPath } from "./shape-mask.js";
import { ViewOutlineExtractor, type Spaces } from "./view-outline-extractor.js";

/// Number of bands along the cross axis.
export const BANDS = 64;

export class Kerner {
  private readonly outlineExtractor: ViewOutlineExtractor;
  private readonly rightToLeft: boolean;

  /// @param drawer used to find the shape of signs.
  /// @param baseSignScale the scale from the font to the style.
  /// @param textDirection the direction of the text.
  /// @param spaces how spaces are seen (see `Spaces`; true is `ALL`): true if spaces count as their box (an explicit space is room the user
  ///        wants, as at the end of a cartouche), false if they count as nothing.
  constructor(drawer: HieroglyphDrawer, baseSignScale: number, textDirection: TextDirection, spaces: Spaces | boolean = false) {
    this.outlineExtractor = new ViewOutlineExtractor(drawer, baseSignScale, textDirection, spaces);
    this.rightToLeft = textDirection === "RIGHT_TO_LEFT";
  }

  /// How far `after` can be moved back towards `before`.
  ///
  /// @param before the views of the first group, already placed.
  /// @param after the view of the second group, placed where it would be without kerning.
  /// @param axis the kerning axis.
  /// @param skip the space to leave between the signs.
  /// @returns the distance to move `after` back, along the axis. It is never negative (kerning
  ///          never pushes groups apart), and never moves `after` before the start of the first
  ///          group.
  shift(before: readonly MDCView[], after: MDCView, axis: KerningAxis, skip: number): number {
    const horizontal = axis === "HORIZONTAL";
    let beforeStart = Infinity;
    let crossMin = cross(after, horizontal);
    let crossMax = crossMin + crossLength(after, horizontal);
    for (const v of before) {
      beforeStart = Math.min(beforeStart, main(v, horizontal));
      crossMin = Math.min(crossMin, cross(v, horizontal));
      crossMax = Math.max(crossMax, cross(v, horizontal) + crossLength(v, horizontal));
    }
    const maxShift = main(after, horizontal) - beforeStart;
    if (before.length === 0 || maxShift <= 0 || crossMax <= crossMin) return 0;

    const first = new Profile(crossMin, crossMax, horizontal);
    for (const v of before) this.addView(first, v);
    const second = new Profile(crossMin, crossMax, horizontal);
    this.addView(second, after);

    return Math.min(shiftBetween(first, second, skip), maxShift);
  }

  /// How far some views can be moved towards an obstacle which is not a view: the curve closing a
  /// cartouche, for instance.
  ///
  /// @param views the views, placed in the same coordinates as the obstacle.
  /// @param obstacle the outline of the obstacle, in the same (layout) coordinates as the views.
  ///        Only its side facing the views counts, but it should be a closed shape.
  /// @param obstacleFirst true if the obstacle is before the views along the axis (and the views
  ///        move back towards it), false if it is after them.
  /// @param axis the kerning axis.
  /// @param skip the space to leave between the signs and the obstacle.
  /// @param maxShift the largest distance allowed.
  /// @returns the distance the views can move towards the obstacle, between 0 and `maxShift`.
  shiftTowardsShape(
    views: readonly MDCView[],
    obstacle: PathSegment[],
    obstacleFirst: boolean,
    axis: KerningAxis,
    skip: number,
    maxShift: number,
  ): number {
    const horizontal = axis === "HORIZONTAL";
    // The cross range of the obstacle: the cross coordinate of all its points.
    let crossMin = Infinity;
    let crossMax = -Infinity;
    for (const s of obstacle) {
      if (s.type === "Z") continue;
      for (let i = 0; i < s.points.length; i += 2) {
        const c = s.points[horizontal ? i + 1 : i]!;
        crossMin = Math.min(crossMin, c);
        crossMax = Math.max(crossMax, c);
      }
    }
    if (views.length === 0 || maxShift <= 0 || !(crossMax > crossMin)) return 0;
    // The cross range is the one of the views: the obstacle is much larger.
    let viewsMin = Infinity;
    let viewsMax = -Infinity;
    for (const v of views) {
      viewsMin = Math.min(viewsMin, cross(v, horizontal));
      viewsMax = Math.max(viewsMax, cross(v, horizontal) + crossLength(v, horizontal));
    }
    // Beyond the views, only what is within `skip` of them matters.
    crossMin = Math.max(crossMin, viewsMin - skip);
    crossMax = Math.min(crossMax, viewsMax + skip);
    if (crossMax <= crossMin) return 0;
    const viewsProfile = new Profile(crossMin, crossMax, horizontal);
    for (const v of views) this.addView(viewsProfile, v);
    const obstacleProfile = new Profile(crossMin, crossMax, horizontal);
    const edges = flattenPath(obstacle, IDENTITY, obstacleProfile.bandSize / 4);
    for (let i = 0; i < edges.length; i += 4) {
      obstacleProfile.addEdge(edges[i]!, edges[i + 1]!, edges[i + 2]!, edges[i + 3]!);
    }
    const shift = obstacleFirst
      ? shiftBetween(obstacleProfile, viewsProfile, skip)
      : shiftBetween(viewsProfile, obstacleProfile, skip);
    return Math.min(shift, maxShift);
  }

  /// Adds the outlines of a view, at its position.
  private addView(profile: Profile, view: MDCView): void {
    let transform: Matrix = translation(view.position.x, view.position.y);
    if (this.rightToLeft) {
      // Back from drawing to layout coordinates, inside the view's box.
      transform = concatenate(transform, [-1, 0, 0, 1, view.width, 0]);
    }
    for (const outline of this.outlineExtractor.outlines(view)) {
      const edges = flattenPath(outline.path, transform, profile.bandSize / 4);
      for (let i = 0; i < edges.length; i += 4) profile.addEdge(edges[i]!, edges[i + 1]!, edges[i + 2]!, edges[i + 3]!);
    }
  }
}

/// The distance by which the second profile can be moved back towards the first one, not counting
/// the limit due to the extent of the first group.
function shiftBetween(first: Profile, second: Profile, skip: number): number {
  const firstMax = first.dilatedMax(skip);
  let gap = Infinity;
  for (let b = 0; b < BANDS; b++) {
    if (second.min[b] !== Infinity && firstMax[b] !== -Infinity) {
      gap = Math.min(gap, second.min[b]! - firstMax[b]!);
    }
  }
  return gap === Infinity ? Number.MAX_VALUE : Math.max(0, gap - skip);
}

function main(v: MDCView, horizontal: boolean): number {
  return horizontal ? v.position.x : v.position.y;
}

function cross(v: MDCView, horizontal: boolean): number {
  return horizontal ? v.position.y : v.position.x;
}

function crossLength(v: MDCView, horizontal: boolean): number {
  return horizontal ? v.height : v.width;
}

/// The extent of some outlines along the main axis, band by band.
class Profile {
  readonly bandSize: number;
  /// Smallest and largest coordinate along the main axis, for each band.
  readonly min = new Float64Array(BANDS).fill(Infinity);
  readonly max = new Float64Array(BANDS).fill(-Infinity);

  constructor(
    private readonly origin: number,
    crossMax: number,
    private readonly horizontal: boolean,
  ) {
    this.bandSize = (crossMax - origin) / BANDS;
  }

  /// Updates the bands crossed by an edge. The extremes of an edge clipped to a band are at the
  /// ends of the clipped part.
  addEdge(x0: number, y0: number, x1: number, y1: number): void {
    const u0 = this.horizontal ? x0 : y0;
    const v0 = this.horizontal ? y0 : x0;
    const u1 = this.horizontal ? x1 : y1;
    const v1 = this.horizontal ? y1 : x1;
    const low = Math.min(v0, v1);
    const high = Math.max(v0, v1);
    const first = Math.max(0, Math.floor((low - this.origin) / this.bandSize));
    const last = Math.min(BANDS - 1, Math.floor((high - this.origin) / this.bandSize));
    for (let b = first; b <= last; b++) {
      const bandLow = Math.max(low, this.origin + b * this.bandSize);
      const bandHigh = Math.min(high, this.origin + (b + 1) * this.bandSize);
      if (bandLow > bandHigh) continue;
      let a: number;
      let c: number;
      if (v0 === v1) {
        a = u0;
        c = u1;
      } else {
        a = u0 + ((bandLow - v0) * (u1 - u0)) / (v1 - v0);
        c = u0 + ((bandHigh - v0) * (u1 - u0)) / (v1 - v0);
      }
      this.min[b] = Math.min(this.min[b]!, a, c);
      this.max[b] = Math.max(this.max[b]!, a, c);
    }
  }

  /// The largest extent, spread over the bands closer than `distance`, along a disc: an extent
  /// `dy` away across the axis only needs `sqrt(distance² - dy²)` along it. `dy` is measured between
  /// the nearest edges of the bands. Same computation as Java's `Kerner.Profile.dilatedMax`.
  dilatedMax(distance: number): Float64Array {
    const k = Math.ceil(distance / this.bandSize - 1e-9) + 1;
    const result = new Float64Array(BANDS);
    for (let b = 0; b < BANDS; b++) {
      let m = -Infinity;
      for (let j = Math.max(0, b - k); j <= Math.min(BANDS - 1, b + k); j++) {
        const dy = Math.max(0, Math.abs(j - b) - 1) * this.bandSize;
        if (this.max[j]! !== -Infinity && dy < distance) {
          m = Math.max(m, this.max[j]! + Math.sqrt(distance * distance - dy * dy) - distance);
        }
      }
      result[b] = m;
    }
    return result;
  }
}
