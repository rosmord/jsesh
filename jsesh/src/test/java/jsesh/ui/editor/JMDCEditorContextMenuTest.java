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
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;

import org.junit.jupiter.api.Test;

import jsesh.document.HieroglyphicTextModel;
import jsesh.model.MDCPosition;
import jsesh.model.TextScope;

/// The context menu of the editor: what a right-click does to the cursor and
/// the selection, and the test of a sign for the sign commands.
///
/// The provider returns null, so no menu is shown (which would need a screen).
class JMDCEditorContextMenuTest {

    private final JMDCEditor editor = new JMDCEditor();
    private int calls;

    private JMDCEditor withProvider(String mdc) {
        editor.setMDCText(mdc);
        editor.setContextMenuProvider(e -> {
            calls++;
            return null;
        });
        return editor;
    }

    /// The middle of the top-level item `i`, as a mouse position.
    private Point middleOf(int i) {
        Rectangle2D b = editor.getView().getSubViewBounds(i);
        return new Point((int) (b.getCenterX() * editor.getScale()), (int) (b.getCenterY() * editor.getScale()));
    }

    private void press(Point p, int button, int modifiers, boolean popupTrigger) {
        editor.dispatchEvent(new MouseEvent(editor, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(),
                modifiers, p.x, p.y, 1, popupTrigger, button));
    }

    private MDCPosition insert() {
        return editor.getWorkflow().getCaret().getInsertPosition();
    }

    @Test
    void rightClickOutsideTheSelectionMovesTheCursor() {
        withProvider("A1-G17-N35-D21");
        editor.getWorkflow().moves().setCursor(new MDCPosition(0));
        editor.getWorkflow().moves().setMark(new MDCPosition(1));
        editor.showContextMenu(middleOf(3));
        assertEquals(1, calls);
        assertFalse(editor.hasSelection());
        assertTrue(insert().getIndex() >= 3);
    }

    @Test
    void rightClickInsideTheSelectionKeepsIt() {
        withProvider("A1-G17-N35-D21");
        editor.getWorkflow().moves().setCursor(new MDCPosition(0));
        editor.getWorkflow().moves().setMark(new MDCPosition(4));
        editor.showContextMenu(middleOf(1));
        assertEquals(1, calls);
        assertTrue(editor.hasSelection());
    }

    /// The middle of a view, as a mouse position (as in `JMDCEditorMouseTest`).
    ///
    /// @param path the child indices of the view.
    private Point middleOfView(int... path) {
        jsesh.render.view.MDCView view = editor.getView();
        java.awt.geom.AffineTransform toRoot = new java.awt.geom.AffineTransform(view.getAffineTransform());
        for (int i : path) {
            Rectangle2D bounds = view.getSubViewBounds(i);
            view = view.getSubView(i);
            toRoot.translate(bounds.getMinX(), bounds.getMinY());
            toRoot.concatenate(view.getAffineTransform());
        }
        java.awt.geom.Point2D p = toRoot.transform(
                new java.awt.geom.Point2D.Double(view.getInternalWidth() / 2, view.getInternalHeight() / 2), null);
        return new Point((int) Math.round(p.getX() * editor.getScale()),
                (int) Math.round(p.getY() * editor.getScale()));
    }

    @Test
    void rightClickInsideASelectionInAZoneKeepsIt() {
        withProvider("A1-%zone(B1-B2-B3)-A2");
        TextScope zone = TextScope.of(1, 0);
        editor.getWorkflow().moves().setCursor(zone.positionAt(0));
        editor.getWorkflow().moves().setMark(zone.positionAt(3));
        assertTrue(editor.hasSelection());
        editor.showContextMenu(middleOfView(1, 0, 1));
        assertEquals(1, calls);
        assertTrue(editor.hasSelection(), "the selection in the zone is kept");
    }

    @Test
    void withAContextMenuTheRightButtonNoLongerExtendsTheSelection() {
        withProvider("A1-G17-N35-D21");
        editor.getWorkflow().moves().setCursor(new MDCPosition(0));
        press(middleOf(3), MouseEvent.BUTTON3, InputEvent.BUTTON3_DOWN_MASK, true);
        assertEquals(1, calls);
        assertFalse(editor.hasSelection());
    }

    @Test
    void shiftClickStillExtendsTheSelection() {
        withProvider("A1-G17-N35-D21");
        editor.getWorkflow().moves().setCursor(new MDCPosition(0));
        press(middleOf(3), MouseEvent.BUTTON1, InputEvent.BUTTON1_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK, false);
        assertEquals(0, calls);
        assertTrue(editor.hasSelection());
    }

    @Test
    void withoutAContextMenuTheRightButtonExtendsTheSelection() {
        editor.setMDCText("A1-G17-N35-D21");
        editor.getWorkflow().moves().setCursor(new MDCPosition(0));
        press(middleOf(3), MouseEvent.BUTTON3, InputEvent.BUTTON3_DOWN_MASK, true);
        assertTrue(editor.hasSelection());
    }

    private static JMDCEditorWorkflow workflow(String mdc) throws Exception {
        HieroglyphicTextModel model = new HieroglyphicTextModel();
        model.setMDCCode(mdc);
        return new JMDCEditorWorkflow(model, code -> null);
    }

    @Test
    void aSignBeforeTheCursor() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-G17");
        w.moves().setCursor(new MDCPosition(2));
        assertTrue(w.signs().hasSignAtCaret());
        w.moves().setCursor(new MDCPosition(0));
        assertFalse(w.signs().hasSignAtCaret());
    }

    @Test
    void noSignInAnEmptyText() throws Exception {
        JMDCEditorWorkflow w = workflow("");
        assertFalse(w.signs().hasSignAtCaret());
    }

    @Test
    void aSignInTheSelection() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-G17");
        w.moves().setCursor(new MDCPosition(0));
        w.moves().setMark(new MDCPosition(2));
        assertTrue(w.signs().hasSignAtCaret());
    }
}
