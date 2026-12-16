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

import java.awt.Point;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import jsesh.document.pictures.EmbeddedPictureList;
import jsesh.document.pictures.PictureRepository;
import jsesh.model.PictureParameters;
import jsesh.render.view.MDCView;

/// Clicks which act on a picture: the context menu and the double-click select
/// the picture under the mouse.
class JMDCEditorPictureClickTest {

    /// A 2:1 red rectangle.
    private static final byte[] RED = ("<svg xmlns='http://www.w3.org/2000/svg' width='200' height='100'>"
            + "<rect width='200' height='100' fill='red'/></svg>").getBytes(StandardCharsets.UTF_8);

    /// Two pictures side by side in a free zone.
    private static final String FREE = "%zone[layout=free](%picture[ref=pic1,x=0,y=0,width=400]"
            + "-%picture[ref=pic2,x=600,y=0,width=400])";

    private final JMDCEditor editor = new JMDCEditor();

    /// The pictures the commands would act on, at each activation.
    private final List<String> activated = new ArrayList<>();

    /// The pictures the commands would act on, at each context menu.
    private final List<String> menus = new ArrayList<>();

    JMDCEditorPictureClickTest() {
        EmbeddedPictureList pictures = new EmbeddedPictureList();
        pictures.add(RED, null);
        pictures.add(RED, null);
        editor.setPictureSource(new PictureRepository(pictures));
        editor.setPictureActivationHandler(e -> activated.add(pictureAtCaret()));
        // The provider returns null, so no menu is shown (it would need a screen).
        editor.setContextMenuProvider(e -> {
            menus.add(pictureAtCaret());
            return null;
        });
    }

    private String pictureAtCaret() {
        return editor.getWorkflow().pictures().getParametersAtCaret().map(PictureParameters::ref).orElse("");
    }

    /// A point of a view of the text, as a mouse position in the editor.
    ///
    /// @param fx the horizontal fraction of the view's width.
    /// @param path the child indices of the view.
    private Point mouseIn(double fx, int... path) {
        MDCView view = editor.getView();
        AffineTransform toRoot = new AffineTransform(view.getAffineTransform());
        for (int i : path) {
            Rectangle2D bounds = view.getSubViewBounds(i);
            view = view.getSubView(i);
            toRoot.translate(bounds.getMinX(), bounds.getMinY());
            toRoot.concatenate(view.getAffineTransform());
        }
        Point2D p = toRoot.transform(
                new Point2D.Double(fx * view.getInternalWidth(), 0.5 * view.getInternalHeight()), null);
        return new Point((int) Math.round(p.getX() * editor.getScale()), (int) Math.round(p.getY() * editor.getScale()));
    }

    private void click(Point p, int count, int modifiers) {
        editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_CLICKED, 0L,
                modifiers, p.x, p.y, count, false, MouseEvent.BUTTON1));
    }

    @Test
    void aDoubleClickActivatesThePictureUnderTheMouse() {
        editor.setMDCText(FREE);
        // The left half of the second picture: the cursor alone would give the first.
        click(mouseIn(0.2, 0, 0, 1), 2, 0);
        assertEquals(List.of("pic2"), activated);
        click(mouseIn(0.8, 0, 0, 0), 2, 0);
        assertEquals(List.of("pic2", "pic1"), activated);
    }

    @Test
    void aDoubleClickActivatesAPictureInALine() {
        editor.setMDCText("A1-%picture[ref=pic2,width=400]-A1");
        click(mouseIn(0.2, 1), 2, 0);
        assertEquals(List.of("pic2"), activated);
    }

    @Test
    void singleClicksAndShiftClicksActivateNothing() {
        editor.setMDCText(FREE);
        click(mouseIn(0.5, 0, 0, 0), 1, 0);
        click(mouseIn(0.5, 0, 0, 0), 2, InputEvent.SHIFT_DOWN_MASK);
        assertEquals(List.of(), activated);
    }

    @Test
    void aDoubleClickOnASignActivatesNothing() {
        editor.setMDCText("A1-%picture[ref=pic1,width=400]");
        click(mouseIn(0.5, 0), 2, 0);
        assertEquals(List.of(), activated);
    }

    @Test
    void aZoneHidesThePictureBehindIt() {
        editor.setMDCText("%zone[layout=free](%picture[ref=pic1,x=0,y=0,width=1000]-%zone[x=300,y=100](A1))");
        click(mouseIn(0.5, 0, 0, 1), 2, 0);
        assertEquals(List.of(), activated);
    }

    @Test
    void theContextMenuSelectsThePictureUnderTheMouse() {
        editor.setMDCText(FREE);
        editor.showContextMenu(mouseIn(0.2, 0, 0, 1));
        editor.showContextMenu(mouseIn(0.8, 0, 0, 0));
        assertEquals(List.of("pic2", "pic1"), menus);
        assertEquals(1, editor.getWorkflow().getSelectionAsHieroglyphicText().getNumberOfChildren());
    }

    @Test
    void aContextMenuOnASelectedPictureKeepsTheSelection() {
        editor.setMDCText("A1-%picture[ref=pic1,width=400]-A1");
        editor.getWorkflow().moves().selectAll();
        editor.showContextMenu(mouseIn(0.5, 1));
        assertEquals(3, editor.getWorkflow().getSelectionAsHieroglyphicText().getNumberOfChildren());
    }

    @Test
    void awayFromAPictureTheContextMenuOnlyMovesTheCursor() {
        editor.setMDCText("A1-A1-%picture[ref=pic1,width=400]");
        editor.showContextMenu(mouseIn(0.2, 0));
        assertFalse(editor.hasSelection());
        assertEquals(List.of(""), menus);
    }
}
