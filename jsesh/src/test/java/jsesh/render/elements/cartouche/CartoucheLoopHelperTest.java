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

import java.awt.geom.CubicCurve2D;
import java.awt.geom.Path2D;

import org.junit.jupiter.api.Test;

import jsesh.render.style.CartoucheSizeHelper;
import jsesh.render.style.JSeshStyle;
import jsesh.sharedvocabulary.CartouchePart;
import jsesh.sharedvocabulary.CartoucheType;

public class CartoucheLoopHelperTest {

    private static final JSeshStyle STYLE = JSeshStyle.DEFAULT;
    private static final double EPSILON = 1e-9;

    private static double part(CartouchePart p) {
        return CartoucheSizeHelper.computeCartouchePartLength(STYLE, CartoucheType.CARTOUCHE, p);
    }

    @Test
    void horizontalLoopsStartOnTheirChords() {
        double halfLine = STYLE.geometry().cartoucheLineWidth() / 2;
        CubicCurve2D start = CartoucheLoopHelper.curve(STYLE, CartoucheType.CARTOUCHE, CartouchePart.FIRST, true, true, 100, 24);
        assertEquals(part(CartouchePart.FIRST), start.getX1(), EPSILON);
        assertEquals(part(CartouchePart.FIRST), start.getX2(), EPSILON);
        assertEquals(halfLine, start.getY1(), EPSILON);
        assertEquals(24 - halfLine, start.getY2(), EPSILON);
        // The loop bulges towards the start of the cartouche.
        assertTrue(start.getCtrlX1() < start.getX1());

        CubicCurve2D end = CartoucheLoopHelper.curve(STYLE, CartoucheType.CARTOUCHE, CartouchePart.SECOND, false, true, 100, 24);
        assertEquals(100 - part(CartouchePart.SECOND), end.getX1(), EPSILON);
        assertTrue(end.getCtrlX1() > 100 - halfLine - STYLE.geometry().cartoucheLineWidth());
    }

    @Test
    void verticalLoopsAreTheTransposeOfHorizontalOnes() {
        CubicCurve2D h = CartoucheLoopHelper.curve(STYLE, CartoucheType.CARTOUCHE, CartouchePart.SECOND, true, true, 100, 24);
        CubicCurve2D v = CartoucheLoopHelper.curve(STYLE, CartoucheType.CARTOUCHE, CartouchePart.SECOND, true, false, 100, 24);
        // Same chord position and depth, the cross axis is x, and runs the other way.
        assertEquals(h.getX1(), v.getY1(), EPSILON);
        assertEquals(h.getCtrlX1(), v.getCtrlY1(), EPSILON);
        assertEquals(h.getY1(), 24 - v.getX1(), EPSILON);
    }

    @Test
    void outsideDoesNotIncludeTheChord() {
        CubicCurve2D start = CartoucheLoopHelper.curve(STYLE, CartoucheType.CARTOUCHE, CartouchePart.FIRST, true, true, 100, 24);
        Path2D outside = CartoucheLoopHelper.outside(start, true, true);
        double chord = start.getX1();
        // Inside the cartouche, next to the chord: not in the obstacle.
        assertFalse(outside.contains(chord + 1, 12));
        // Beyond the loop: in the obstacle.
        assertTrue(outside.contains(-5, 12));
        // Middle of the bulge, outside the curve.
        assertTrue(outside.contains(0.1, 12));
    }

    @Test
    void circularEnclosureLoopsHaveNoDoubleLine() {
        double halfLine = STYLE.geometry().cartoucheLineWidth() / 2;
        double loop = CartoucheSizeHelper.computeCartouchePartLength(STYLE, CartoucheType.CIRCULAR_ENCLOSURE,
                CartouchePart.SECOND);
        CubicCurve2D start = CartoucheLoopHelper.curve(STYLE, CartoucheType.CIRCULAR_ENCLOSURE, CartouchePart.SECOND, true,
                true, 100, 24);
        assertEquals(loop, start.getX1(), EPSILON);
        assertEquals(halfLine - STYLE.geometry().cartoucheLoopLength() / 3, start.getCtrlX1(), EPSILON);
    }
}
