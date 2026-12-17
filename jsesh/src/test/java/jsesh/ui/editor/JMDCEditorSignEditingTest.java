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
import jsesh.model.ShadingCode;

/// The sign commands (`JMDCEditorWorkflow#signs()`): on the last sign, or on
/// all the signs of the selection.
class JMDCEditorSignEditingTest {

    private static JMDCEditorWorkflow workflow(String mdc) throws Exception {
        HieroglyphicTextModel model = new HieroglyphicTextModel();
        model.setMDCCode(mdc);
        JMDCEditorWorkflow w = new JMDCEditorWorkflow(model,
                code -> PossibilitiesList.ofSigns(code, List.of(code)));
        w.moves().toLineEnd();
        return w;
    }

    private static String code(JMDCEditorWorkflow w) {
        return w.getMDCCode().replaceAll("\\s", "");
    }

    @Test
    void withoutSelectionOnlyTheLastSignChanges() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1:C1");
        w.signs().reverse();
        assertEquals("A1-B1:C1\\", code(w));
    }

    @Test
    void withSelectionAllTheSignsChange() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1:C1");
        w.moves().selectAll();
        w.signs().toggleRed();
        assertEquals("A1\\red-B1\\red:C1\\red", code(w));
    }

    @Test
    void oneUndoPerChange() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1");
        w.moves().selectAll();
        w.signs().resize(50);
        w.undo();
        assertEquals("A1-B1", code(w));
    }

    @Test
    void shadingCode() throws Exception {
        JMDCEditorWorkflow w = workflow("A1");
        w.signs().shade(ShadingCode.TOP_START | ShadingCode.BOTTOM_END);
        assertEquals("A1\\shading14", code(w));
    }

    @Test
    void hasSignAtCaret() throws Exception {
        JMDCEditorWorkflow w = workflow("A1");
        assertTrue(w.signs().hasSignAtCaret());
        w.moves().setCursor(new MDCPosition(0));
        assertFalse(w.signs().hasSignAtCaret());
    }

    @Test
    void changingTheLastSignKeepsTheSeparator() throws Exception {
        JMDCEditorWorkflow w = workflow("");
        for (char c : "A1:".toCharArray()) {
            w.typing().keyTyped(c);
        }
        assertEquals(':', w.typing().getCurrentSeparator());
        w.signs().reverse();
        assertEquals(':', w.typing().getCurrentSeparator());
    }

    @Test
    void changingTheSelectionEndsTheGrouping() throws Exception {
        JMDCEditorWorkflow w = workflow("");
        for (char c : "A1:".toCharArray()) {
            w.typing().keyTyped(c);
        }
        w.moves().selectAll();
        w.signs().reverse();
        assertEquals(' ', w.typing().getCurrentSeparator());
    }
}
