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

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import jsesh.document.HieroglyphicTextModel;
import jsesh.model.HieroglyphicText;
import jsesh.model.MDCPosition;
import jsesh.render.draw.CursorShape;
import jsesh.render.draw.TextGeometry;
import jsesh.render.draw.SelectionShape;
import jsesh.model.TextScope;
import jsesh.model.ZoneParameters;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.ui.editor.workflow.ZoneParametersPreview;

/// Editing in `%zone(...)`: vertical moves, the "insert zone" command, typing,
/// and the cursor and click geometry.
class JMDCEditorZoneTest {

    private static JMDCEditorWorkflow workflow(String mdc) throws Exception {
        HieroglyphicTextModel model = new HieroglyphicTextModel();
        model.setMDCCode(mdc);
        return new JMDCEditorWorkflow(model, code -> null);
    }

    private static MDCPosition pos(int... path) {
        return MDCPosition.of(path);
    }

    private static String code(JMDCEditorWorkflow w) {
        return w.getMDCCode().replaceAll("\\s", "");
    }

    @Test
    void upAndDownOutsideZonesAreUnchanged() throws Exception {
        String mdc = "A1-A2-!B1-B2-!C1";
        HieroglyphicText text = workflow(mdc).getHieroglyphicTextModel().getHieroglyphicText();
        for (int i = 0; i <= text.getNumberOfChildren(); i++) {
            JMDCEditorWorkflow w = workflow(mdc);
            w.moves().setCursor(pos(i));
            w.moves().down();
            assertEquals(text.getDownPosition(pos(i)), w.getCaret().getInsertPosition(), "down from " + i);
            w.moves().setCursor(pos(i));
            w.moves().up();
            assertEquals(text.getUpPosition(pos(i)), w.getCaret().getInsertPosition(), "up from " + i);
        }
    }

