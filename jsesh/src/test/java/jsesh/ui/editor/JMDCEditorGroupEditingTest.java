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

import org.junit.jupiter.api.Test;

import jsesh.document.HieroglyphicTextModel;
import jsesh.model.Cadrat;
import jsesh.model.HieroglyphicText;
import jsesh.model.ShadingCode;
import jsesh.model.Zone;
import jsesh.model.ZoneContent;

/// The group commands (`JMDCEditorWorkflow#groups()`) not covered by
/// [JMDCEditorWorkflowGroupingTest] and [JMDCEditorWorkflowStackTest]:
/// ligatures, colour and shading of whole items.
class JMDCEditorGroupEditingTest {

    private static JMDCEditorWorkflow workflow(String mdc) throws Exception {
        HieroglyphicTextModel model = new HieroglyphicTextModel();
        model.setMDCCode(mdc);
        JMDCEditorWorkflow w = new JMDCEditorWorkflow(model, code -> null);
        w.moves().toLineEnd();
        return w;
    }

    private static HieroglyphicText text(JMDCEditorWorkflow w) {
        return w.getHieroglyphicTextModel().getHieroglyphicText();
    }

    @Test
    void ligatureOfTheSelection() throws Exception {
        JMDCEditorWorkflow w = workflow("B1-C1");
        w.moves().selectAll();
        assertTrue(w.groups().ligature());
        assertEquals("B1&C1", w.getMDCCode().trim());
    }

    @Test
    void noLigatureWithoutSelection() throws Exception {
        JMDCEditorWorkflow w = workflow("B1-C1");
        assertFalse(w.groups().ligature());
        assertEquals("B1-C1", w.getMDCCode().trim());
    }

    @Test
    void redAndBlackOnTheSelection() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1");
        w.moves().selectAll();
        w.groups().setRed(true);
        assertTrue(text(w).getTopItemAt(0).isRed());
        assertTrue(text(w).getTopItemAt(1).isRed());
        w.moves().selectAll();
        w.groups().setRed(false);
        assertFalse(text(w).getTopItemAt(0).isRed());
    }

    @Test
    void redWithoutSelectionChangesTheItemBeforeTheCursor() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1");
        w.groups().setRed(true);
        assertFalse(text(w).getTopItemAt(0).isRed());
        assertTrue(text(w).getTopItemAt(1).isRed());
    }

    @Test
    void redReachesTheQuadratsInZones() throws Exception {
        JMDCEditorWorkflow w = workflow("%zone(A1-B1)");
        w.moves().selectAll();
        w.groups().setRed(true);
        ZoneContent content = ((Zone) text(w).getTopItemAt(0)).getContent();
        assertTrue(content.getItemAt(0).isRed());
        assertTrue(content.getItemAt(1).isRed());
    }

    @Test
    void shadedOnAndOff() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1");
        w.moves().selectAll();
        w.groups().setShaded(true);
        assertTrue(text(w).getTopItemAt(0).isShaded());
        w.undo();
        assertFalse(text(w).getTopItemAt(0).isShaded());
    }

    @Test
    void quadratShading() throws Exception {
        JMDCEditorWorkflow w = workflow("A1");
        w.groups().shadeQuadrats(ShadingCode.TOP_START);
        assertEquals(ShadingCode.TOP_START, ((Cadrat) text(w).getTopItemAt(0)).getShading());
    }
}
