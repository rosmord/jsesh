/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Point;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import jsesh.document.pictures.EmbeddedPictureList;
import jsesh.document.pictures.PictureRepository;
import jsesh.model.MDCPosition;
import jsesh.render.draw.FreeItemLocator;
import jsesh.render.draw.FreeItemLocator.FreeItem;
import jsesh.render.view.MDCView;

/// Moving the items of a free zone with the mouse: a picture by dragging it, a
/// zone by dragging it with Alt (Option); Escape cancels.
class JMDCEditorFreeMoveTest {

    /// A 2:1 red rectangle.
    private static final byte[] RED = ("<svg xmlns='http://www.w3.org/2000/svg' width='200' height='100'>"
            + "<rect width='200' height='100' fill='red'/></svg>").getBytes(StandardCharsets.UTF_8);

    /// The picture (10 × 5 quadrats) at (0, 0), and a zone at (6, 3) over it.
    private static final String TEXT = "%zone[layout=free](%picture[ref=pic1,x=0,y=0,width=1000]"
            + "-%zone[x=600,y=300](A1))";

    private final JMDCEditor editor = new JMDCEditor();

    JMDCEditorFreeMoveTest() {
        EmbeddedPictureList pictures = new EmbeddedPictureList();
        pictures.add(RED, null);
        editor.setPictureSource(new PictureRepository(pictures));
    }

    /// A point of a view of the text, as a mouse position in the editor.
    ///
    /// @param fx the horizontal fraction of the view's width.
    /// @param fy the vertical fraction of the view's height.
    /// @param path the child indices of the view.
    private Point mouseIn(double fx, double fy, int... path) {
        MDCView view = editor.getView();
        AffineTransform toRoot = new AffineTransform(view.getAffineTransform());
        for (int i : path) {
            Rectangle2D bounds = view.getSubViewBounds(i);
            view = view.getSubView(i);
            toRoot.translate(bounds.getMinX(), bounds.getMinY());
            toRoot.concatenate(view.getAffineTransform());
        }
        Point2D p = toRoot.transform(new Point2D.Double(fx * view.getInternalWidth(), fy * view.getInternalHeight()),
                null);
        return new Point((int) Math.round(p.getX() * editor.getScale()), (int) Math.round(p.getY() * editor.getScale()));
    }

    private MDCEditorMouseAndFocusController controller() {
        return (MDCEditorMouseAndFocusController) Arrays.stream(editor.getMouseListeners())
                .filter(l -> l instanceof MDCEditorMouseAndFocusController).findFirst().orElseThrow();
    }

    private MouseEvent event(int id, Point p, int modifiers) {
        return new MouseEvent(editor, id, 0L, modifiers | InputEvent.BUTTON1_DOWN_MASK, p.x, p.y, 1, false,
                MouseEvent.BUTTON1);
    }

    /// Presses at `from`, drags to `to` in two steps, and releases.
    private void drag(Point from, Point to, int modifiers) {
        MouseListener l = controller();
        MouseMotionListener m = controller();
        l.mousePressed(event(MouseEvent.MOUSE_PRESSED, from, modifiers));
        m.mouseDragged(event(MouseEvent.MOUSE_DRAGGED, new Point((from.x + to.x) / 2, (from.y + to.y) / 2), modifiers));
        m.mouseDragged(event(MouseEvent.MOUSE_DRAGGED, to, modifiers));
        l.mouseReleased(event(MouseEvent.MOUSE_RELEASED, to, modifiers));
    }

    /// The change in percent of a quadrat for a move of `pixels`.
    private int percent(int pixels) {
        return (int) Math.round(pixels / editor.getScale() / editor.getJSeshStyle().geometry().percentUnit());
    }

    private String code() {
        return editor.getWorkflow().getMDCCode().replaceAll("\\s", "");
    }

    @Test
    void aPictureIsMovedByDraggingIt() {
        editor.setMDCText(TEXT);
        Point from = mouseIn(0.2, 0.2, 0, 0, 0);
        drag(from, new Point(from.x + 40, from.y + 20), 0);
        assertTrue(code().contains("%picture[ref=pic1,x=" + percent(40) + ",y=" + percent(20) + ",width=1000]"),
                code());
        // One step to undo.
        editor.getWorkflow().undo();
        assertTrue(code().contains("%picture[ref=pic1,x=0,y=0,width=1000]"), code());
    }

    @Test
    void aSimpleClickOnAPictureDoesNotMoveIt() {
        editor.setMDCText(TEXT);
        Point from = mouseIn(0.2, 0.2, 0, 0, 0);
        drag(from, new Point(from.x + 1, from.y + 1), 0);
        assertEquals(TEXT, code().replaceAll("-$", ""));
    }

