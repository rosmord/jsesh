/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.render.elements.cartouche;

import java.awt.Shape;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;

import jsesh.render.style.CartoucheSizeHelper;
import jsesh.render.style.JSeshStyle;
import jsesh.sharedvocabulary.CartouchePart;

/// The small squares which close the ends of a hwt enclosure, as obstacles for the signs.
///
/// A hwt end is a straight line across the text, with, optionally, a small square in one of
/// its corners (see [CartouchePart]: `<h2-...-h3>`). The layout uses the square, considered
/// as filled, to let signs which stay clear of it slip into the corner (see
/// [jsesh.render.layout.Layout]).
///
/// Everything is in *layout* coordinates of the cartouche view, where the start of the
/// cartouche is at the low end of the main axis (x in lines, y in columns), also in
/// right-to-left text. There, the square of [CartouchePart#SECOND] is always on the low
/// side across the text and the one of [CartouchePart#THIRD] on the high side: bottom and
/// top for lines, and left and right for columns, as `AbstractCartoucheDrawer#drawHutEnd`
/// draws them (left-to-right columns are drawn as laid out; right-to-left ones are mirrored, and
/// the drawer swaps the two parts to compensate).
public final class HwtSquareHelper {

    private HwtSquareHelper() {
    }

    /// Does this part of a hwt have a square?
    ///
    /// @param part the part at one end.
    /// @return true for [CartouchePart#SECOND] and [CartouchePart#THIRD].
    public static boolean hasSquare(CartouchePart part) {
        return part == CartouchePart.SECOND || part == CartouchePart.THIRD;
    }

    /// The square at one end, as drawn: its sides are the end line and the long line of the
    /// hwt, and the lines of the square itself, all measured on their axis.
    ///
    /// @param style the style.
    /// @param percent the size of the square, as a percentage of `cross` (0 for the style's default).
    /// @param part the part at this end, with a square (see [#hasSquare]).
    /// @param lowSide true for the end at the low end of the main axis.
    /// @param horizontal true if the cartouche is in a line.
    /// @param length the length of the cartouche view along the main axis.
    /// @param cross the length of the cartouche view across the main axis.
    /// @return the square.
    public static Rectangle2D square(JSeshStyle style, int percent, CartouchePart part, boolean lowSide, boolean horizontal,
            double length, double cross) {
        double size = CartoucheSizeHelper.hwtSquareSize(style, percent, cross);
        double main = lowSide ? 0 : length - size;
        // In lines, the square of the second part is at the bottom, which is the high side
        // across the text (y grows downwards); in columns, it is on the left, the low side.
        // The third part has the other one. Both ends follow the same rule.
        boolean highAcross = (part == CartouchePart.SECOND) == horizontal;
        double across = highAcross ? cross - size : 0;
        return horizontal ? new Rectangle2D.Double(main, across, size, size)
                : new Rectangle2D.Double(across, main, size, size);
    }

    /// The end of a hwt with a square, as an obstacle for the signs: the square, and the
    /// whole area beyond the end line (so the end line is an obstacle too).
    ///
    /// @param style the style.
    /// @param percent the size of the square, as a percentage of `cross` (0 for the style's default).
    /// @param part the part at this end, with a square (see [#hasSquare]).
    /// @param lowSide true for the end at the low end of the main axis.
    /// @param horizontal true if the cartouche is in a line.
    /// @param length the length of the cartouche view along the main axis.
    /// @param cross the length of the cartouche view across the main axis.
    /// @return a closed shape, which extends well beyond the cartouche.
    public static Shape obstacle(JSeshStyle style, int percent, CartouchePart part, boolean lowSide, boolean horizontal,
            double length, double cross) {
        double far = 1e4;
        // The area beyond the end line, which goes far across the text too.
        double wallStart = lowSide ? -far : length;
        double wallLength = far;
        Rectangle2D wall = horizontal ? new Rectangle2D.Double(wallStart, -far, wallLength, 2 * far + cross)
                : new Rectangle2D.Double(-far, wallStart, 2 * far + cross, wallLength);
        Area result = new Area(wall);
        result.add(new Area(square(style, percent, part, lowSide, horizontal, length, cross)));
        return result;
    }
}
