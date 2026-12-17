/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.awt.event.ActionEvent;

import javax.swing.Action;

import org.junit.jupiter.api.Test;

import jsesh.model.MDCPosition;

/// The actions which modify the text do nothing when the editor is not
/// editable; the editor can be switched between both states at any time.
class JMDCEditorReadOnlyTest {

    private static final String TEXT = "A1-B1-C1";

    /// Actions which modify the text, each of a different kind (delegating
    /// action, hand-written action, insertion of a sign).
    private static final String[] EDITING_ACTIONS = { ActionsID.DELETE_FORWARD, ActionsID.NEW_LINE,
            ActionsID.NEW_PAGE, ActionsID.GROUP_HORIZONTAL, ActionsID.INSERT_SPACE,
            ActionsID.INSERT_BLACK_POINT, ActionsID.REVERSE_SIGN, ActionsID.UNDO };

    /// An editor with `B1-C1` selected (and one change to undo).
    private static JMDCEditor editor(boolean editable) {
        JMDCEditor editor = new JMDCEditor();
        editor.setMDCText("A1-B1");
        editor.setInsertPosition(new MDCPosition(2));
        editor.getWorkflow().typing().addSign("C1");
        assertEquals(TEXT, editor.getMDCText());
        editor.setInsertPosition(new MDCPosition(1));
        editor.getWorkflow().moves().setMark(new MDCPosition(3));
        editor.setEditable(editable);
        return editor;
    }

    private static void perform(JMDCEditor editor, String id) {
        Action action = editor.getActionMap().get(id);
        assertNotNull(action, id);
        action.actionPerformed(new ActionEvent(editor, ActionEvent.ACTION_PERFORMED, id));
    }

    @Test
    void editingActionsChangeAnEditableText() {
        // Checks that the next test is meaningful.
        for (String id : EDITING_ACTIONS) {
            JMDCEditor editor = editor(true);
            perform(editor, id);
            assertNotEquals(TEXT, editor.getMDCText(), id);
        }
    }

    @Test
    void readOnlyEditorIgnoresEditingActions() {
        for (String id : EDITING_ACTIONS) {
            JMDCEditor editor = editor(false);
            perform(editor, id);
            assertEquals(TEXT, editor.getMDCText(), id);
        }
    }

    @Test
    void movesStillWorkInAReadOnlyEditor() {
        JMDCEditor editor = editor(false);
        perform(editor, ActionsID.END_OF_LINE);
        assertEquals(3, editor.getInsertPosition().getIndex());
    }

    @Test
    void editorCanBecomeEditableAgain() {
        JMDCEditor editor = editor(false);
        perform(editor, ActionsID.NEW_LINE);
        assertEquals(TEXT, editor.getMDCText());
        editor.setEditable(true);
        perform(editor, ActionsID.NEW_LINE);
        assertNotEquals(TEXT, editor.getMDCText());
    }
}
