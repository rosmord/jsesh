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

import java.util.List;

import org.junit.jupiter.api.Test;

import jsesh.document.HieroglyphicTextModel;
import jsesh.glyphs.possibilities.PossibilitiesList;
import jsesh.model.CaretGranularity;
import jsesh.model.MDCPosition;

/// What [jsesh.ui.editor.workflow.CaretMoves] resets: a move of the cursor
/// removes the selection and ends the grouping being typed; extending the
/// selection keeps the mark.
class JMDCEditorCaretMovesTest {

    private static JMDCEditorWorkflow workflow(String mdc) throws Exception {
        HieroglyphicTextModel model = new HieroglyphicTextModel();
        model.setMDCCode(mdc);
        return new JMDCEditorWorkflow(model,
                code -> PossibilitiesList.ofSigns(code, List.of(code)));
    }

    private static void type(JMDCEditorWorkflow w, String keys) {
        for (char c : keys.toCharArray()) {
            w.typing().keyTyped(c);
        }
    }

    private static int insertIndex(JMDCEditorWorkflow w) {
        return w.getCaret().getInsertPosition().getIndex();
    }

    @Test
    void aMoveEndsTheGrouping() throws Exception {
        JMDCEditorWorkflow w = workflow("");
        type(w, "A1:");
        assertEquals(':', w.typing().getCurrentSeparator());
        w.moves().previous();
        assertEquals(' ', w.typing().getCurrentSeparator());
    }

    @Test
    void aMoveRemovesTheSelection() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1-C1");
        w.moves().setCursor(new MDCPosition(0));
        w.moves().setMark(new MDCPosition(2));
        assertTrue(w.getCaret().hasMark());
        w.moves().next();
        assertFalse(w.getCaret().hasMark());
        assertEquals(1, insertIndex(w));
    }

    @Test
    void clearSelectionKeepsTheCursor() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1-C1");
        w.moves().setCursor(new MDCPosition(1));
        w.moves().expandSelection(1);
        assertTrue(w.getCaret().hasMark());
        w.moves().clearSelection();
        assertFalse(w.getCaret().hasMark());
        assertEquals(2, insertIndex(w));
    }

    @Test
    void expandSelectionKeepsTheMark() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1-C1");
        w.moves().setCursor(new MDCPosition(0));
        w.moves().expandSelection(1);
        w.moves().expandSelection(1);
        assertEquals(0, w.getCaret().getMinPosition().getIndex());
        assertEquals(2, w.getCaret().getMaxPosition().getIndex());
    }

    @Test
    void selectAllSelectsTheWholeText() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1-C1");
        w.moves().setCursor(new MDCPosition(1));
        w.moves().selectAll();
        assertEquals(0, w.getCaret().getMinPosition().getIndex());
        assertEquals(3, w.getCaret().getMaxPosition().getIndex());
    }

    @Test
    void granularityDefaultsToQuadrats() throws Exception {
        JMDCEditorWorkflow w = workflow("A1");
        assertEquals(CaretGranularity.QUADRAT, w.moves().getGranularity());
        w.moves().setGranularity(CaretGranularity.INNER);
        assertEquals(CaretGranularity.INNER, w.moves().getGranularity());
    }

    @Test
    void lineStartAndEnd() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1-!-C1-D1");
        w.moves().setCursor(new MDCPosition(4));
        w.moves().toLineStart();
        assertEquals(3, insertIndex(w));
        w.moves().toLineEnd();
        assertEquals(5, insertIndex(w));
    }
}