    /// Zone content: `0 |B1| 1 |!| 2 |B2| 3 |!| 4 |B3| 5`.
    @Test
    void upAndDownFollowTheLinesOfAZone() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(B1!B2!B3)-A2!C1");
        w.moves().setCursor(pos(1, 0, 3));
        w.moves().down();
        assertEquals(pos(1, 0, 4), w.getCaret().getInsertExactPosition());
        w.moves().up();
        assertEquals(pos(1, 0, 2), w.getCaret().getInsertExactPosition());
        w.moves().up();
        assertEquals(pos(1, 0, 0), w.getCaret().getInsertExactPosition());
    }

    @Test
    void upAndDownLeaveAZoneAtItsFirstAndLastLines() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(B1!B2)-A2!C1");
        // Last line of the zone: down goes to the next line of the text.
        w.moves().setCursor(pos(1, 0, 3));
        w.moves().down();
        assertEquals(pos(4), w.getCaret().getInsertExactPosition());
        // First line of the zone, on the first line of the text.
        w.moves().setCursor(pos(1, 0, 1));
        w.moves().up();
        assertEquals(pos(0), w.getCaret().getInsertExactPosition());
    }

    @Test
    void textFlowAtCaretFollowsTheEnclosingZones() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone[layout=columns](B1-%zone[dir=rl](C1))-A2");
        TextOrientation h = TextOrientation.HORIZONTAL;
        TextDirection lr = TextDirection.LEFT_TO_RIGHT;
        // Outside any zone: the fallbacks.
        w.moves().setCursor(pos(1));
        assertEquals(h, w.zones().getTextOrientationAtCaret(h));
        assertEquals(lr, w.zones().getTextDirectionAtCaret(lr));
        // In the column zone.
        w.moves().setCursor(pos(1, 0, 1));
        assertEquals(TextOrientation.VERTICAL, w.zones().getTextOrientationAtCaret(h));
        assertEquals(lr, w.zones().getTextDirectionAtCaret(lr));
        // In the nested zone: direction set there, orientation inherited from the outer zone.
        w.moves().setCursor(pos(1, 0, 1, 0, 1));
        assertEquals(TextOrientation.VERTICAL, w.zones().getTextOrientationAtCaret(h));
        assertEquals(TextDirection.RIGHT_TO_LEFT, w.zones().getTextDirectionAtCaret(lr));
    }

    /// Arrows are logical: forward/backward in the text order, whatever the
    /// direction of the zones. `A1-%zone[dir=rl](B1-B2)-A2`: zone content gaps
    /// `(1,0,0)` to `(1,0,2)`; `(1)` is before the zone, `(2)` after it.
    @Test
    void forwardAndBackwardIgnoreTheDirectionOfZones() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone[dir=rl](B1-B2)-A2");
        w.moves().setCursor(pos(1));
        w.moves().next();
        assertEquals(pos(1, 0, 0), w.getCaret().getInsertExactPosition());
        w.moves().next();
        assertEquals(pos(1, 0, 1), w.getCaret().getInsertExactPosition());
        w.moves().next();
        w.moves().next();
        assertEquals(pos(2), w.getCaret().getInsertExactPosition());
        w.moves().previous();
        assertEquals(pos(1, 0, 2), w.getCaret().getInsertExactPosition());
    }

    @Test
    void forwardAndBackwardInAZoneWithTheSameDirection() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(B1-B2)-A2");
        w.moves().setCursor(pos(1));
        w.moves().next();
        assertEquals(pos(1, 0, 0), w.getCaret().getInsertExactPosition());
        w.moves().setCursor(pos(1, 0, 2));
        w.moves().next();
        assertEquals(pos(2), w.getCaret().getInsertExactPosition());
    }

    @Test
    void theSelectionIsPutInAZone() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-A2-A3");
        w.moves().setCursor(pos(1));
        w.moves().setMark(pos(3));
        assertTrue(w.zones().add());
        assertEquals("A1-%zone(A2-A3)", code(w));
        assertEquals(pos(1, 0, 2), w.getCaret().getInsertExactPosition());
        w.undo();
        assertEquals("A1-A2-A3", code(w));
    }

    @Test
    void anEmptyZoneIsInsertedWithoutSelection() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-A2");
        w.moves().setCursor(pos(1));
        assertTrue(w.zones().add());
        assertEquals("A1-%zone()-A2", code(w));
        assertEquals(pos(1, 0, 0), w.getCaret().getInsertExactPosition());
    }

    @Test
    void aZoneCanBeInsertedWithParameters() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-A2");
        w.moves().setCursor(pos(1));
        ZoneParameters p = ZoneParameters.DEFAULT.withFrame(true).withWidth(1200);
        assertTrue(w.zones().add(p));
        assertEquals(Optional.of(p), w.zones().getParametersAtCaret());
        assertEquals(pos(1, 0, 0), w.getCaret().getInsertExactPosition());
    }

    @Test
    void keptPreviewsMakeOneUndoStep() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(A2-A3)-A4");
        // Forget the loading of the text, which can be undone.
        w.getHieroglyphicTextModel().setClean();
        assertTrue(w.zones().previewParametersAtCaret().isEmpty());
        w.moves().setCursor(pos(1, 0, 1));
        ZoneParametersPreview preview = w.zones().previewParametersAtCaret().orElseThrow();
        preview.apply(ZoneParameters.FREE);
        preview.apply(ZoneParameters.DEFAULT.withFrame(true));
        // Nothing is left of the zones made for the free layout.
        assertEquals("A1-%zone[frame](A2-A3)-A4", code(w));
        assertEquals(pos(1, 0, 1), w.getCaret().getInsertExactPosition());
        w.undo();
        assertEquals("A1-%zone(A2-A3)-A4", code(w));
        assertFalse(w.canUndo());
    }

    @Test
    void cancelledPreviewsLeaveNoTrace() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(A2-A3)-A4");
        // Forget the loading of the text, which can be undone.
        w.getHieroglyphicTextModel().setClean();
        w.moves().setCursor(pos(1, 0, 1));
        w.getCaret().setMarkPosition(pos(1, 0, 2));
        ZoneParametersPreview preview = w.zones().previewParametersAtCaret().orElseThrow();
        preview.apply(ZoneParameters.FREE);
        preview.cancel();
        assertEquals("A1-%zone(A2-A3)-A4", code(w));
        assertEquals(pos(1, 0, 1), w.getCaret().getInsertExactPosition());
        assertEquals(pos(1, 0, 2), w.getCaret().getMark().getPosition());
        assertFalse(w.canUndo());
        assertFalse(w.canRedo());
        assertFalse(w.mustSave());
    }

    @Test
    void theParametersOfTheEnclosingZoneCanBeChanged() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(A2-A3)-A4");
        assertEquals(Optional.empty(), w.zones().getParametersAtCaret());
        w.moves().setCursor(pos(1, 0, 1));
        ZoneParameters p = ZoneParameters.DEFAULT.withFrame(true);
        assertTrue(w.zones().setParametersAtCaret(p));
        assertEquals(Optional.of(p), w.zones().getParametersAtCaret());
        assertEquals(pos(1, 0, 1), w.getCaret().getInsertExactPosition());
        assertEquals("A1-%zone[frame](A2-A3)-A4", code(w));
        w.undo();
        w.moves().setCursor(pos(1, 0, 1));
        assertEquals(Optional.of(ZoneParameters.DEFAULT), w.zones().getParametersAtCaret());
        assertEquals("A1-%zone(A2-A3)-A4", code(w));
    }

    @Test
    void unwrappingAZonePutsItsContentInItsParent() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone[frame](A2-A3!A4)-A5");
        w.moves().setCursor(pos(1, 0, 1));
        assertTrue(w.zones().unwrap());
        assertEquals("A1-A2-A3-!A4-A5", code(w));
        // Still between A2 and A3.
        assertEquals(pos(2), w.getCaret().getInsertExactPosition());
        assertEquals(Optional.empty(), w.zones().getParametersAtCaret());
        w.undo();
        assertEquals("A1-%zone[frame](A2-A3-!A4)-A5", code(w));
    }

    @Test
    void wrappingThenUnwrappingGivesTheTextBack() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-A2-A3");
        w.moves().setCursor(pos(1));
        w.moves().setMark(pos(3));
        assertTrue(w.zones().add());
        assertTrue(w.zones().unwrap());
        assertEquals("A1-A2-A3", code(w));
        assertEquals(pos(3), w.getCaret().getInsertExactPosition());
    }

    @Test
    void onlyTheInnermostZoneIsUnwrapped() throws Exception {
        JMDCEditorWorkflow w = workflow("%zone(A1-%zone(A2-A3)-A4)");
        w.moves().setCursor(pos(0, 0, 1, 0, 2));
        assertTrue(w.zones().unwrap());
        assertEquals("%zone(A1-A2-A3-A4)", code(w));
        assertEquals(pos(0, 0, 3), w.getCaret().getInsertExactPosition());
    }

    @Test
    void anEmptyZoneIsUnwrappedToNothing() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone()-A2");
        w.moves().setCursor(pos(1, 0, 0));
        assertTrue(w.zones().unwrap());
        assertEquals("A1-A2", code(w));
        assertEquals(pos(1), w.getCaret().getInsertExactPosition());
    }

    @Test
    void aZoneIsUnwrappedFromACartoucheInIt() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(B1-<-C1-C2->)");
        // In the cartouche, the second item of the zone.
        w.moves().setCursor(pos(1, 0, 1, 0, 0, 0, 1));
        assertTrue(w.zones().unwrap());
        assertEquals("A1-B1-<-C1-C2->", code(w));
        assertEquals(pos(2, 0, 0, 0, 1), w.getCaret().getInsertExactPosition());
    }

    @Test
    void outsideAZoneThereIsNothingToUnwrap() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(A2)");
        w.moves().setCursor(pos(1));
        assertFalse(w.zones().unwrap());
        assertEquals("A1-%zone(A2)", code(w));
    }

    @Test
    void zonesCanBeNested() throws Exception {
        JMDCEditorWorkflow w = workflow("%zone(A1-A2)");
        w.moves().setCursor(pos(0, 0, 1));
        w.moves().setMark(pos(0, 0, 2));
        assertTrue(w.zones().add());
        assertEquals("%zone(A1-%zone(A2))", code(w));
    }

    @Test
    void noZoneInACartouche() throws Exception {
        JMDCEditorWorkflow w = workflow("<-A1->");
        w.moves().setCursor(pos(0, 0, 0, 0, 0, 1));
        assertFalse(w.zones().add());
        assertEquals("<-A1->", code(w));
    }

    @Test
    void typingInsideAZone() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(B1)");
        w.moves().setCursor(pos(1, 0, 1));
        w.insertSpace();
        assertTrue(code(w).startsWith("A1-%zone(B1-"), code(w));
        assertTrue(code(w).endsWith(")"), code(w));
    }

    // ---- geometry ----

    private final JMDCEditor editor = new JMDCEditor();

    private TextGeometry geometry(String mdc) {
        editor.setMDCText(mdc);
        return new TextGeometry(editor.getView(), editor.getJSeshStyle());
    }

    @Test
    void theCursorIsDrawnInsideAZone() {
        TextGeometry geometry = geometry("A1-%zone(B1!B2)-A2");
        for (int i = 0; i <= 3; i++) {
            assertTrue(geometry.cursorAt(pos(1, 0, i)).isPresent(), "gap " + i);
        }
        // On two different lines.
        double first = geometry.cursorAt(pos(1, 0, 0)).get().bounds().getMinY();
        double last = geometry.cursorAt(pos(1, 0, 3)).get().bounds().getMinY();
        assertTrue(last > first, first + " / " + last);
    }

    @Test
    void aClickInAZoneGoesInsideIt() {
        TextGeometry geometry = geometry("A1-%zone(B1-B2!B3)-A2");
        for (int i : new int[] { 1, 3 }) {
            CursorShape cursor = geometry.cursorAt(pos(1, 0, i)).get();
            Line2D line = cursor.lines().get(0);
            Point2D middle = new Point2D.Double((line.getX1() + line.getX2()) / 2 + 1,
                    (line.getY1() + line.getY2()) / 2);
            assertEquals(pos(1, 0, i), geometry.positionAt(middle), "gap " + i);
        }
    }

    /// A point just after the cursor at a position: on the item which
    /// follows it.
    private static Point2D justAfterCursor(TextGeometry geometry, MDCPosition position) {
        Line2D line = geometry.cursorAt(position).get().lines().get(0);
        return new Point2D.Double((line.getX1() + line.getX2()) / 2 + 1, (line.getY1() + line.getY2()) / 2);
    }

    @Test
    void aClickReachesAZoneOfAFreeZonePlacedAboveAnEarlierItem() {
        // The first zone is lower than the second one: the order of the
        // items of a free zone says nothing about their place.
        TextGeometry geometry = geometry("%zone[layout=free](%zone[x=0,y=500](A1)-%zone[x=500,y=0](B1-C1))");
        MDCPosition inSecond = pos(0, 0, 1, 0, 0);
        assertEquals(inSecond, geometry.positionAt(justAfterCursor(geometry, inSecond)));
    }

    @Test
    void aClickOnOverlappingZonesGoesToTheOneOnTop() {
        // The second zone is drawn over the first one.
        TextGeometry geometry = geometry("%zone[layout=free](%zone[x=0,y=0](A1-A1)-%zone[x=0,y=0](B1))");
        MDCPosition inSecond = pos(0, 0, 1, 0, 0);
        assertEquals(inSecond, geometry.positionAt(justAfterCursor(geometry, inSecond)));
    }

    @Test
    void theViewFollowsEditsInsideAZone() {
        editor.setMDCText("A1-%zone(B1)");
        editor.getWorkflow().moves().setCursor(pos(1, 0, 1));
        editor.getWorkflow().insertSpace();
        jsesh.render.view.MDCView zone = editor.getView().getSubView(1);
        assertEquals(2, zone.getFirstSubView().getNumberOfSubviews());
        editor.getWorkflow().undo();
        assertEquals(1, editor.getView().getSubView(1).getFirstSubView().getNumberOfSubviews());
    }

    @Test
    void aSelectionOnTwoLinesOfAZoneIsTwoAreas() {
        TextGeometry geometry = geometry("%zone(B1!B2)");
        SelectionShape shape = geometry.selection(TextScope.of(0, 0), 0, 3);
        assertEquals(2, shape.areas().size(), shape.toString());
    }

    @Test
    void selectCurrentZoneSelectsItsWholeContent() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(B1-B2)-A2");
        w.moves().setCursor(pos(1, 0, 1));
        assertTrue(w.zones().selectCurrent());
        assertEquals(pos(1, 0, 0), w.getCaret().getInsertExactPosition());
        assertEquals(pos(1, 0, 2), w.getCaret().getMark().getPosition());
    }

    @Test
    void moveToParentZoneGoesJustBeforeTheZone() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(B1-%zone(C1)-B2)-A2");
        w.moves().setCursor(pos(1, 0, 1, 0, 1));
        assertTrue(w.zones().moveToParent());
        assertEquals(pos(1, 0, 1), w.getCaret().getInsertExactPosition());
        assertTrue(w.zones().moveToParent());
        assertEquals(pos(1), w.getCaret().getInsertExactPosition());
        assertFalse(w.zones().moveToParent());
        assertFalse(w.zones().selectCurrent());
        assertTrue(w.zones().getCurrent().isEmpty());
    }
}
