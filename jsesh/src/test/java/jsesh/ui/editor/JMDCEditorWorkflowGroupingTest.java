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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jsesh.document.HieroglyphicTextModel;
import jsesh.model.MDCPosition;
import jsesh.model.TextScope;
import jsesh.parser.MDCSyntaxError;

/// Horizontal (`*`) and vertical (`:`) grouping from the editor, with and
/// without a selection.
class JMDCEditorWorkflowGroupingTest {

    private JMDCEditorWorkflow workflow;

    @BeforeEach
    void setUp() {
        workflow = new JMDCEditorWorkflow(new HieroglyphicTextModel(), code -> null);
    }

    private void text(String mdc) throws MDCSyntaxError {
        workflow.setMDCCode(mdc);
        workflow.moves().toLineEnd();
    }

    @Test
    void groupsTheTwoItemsBeforeTheCursorHorizontally() throws MDCSyntaxError {
        text("A1-D36-t");
        assertTrue(workflow.groups().groupHorizontally());
        assertEquals("A1-D36*t", workflow.getMDCCode());
    }

    @Test
    void groupsTheTwoItemsBeforeTheCursorVertically() throws MDCSyntaxError {
        text("A1-n-t");
        assertTrue(workflow.groups().groupVertically());
        assertEquals("A1-n:t", workflow.getMDCCode());
    }

    @Test
    void groupsExistingGroupsWithoutSelection() throws MDCSyntaxError {
        text("D36:n-t*w");
        assertTrue(workflow.groups().groupVertically());
        assertEquals("D36:n:t*w", workflow.getMDCCode());
    }

    @Test
    void needsTwoItemsWithoutSelection() throws MDCSyntaxError {
        text("D36");
        assertFalse(workflow.groups().groupHorizontally());
        assertFalse(workflow.groups().groupVertically());
        assertEquals("D36", workflow.getMDCCode());
    }

    @Test
    void nothingIsGroupedInAFreeZone() throws MDCSyntaxError {
        workflow.setMDCCode("%zone[layout=free](%zone(A1)-%zone(B1))");
        String before = workflow.getMDCCode();
        MDCPosition end = TextScope.of(0, 0).positionAt(2);
        workflow.moves().setCursor(end);
        assertFalse(workflow.groups().groupHorizontally());
        assertFalse(workflow.groups().groupVertically());
        assertEquals(before, workflow.getMDCCode());
    }

    @Test
    void theSelectionWinsOverThePreviousItems() throws MDCSyntaxError {
        text("A1-n-t");
        workflow.moves().selectAll();
        assertTrue(workflow.groups().groupVertically());
        assertEquals("A1:n:t", workflow.getMDCCode());
    }
}
