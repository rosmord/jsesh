/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor;

import static jsesh.ui.editor.workflow.CartoucheFlagState.MIXED;
import static jsesh.ui.editor.workflow.CartoucheFlagState.NONE;
import static jsesh.ui.editor.workflow.CartoucheFlagState.OFF;
import static jsesh.ui.editor.workflow.CartoucheFlagState.ON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import jsesh.ui.editor.workflow.CartoucheEditing;
import jsesh.document.HieroglyphicTextModel;
import jsesh.model.MDCPosition;

/// Making the cartouches fill their tab cell (`<-ra->[fill]`) from the editor.
class JMDCEditorCartoucheFillTest {

    private static JMDCEditorWorkflow workflow(String mdc) throws Exception {
        HieroglyphicTextModel model = new HieroglyphicTextModel();
        model.setMDCCode(mdc);
        return new JMDCEditorWorkflow(model, code -> null);
    }

    private static MDCPosition p(int... path) {
        return MDCPosition.of(path);
    }

    @Test
    void theCursorInACartoucheChangesIt() throws Exception {
        JMDCEditorWorkflow w = workflow("X1-<-A1-B1->-C1");
        w.moves().setCursor(p(1, 0, 0, 0, 1));
        assertEquals(OFF, w.cartouches().getFillAtCaret());
        assertTrue(w.cartouches().setFillAtCaret(true));
        assertEquals("X1-<-A1-B1->[fill]-C1", w.getMDCCode());
        assertEquals(ON, w.cartouches().getFillAtCaret());
        // The cursor has not moved.
        assertEquals(p(1, 0, 0, 0, 1), w.getCaret().getInsertExactPosition());
        assertTrue(w.cartouches().setFillAtCaret(false));
        assertEquals("X1-<-A1-B1->-C1", w.getMDCCode());
    }

    @Test
    void theCursorJustAfterACartoucheChangesIt() throws Exception {
        JMDCEditorWorkflow w = workflow("X1-<-A1-B1->-C1");
        w.moves().setCursor(p(2));
        assertEquals(OFF, w.cartouches().getFillAtCaret());
        assertTrue(w.cartouches().setFillAtCaret(true));
        assertEquals("X1-<-A1-B1->[fill]-C1", w.getMDCCode());
        assertEquals(p(2), w.getCaret().getInsertExactPosition());
        assertEquals(ON, w.cartouches().getFillAtCaret());
    }

    @Test
    void theCursorJustAfterACartoucheInAZoneChangesIt() throws Exception {
        JMDCEditorWorkflow w = workflow("%zone(%tab-<-A1->-%tab-B1)");
        w.moves().setCursor(p(0, 0, 2));
        assertTrue(w.cartouches().setFillAtCaret(true));
        assertEquals("%zone(%tab-<-A1->[fill]-%tab-B1)", w.getMDCCode().replaceAll("\\s", ""));
    }

    @Test
    void theCursorJustBeforeACartoucheDoesNothing() throws Exception {
        JMDCEditorWorkflow w = workflow("X1-<-A1->");
        w.moves().setCursor(p(1));
        assertEquals(NONE, w.cartouches().getFillAtCaret());
    }

    @Test
    void theChangeCanBeUndone() throws Exception {
        JMDCEditorWorkflow w = workflow("<-A1->");
        w.moves().setCursor(p(0, 0, 0, 0, 1));
        w.cartouches().setFillAtCaret(true);
        w.undo();
        assertEquals("<-A1->", w.getMDCCode());
        w.redo();
        assertEquals("<-A1->[fill]", w.getMDCCode());
    }

    @Test
    void aSelectionChangesAllTheCartouchesItContains() throws Exception {
        JMDCEditorWorkflow w = workflow("<-A1->-B1-<-C1->[fill]-<-D1->");
        w.moves().setCursor(p(0));
        w.moves().setMark(p(4));
        assertEquals(MIXED, w.cartouches().getFillAtCaret());
        assertTrue(w.cartouches().setFillAtCaret(true));
        assertEquals("<-A1->[fill]-B1-<-C1->[fill]-<-D1->[fill]", w.getMDCCode());
        assertEquals(ON, w.cartouches().getFillAtCaret());
        // The selection is kept.
        assertTrue(w.getCaret().hasSelection());
    }

