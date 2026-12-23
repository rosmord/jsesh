/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.render.draw;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import org.junit.jupiter.api.Test;

import jsesh.render.draw.FreeItemLocator.FreeItem;
import jsesh.render.view.MDCView;
import jsesh.ui.editor.JMDCEditor;

/// Locating the zones of a free zone turned by `rotation`: the clicks follow
/// the turned zone, not the box around it.
class RotatedZoneLocationTest {

    private static final double EPSILON = 1e-6;

    private final JMDCEditor editor = new JMDCEditor();

    /// The placed content of the free zone of `%zone[layout=free](...)`.
    private PlacedView freeContent(String mdc) {
        editor.setMDCText(mdc);
        return PlacedView.root(editor.getView()).follow(new int[] { 0, 0 }).orElseThrow();
    }

    @Test
    void theCentreOfATurnedZoneIsFound() {
        PlacedView content = freeContent("%zone[layout=free](%zone[x=100,y=100,rotation=45](A1-B1-C1))");
        Rectangle2D box = content.childBounds(0);
        Point2D centre = content.toRoot(new Point2D.Double(box.getCenterX(), box.getCenterY()));
        FreeItem item = new FreeItemLocator(editor.getView()).itemAt(centre).orElseThrow();
        assertArrayEquals(new int[] { 0, 0, 0 }, item.position().getPath());
    }

    @Test
    void theCornersOfTheBoxAroundATurnedZoneAreOutsideIt() {
        PlacedView content = freeContent("%zone[layout=free](%zone[x=100,y=100,rotation=45](A1-B1-C1))");
        Rectangle2D box = content.childBounds(0);
        Point2D corner = content.toRoot(new Point2D.Double(box.getMinX() + 1, box.getMinY() + 1));
        assertTrue(new FreeItemLocator(editor.getView()).itemAt(corner).isEmpty());
    }

    @Test
    void theTurnedZoneIsPlacedInItsBox() {
        PlacedView content = freeContent("%zone[layout=free](%zone[x=100,y=100,rotation=90](A1-B1-C1))");
        PlacedView zone = content.child(0).orElseThrow();
        MDCView view = zone.view();
        Rectangle2D box = content.toRoot(content.childBounds(0));
        // Turned by 90° clockwise, the top-left corner of the zone goes to the
        // top-right corner of its box.
        Point2D topLeft = zone.toRoot(new Point2D.Double(0, 0));
        assertEquals(box.getMaxX(), topLeft.getX(), EPSILON);
        assertEquals(box.getMinY(), topLeft.getY(), EPSILON);
        Point2D bottomRight = zone.toRoot(new Point2D.Double(view.getWidth(), view.getHeight()));
        assertEquals(box.getMinX(), bottomRight.getX(), EPSILON);
        assertEquals(box.getMaxY(), bottomRight.getY(), EPSILON);
    }
}