    @Test
    void aZoneIsOnlyMovedWithAlt() {
        editor.setMDCText(TEXT);
        Point from = mouseIn(0.5, 0.5, 0, 0, 1);
        drag(from, new Point(from.x + 40, from.y), 0);
        assertEquals(TEXT, code().replaceAll("-$", ""), "without Alt, the drag selects");
        drag(from, new Point(from.x + 40, from.y), InputEvent.ALT_DOWN_MASK);
        assertTrue(code().contains("%zone[x=" + (600 + percent(40)) + ",y=300](A1)"), code());
    }

    @Test
    void inFreeMoveModeAZoneMovesWithoutAlt() {
        editor.setMDCText(TEXT);
        editor.setFreeMoveMode(true);
        Point from = mouseIn(0.5, 0.5, 0, 0, 1);
        drag(from, new Point(from.x + 40, from.y), 0);
        assertTrue(code().contains("%zone[x=" + (600 + percent(40)) + ",y=300](A1)"), code());
    }

    @Test
    void inFreeMoveModeDraggingElsewhereDoesNotSelect() {
        editor.setMDCText("A1-B1-%zone[layout=free](%picture[ref=pic1,x=0,y=0,width=1000])");
        editor.setFreeMoveMode(true);
        Point from = new Point(5, 5);
        drag(from, new Point(from.x + 200, from.y), 0);
        assertFalse(editor.getWorkflow().getCaret().hasSelection(), "no selection in free move mode");
    }

    @Test
    void theFreeMoveModeIsAProperty() {
        boolean[] seen = new boolean[1];
        editor.addPropertyChangeListener(JMDCEditor.FREE_MOVE_MODE_PROPERTY, e -> seen[0] = (Boolean) e.getNewValue());
        editor.setFreeMoveMode(true);
        assertTrue(seen[0]);
        assertTrue(editor.isFreeMoveMode());
        editor.setFreeMoveMode(false);
        assertFalse(seen[0]);
    }

    @Test
    void escapeCancelsTheMove() {
        editor.setMDCText(TEXT);
        Point from = mouseIn(0.2, 0.2, 0, 0, 0);
        MDCEditorMouseAndFocusController c = controller();
        c.mousePressed(event(MouseEvent.MOUSE_PRESSED, from, 0));
        c.mouseDragged(event(MouseEvent.MOUSE_DRAGGED, new Point(from.x + 40, from.y), 0));
        for (var k : editor.getKeyListeners()) {
            k.keyPressed(new KeyEvent(editor, KeyEvent.KEY_PRESSED, 0L, 0, KeyEvent.VK_ESCAPE,
                    KeyEvent.CHAR_UNDEFINED));
        }
        c.mouseDragged(event(MouseEvent.MOUSE_DRAGGED, new Point(from.x + 60, from.y), 0));
        c.mouseReleased(event(MouseEvent.MOUSE_RELEASED, new Point(from.x + 60, from.y), 0));
        assertEquals(TEXT, code().replaceAll("-$", ""));
    }

    @Test
    void positionsStayPositive() {
        editor.setMDCText(TEXT);
        Point from = mouseIn(0.2, 0.2, 0, 0, 0);
        drag(from, new Point(from.x - 100, from.y - 100), 0);
        assertTrue(code().contains("%picture[ref=pic1,x=0,y=0,width=1000]"), code());
    }

    @Test
    void inRightToLeftDraggingRightReducesX() {
        editor.setMDCText("%zone[layout=free,dir=rl,width=2000](%picture[ref=pic1,x=500,y=0,width=1000])");
        Point from = mouseIn(0.5, 0.5, 0, 0, 0);
        drag(from, new Point(from.x + 40, from.y), 0);
        assertTrue(code().contains("%picture[ref=pic1,x=" + (500 - percent(40)) + ",y=0,width=1000]"), code());
    }

    @Test
    void theZoneDrawnOnTopIsFoundFirst() {
        editor.setMDCText(TEXT);
        FreeItemLocator locator = new FreeItemLocator(editor.getView());
        Point onZone = mouseIn(0.5, 0.5, 0, 0, 1);
        FreeItem item = locator.itemAt(editor.toViewPoint(onZone)).orElseThrow();
        assertFalse(item.picture());
        assertEquals(MDCPosition.of(0, 0, 1), item.position());
        Point onPicture = mouseIn(0.1, 0.1, 0, 0, 0);
        assertTrue(locator.itemAt(editor.toViewPoint(onPicture)).orElseThrow().picture());
    }

    @Test
    void anItemOfANestedFreeZoneIsPreferred() {
        editor.setMDCText("%zone[layout=free](%zone[layout=free,x=100,y=100](%picture[ref=pic1,x=50,y=50,width=400]))");
        Point onPicture = mouseIn(0.5, 0.5, 0, 0, 0, 0, 0);
        FreeItem item = new FreeItemLocator(editor.getView()).itemAt(editor.toViewPoint(onPicture)).orElseThrow();
        assertEquals(MDCPosition.of(0, 0, 0, 0, 0), item.position());
        assertTrue(item.picture());
    }
}