    @Test
    void itWorksInAZone() throws Exception {
        JMDCEditorWorkflow w = workflow("%zone(%tab-<-A1->-%tab-B1!%tab-<-C1-D1->-%tab-B1)");
        w.moves().setCursor(p(0, 0, 0));
        w.moves().setMark(p(0, 0, 9));
        assertTrue(w.cartouches().setFillAtCaret(true));
        assertEquals(2, w.getMDCCode().split("\\[fill\\]", -1).length - 1);
    }

    @Test
    void thereIsNothingToChangeWithoutACartouche() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1-<-C1->");
        w.moves().setCursor(p(1));
        assertEquals(NONE, w.cartouches().getFillAtCaret());
        assertFalse(w.cartouches().setFillAtCaret(true));
        assertEquals("A1-B1-<-C1->", w.getMDCCode());
    }

    @Test
    void aCartoucheWithOtherSignsInItsQuadratCannotFill() throws Exception {
        JMDCEditorWorkflow w = workflow("<-A1->*B1");
        w.moves().setCursor(p(0));
        w.moves().setMark(p(1));
        assertEquals(NONE, w.cartouches().getFillAtCaret());
        assertFalse(w.cartouches().setFillAtCaret(true));
    }

    @Test
    void kernCanBeTurnedOffAndOn() throws Exception {
        JMDCEditorWorkflow w = workflow("X1-<-A1-B1->-C1");
        w.moves().setCursor(p(1, 0, 0, 0, 1));
        // On by default.
        assertEquals(ON, w.cartouches().getKernAtCaret());
        assertTrue(w.cartouches().setKernAtCaret(false));
        assertEquals("X1-<-A1-B1->[kern=no]-C1", w.getMDCCode());
        assertEquals(OFF, w.cartouches().getKernAtCaret());
        assertEquals(p(1, 0, 0, 0, 1), w.getCaret().getInsertExactPosition());
        assertTrue(w.cartouches().setKernAtCaret(true));
        assertEquals("X1-<-A1-B1->-C1", w.getMDCCode());
    }

    @Test
    void kernAndFillAreIndependent() throws Exception {
        JMDCEditorWorkflow w = workflow("X1-<-A1-B1->-C1");
        w.moves().setCursor(p(2));
        assertTrue(w.cartouches().setFillAtCaret(true));
        assertTrue(w.cartouches().setKernAtCaret(false));
        assertEquals("X1-<-A1-B1->[fill,kern=no]-C1", w.getMDCCode());
        assertTrue(w.cartouches().setFillAtCaret(false));
        assertEquals("X1-<-A1-B1->[kern=no]-C1", w.getMDCCode());
        assertEquals(OFF, w.cartouches().getKernAtCaret());
    }

    @Test
    void kernHasNoCartoucheToChange() throws Exception {
        JMDCEditorWorkflow w = workflow("X1-C1");
        w.moves().setCursor(p(1));
        assertEquals(NONE, w.cartouches().getKernAtCaret());
        assertFalse(w.cartouches().setKernAtCaret(false));
    }

    @Test
    void hwtSquareSizeCanBeChangedAndUndone() throws Exception {
        JMDCEditorWorkflow w = workflow("X1-<h2-A1-h3>-C1");
        w.moves().setCursor(p(1, 0, 0, 0, 1));
        assertEquals(0, w.cartouches().getHwtSquareAtCaret());
        assertTrue(w.cartouches().setHwtSquareAtCaret(30));
        assertEquals("X1-<h2-A1-h3>[square=30]-C1", w.getMDCCode());
        assertEquals(30, w.cartouches().getHwtSquareAtCaret());
        assertTrue(w.cartouches().setHwtSquareAtCaret(0));
        assertEquals("X1-<h2-A1-h3>-C1", w.getMDCCode());
    }

    @Test
    void hwtSquareSizeIgnoresOtherCartouches() throws Exception {
        JMDCEditorWorkflow w = workflow("X1-<-A1-B1->-C1");
        w.moves().setCursor(p(2));
        assertEquals(CartoucheEditing.HWT_SQUARE_NONE, w.cartouches().getHwtSquareAtCaret());
        assertFalse(w.cartouches().setHwtSquareAtCaret(30));
    }
}
