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
import jsesh.model.MDCPosition;
import jsesh.model.constants.SymbolCodes;

/// [jsesh.ui.editor.workflow.PhilologyEditing]: the markup as signs or as
/// structures. The expected results were taken from the former
/// `JMDCEditorWorkflow.addPhilologicalMarkup`, before the move.
class JMDCEditorPhilologyTest {

    private static JMDCEditorWorkflow workflow(String mdc, boolean asSigns) throws Exception {
        HieroglyphicTextModel model = new HieroglyphicTextModel();
        model.setMDCCode(mdc);
        model.setPhilologyIsSign(asSigns);
        return new JMDCEditorWorkflow(model, code -> PossibilitiesList.ofSigns(code, List.of(code)));
    }

    private static JMDCEditorWorkflow selected(boolean asSigns, int insert, int mark) throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1-C1-D1", asSigns);
        w.moves().setCursor(new MDCPosition(insert));
        w.moves().setMark(new MDCPosition(mark));
        return w;
    }

    private static int insertIndex(JMDCEditorWorkflow w) {
        return w.getCaret().getInsertPosition().getIndex();
    }

    @Test
    void signsAroundTheSelection() throws Exception {
        JMDCEditorWorkflow w = selected(true, 1, 3);
        assertTrue(w.philology().add(SymbolCodes.EDITORADDITION));
        assertEquals("A1-[&-B1-C1-&]-D1", w.getMDCCode());
        assertEquals(4, insertIndex(w));
    }

    @Test
    void signsAtTheCursor() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1-C1-D1", true);
        w.moves().setCursor(new MDCPosition(2));
        assertTrue(w.philology().add(SymbolCodes.ERASEDSIGNS));
        assertEquals("A1-B1-[[-]]-C1-D1", w.getMDCCode());
        // Between the two signs.
        assertEquals(3, insertIndex(w));
    }

    @Test
    void structureAroundTheSelection() throws Exception {
        for (int[] ends : new int[][] { { 1, 3 }, { 3, 1 } }) {
            JMDCEditorWorkflow w = selected(false, ends[0], ends[1]);
            assertTrue(w.philology().add(SymbolCodes.EDITORADDITION));
            assertEquals("A1-([&-B1-C1-&])-D1", w.getMDCCode());
            assertFalse(w.getCaret().hasMark());
            assertEquals(2, insertIndex(w));
        }
    }

    @Test
    void emptyStructureAtTheCursor() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1-C1-D1", false);
        w.moves().setCursor(new MDCPosition(2));
        assertTrue(w.philology().add(SymbolCodes.ERASEDSIGNS));
        assertEquals("A1-B1-([[--]])-C1-D1", w.getMDCCode());
    }

    @Test
    void endsTheGrouping() throws Exception {
        for (boolean asSigns : new boolean[] { true, false }) {
            JMDCEditorWorkflow w = workflow("", asSigns);
            for (char c : "A1:".toCharArray()) {
                w.typing().keyTyped(c);
            }
            assertEquals(':', w.typing().getCurrentSeparator());
            w.philology().add(SymbolCodes.EDITORADDITION);
            assertEquals(' ', w.typing().getCurrentSeparator());
        }
    }
}
