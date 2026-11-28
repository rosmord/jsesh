/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.model;

import java.io.Serializable;
import java.util.Comparator;
import java.util.Objects;

/// The settings of a [Picture], as written in `%picture[...]`.
///
/// Lengths are in **percent of the unit** of the document (the height of a
/// quadrat), as for zones (see [ZoneParameters]).
///
/// The size of the picture:
///
/// - with `width` and `height`, the picture is scaled to fit in this box,
///   keeping its proportions, and centred in it;
/// - with only one of them, the other one follows from the proportions of
///   the picture;
/// - with neither, the picture has its own size (one SVG user unit is one
///   point).
///
/// @param ref the code of the picture in the document (`pic1`, `pic2`...).
///        The picture itself is stored in the header of the document.
/// @param x the position in the parent free zone, from its start edge (see
///        [ZoneParameters#x()]), or [#UNSET] for 0. Ignored outside a free zone.
/// @param y the position in the parent free zone, from its top edge, or
///        [#UNSET] for 0. Ignored outside a free zone.
/// @param width the width of the picture, or [#UNSET].
/// @param height the height of the picture, or [#UNSET].
public record PictureParameters(String ref, int x, int y, int width, int height)
        implements Serializable {

    /// The value of an unset length.
    public static final int UNSET = -1;

    private static final Comparator<PictureParameters> ORDER = Comparator
            .comparing(PictureParameters::ref)
            .thenComparingInt(PictureParameters::x)
            .thenComparingInt(PictureParameters::y)
            .thenComparingInt(PictureParameters::width)
            .thenComparingInt(PictureParameters::height);

    /// Normalises the lengths: a negative position, or a size of 0 or less,
    /// is [#UNSET]. A null `ref` is the empty string.
    public PictureParameters {
        ref = Objects.requireNonNullElse(ref, "");
        x = x >= 0 ? x : UNSET;
        y = y >= 0 ? y : UNSET;
        width = width > 0 ? width : UNSET;
        height = height > 0 ? height : UNSET;
    }

    /// A picture at its own size, without position.
    public PictureParameters(String ref) {
        this(ref, UNSET, UNSET, UNSET, UNSET);
    }

    public PictureParameters withRef(String ref) {
        return new PictureParameters(ref, x, y, width, height);
    }

    /// @param x the new x position.
    /// @param y the new y position.
    /// @return a copy at this position in a free zone.
    public PictureParameters withPosition(int x, int y) {
        return new PictureParameters(ref, x, y, width, height);
    }

    /// @param width the new width ([#UNSET] for none).
    /// @param height the new height ([#UNSET] for none).
    /// @return a copy with this size.
    public PictureParameters withSize(int width, int height) {
        return new PictureParameters(ref, x, y, width, height);
    }

    /// @return the x position, 0 if unset.
    public int xOrZero() {
        return x == UNSET ? 0 : x;
    }

    /// @return the y position, 0 if unset.
    public int yOrZero() {
        return y == UNSET ? 0 : y;
    }

    /// The size of the picture, from these parameters and its own size.
    ///
    /// @param naturalWidth the own width of the picture (any unit, > 0).
    /// @param naturalHeight the own height of the picture (same unit, > 0).
    /// @param naturalScale the length, in the unit of the result, of one unit
    ///        of the natural size (used when neither width nor height is set).
    /// @param percentUnit the length, in the unit of the result, of one
    ///        percent of a quadrat.
    /// @return {width, height}, in the unit of the result.
    public double[] size(double naturalWidth, double naturalHeight, double naturalScale,
            double percentUnit) {
        if (naturalWidth <= 0 || naturalHeight <= 0) {
            naturalWidth = 1;
            naturalHeight = 1;
        }
        double ratio = naturalHeight / naturalWidth;
        if (width != UNSET && height != UNSET) {
            return new double[] {width * percentUnit, height * percentUnit};
        } else if (width != UNSET) {
            double w = width * percentUnit;
            return new double[] {w, w * ratio};
        } else if (height != UNSET) {
            double h = height * percentUnit;
            return new double[] {h / ratio, h};
        } else {
            return new double[] {naturalWidth * naturalScale, naturalHeight * naturalScale};
        }
    }

    /// An arbitrary but consistent order, for [ModelElement#compareTo].
    public int compareTo(PictureParameters other) {
        return ORDER.compare(this, other);
    }
}
