/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.render.elements.cartouche;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.Test;

import jsesh.model.Cartouche;
import jsesh.model.BasicItemList;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.render.style.CartoucheSizeHelper;
import jsesh.render.style.JSeshStyle;
import jsesh.render.view.MDCView;
import jsesh.sharedvocabulary.CartouchePart;
import jsesh.sharedvocabulary.CartoucheType;

/// The squares of the layout are where the drawer draws them, in all the configurations.
public class HwtSquareHelperTest {

    private static final JSeshStyle STYLE = JSeshStyle.DEFAULT;
    private static final double SIZE = STYLE.geometry().hwtSquareSize();
    private static final double LENGTH = 80;
    private static final double CROSS = 30;
    private static final int SCALE = 8;

    /// Draws a hwt as the drawer does, in a view of the given size.
    private BufferedImage draw(CartouchePart start, CartouchePart end, TextDirection direction,
            TextOrientation orientation, double width, double height) {
        BufferedImage image = new BufferedImage((int) (width * SCALE), (int) (height * SCALE),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.scale(SCALE, SCALE);
        g.setColor(Color.BLACK);
        MDCView view = new MDCView(null);
        view.setWidth(width);
        view.setHeight(height);
        Cartouche c = new Cartouche(CartoucheType.HWT, start, end, new BasicItemList());
        CartoucheDrawerHelper helper = new CartoucheDrawerHelper(STYLE, direction, orientation, view, g);
        if (orientation.isHorizontal()) {
            helper.visitHorizontalCartouche(c);
        } else {
            helper.visitVerticalCartouche(c);
        }
        g.dispose();
        return image;
    }

    private static boolean inked(BufferedImage image, double x, double y) {
        int px = (int) Math.round(x * SCALE), py = (int) Math.round(y * SCALE);
        // Look around a bit: lines are thin, and the corner may be a pixel off.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                int ix = px + dx, iy = py + dy;
                if (ix >= 0 && iy >= 0 && ix < image.getWidth() && iy < image.getHeight()
                        && (image.getRGB(ix, iy) >>> 24) != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    /// The far corner of a layout square, in drawing coordinates.
    private static double[] farCorner(Rectangle2D square, boolean lowSide, boolean horizontal, boolean rtl,
            double width) {
        double x = horizontal ? (lowSide ? square.getMaxX() : square.getMinX()) : 0;
        double y = horizontal ? 0 : (lowSide ? square.getMaxY() : square.getMinY());
        // Across the text: the far side from the end line is the one away from the border,
        // which we find from the square's position.
        if (horizontal) {
            y = square.getMinY() == 0 ? square.getMaxY() : square.getMinY();
        } else {
            x = square.getMinX() == 0 ? square.getMaxX() : square.getMinX();
        }
        if (rtl) {
            // Layout is the mirror of drawing for right-to-left text.
            x = width - x;
        }
        return new double[] { x, y };
    }

    @Test
    void drawnSquaresAreWhereTheLayoutThinksTheyAre() {
        for (TextOrientation orientation : TextOrientation.values()) {
            boolean horizontal = orientation.isHorizontal();
            for (TextDirection direction : TextDirection.values()) {
                boolean rtl = !direction.isLeftToRight();
                double width = horizontal ? LENGTH : CROSS;
                double height = horizontal ? CROSS : LENGTH;
                for (CartouchePart part : new CartouchePart[] { CartouchePart.SECOND, CartouchePart.THIRD }) {
                    // The part at the start end (low in layout), with nothing at the other end.
                    CartouchePart none = CartouchePart.FIRST;
                    BufferedImage startImage = draw(part, none, direction, orientation, width, height);
                    // In right-to-left lines, the drawer puts the end at the left.
                    BufferedImage endImage = draw(none, part, direction, orientation, width, height);
                    for (boolean lowSide : new boolean[] { true, false }) {
                        BufferedImage image = lowSide ? startImage : endImage;
                        Rectangle2D square = HwtSquareHelper.square(STYLE, 0, part, lowSide, horizontal,
                                LENGTH, CROSS);
                        double[] corner = farCorner(square, lowSide, horizontal, rtl, width);
                        String what = orientation + " " + direction + " " + part + " low=" + lowSide;
                        assertTrue(inked(image, corner[0], corner[1]), "no square drawn at " + what);
                        // The same corner on the other side across the text is empty.
                        Rectangle2D mirrored = horizontal
                                ? new Rectangle2D.Double(square.getX(), CROSS - square.getMaxY(), SIZE, SIZE)
                                : new Rectangle2D.Double(CROSS - square.getMaxX(), square.getY(), SIZE, SIZE);
                        double[] other = farCorner(mirrored, lowSide, horizontal, rtl, width);
                        assertFalse(inked(image, other[0], other[1]), "square on the wrong side at " + what);
                    }
                }
            }
        }
    }

    @Test
    void partsWithoutSquareHaveNone() {
        assertFalse(HwtSquareHelper.hasSquare(CartouchePart.NONE));
        assertFalse(HwtSquareHelper.hasSquare(CartouchePart.FIRST));
        assertTrue(HwtSquareHelper.hasSquare(CartouchePart.SECOND));
        assertTrue(HwtSquareHelper.hasSquare(CartouchePart.THIRD));
    }

    @Test
    void squaresAreInTheCornersOfTheirEnds() {
        Rectangle2D bottomStart = HwtSquareHelper.square(STYLE, 0, CartouchePart.SECOND, true, true, LENGTH, CROSS);
        assertEquals(new Rectangle2D.Double(0, CROSS - SIZE, SIZE, SIZE), bottomStart);
        Rectangle2D topEnd = HwtSquareHelper.square(STYLE, 0, CartouchePart.THIRD, false, true, LENGTH, CROSS);
        assertEquals(new Rectangle2D.Double(LENGTH - SIZE, 0, SIZE, SIZE), topEnd);
    }

    @Test
    void obstacleIsTheSquareAndTheEndLine() {
        var obstacle = HwtSquareHelper.obstacle(STYLE, 0, CartouchePart.SECOND, true, true, LENGTH, CROSS);
        // Beyond the end line, and in the square.
        assertTrue(obstacle.contains(-1, 5));
        assertTrue(obstacle.contains(SIZE / 2, CROSS - SIZE / 2));
        // Above the square, along the end line, there is room.
        assertFalse(obstacle.contains(SIZE / 2, SIZE / 2));
        double smallMargin = CartoucheSizeHelper.computeCartouchePartLength(STYLE, CartoucheType.HWT,
                CartouchePart.FIRST);
        assertFalse(obstacle.contains(smallMargin + SIZE, CROSS - 1));
    }
}
