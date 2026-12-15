/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.render.elements.cartouche;

import java.awt.geom.CubicCurve2D;
import java.awt.geom.Path2D;

import jsesh.render.style.CartoucheSizeHelper;
import jsesh.render.style.GeometrySpecification;
import jsesh.render.style.JSeshStyle;
import jsesh.sharedvocabulary.CartoucheType;
import jsesh.sharedvocabulary.CartouchePart;

/// The loops which close the ends of a regular cartouche, or of a circular enclosure.
///
/// The loop is a Bézier curve which starts and ends on a *chord*: the straight
/// line (across the text) where the body of the cartouche stops. It bulges outwards.
/// The same curve is drawn by `NormalCartoucheDrawer` and `CircularEnclosureDrawer`, and used by
/// the layout, which lets signs slip into the bulge (see [jsesh.render.layout.Layout]).
///
/// Coordinates are those of the cartouche view. A cartouche is described along its
/// *main axis* (the direction of the text: x in lines, y in columns) and across it.
public final class CartoucheLoopHelper {

    private CartoucheLoopHelper() {
    }

    /// The curve of a loop.
    ///
    /// @param style the style.
    /// @param type the type of the cartouche: [CartoucheType#CARTOUCHE] or [CartoucheType#CIRCULAR_ENCLOSURE]
    ///        (the second part of a cartouche has a double line, not that of an enclosure).
    /// @param part the part of the cartouche at this end (not [CartouchePart#NONE]).
    /// @param lowSide true for the loop at the low end of the main axis (left in lines, top in
    ///        columns), false for the other one.
    /// @param horizontal true if the cartouche is in a line.
    /// @param length the length of the cartouche view along the main axis.
    /// @param cross the length of the cartouche view across the main axis.
    /// @return the curve, from the first corner of its chord to the second one.
    public static CubicCurve2D curve(JSeshStyle style, CartoucheType type, CartouchePart part, boolean lowSide, boolean horizontal,
            double length, double cross) {
        GeometrySpecification geometry = style.geometry();
        double halfLine = geometry.cartoucheLineWidth() / 2.0;
        double loopSkip = geometry.cartoucheLoopLength() / 3;
        double partLength = CartoucheSizeHelper.computeCartouchePartLength(style, type, part);
        double doubleLine = type == CartoucheType.CARTOUCHE && part == CartouchePart.SECOND ? geometry.cartoucheLineWidth() : 0;

        double chord, control;
        if (lowSide) {
            chord = partLength;
            control = halfLine + doubleLine - loopSkip;
        } else {
            chord = length - partLength;
            control = length + loopSkip - halfLine - doubleLine;
        }
        if (horizontal) {
            return new CubicCurve2D.Double(chord, halfLine, control, halfLine, control, cross - halfLine, chord,
                    cross - halfLine);
        } else {
            return new CubicCurve2D.Double(cross - halfLine, chord, cross - halfLine, control, halfLine, control,
                    halfLine, chord);
        }
    }

    /// The region outside a loop, as an obstacle for the signs: the curve, closed on the
    /// far side of the cartouche, so that the chord itself is not an obstacle.
    ///
    /// @param curve the curve, as returned by [#curve].
    /// @param lowSide true for the loop at the low end of the main axis.
    /// @param horizontal true if the cartouche is in a line.
    /// @return a closed shape, which extends well beyond the cartouche.
    public static Path2D outside(CubicCurve2D curve, boolean lowSide, boolean horizontal) {
        double far = 1e4;
        double out = lowSide ? -far : far;
        Path2D.Double path = new Path2D.Double();
        path.moveTo(curve.getX1(), curve.getY1());
        path.append(curve, true);
        if (horizontal) {
            path.lineTo(out, curve.getY2());
            path.lineTo(out, curve.getY1());
        } else {
            path.lineTo(curve.getX2(), out);
            path.lineTo(curve.getX1(), out);
        }
        path.closePath();
        return path;
    }
}
