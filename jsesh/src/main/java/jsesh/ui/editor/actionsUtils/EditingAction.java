/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.actionsUtils;

import java.awt.event.ActionEvent;
import java.util.Objects;
import java.util.function.Consumer;

import javax.swing.Icon;

import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.editor.JMDCEditorWorkflow;

/// An action which modifies the text (or the document) of an editor.
///
/// It does nothing when the editor is not editable
/// ([JMDCEditor#isEditable()]). The test is made each time the action is
/// performed, so an editor can be made editable or read-only at any time.
///
/// Subclasses write what the action does in [#edit(ActionEvent)].
@SuppressWarnings("serial")
public abstract class EditingAction extends EditorAction {

    public EditingAction(JMDCEditor editor) {
        super(editor);
    }

    public EditingAction(JMDCEditor editor, String name) {
        super(editor, name);
    }

    public EditingAction(JMDCEditor editor, String name, Icon icon) {
        super(editor, name, icon);
    }

    @Override
    public final void actionPerformed(ActionEvent e) {
        if (editor != null && editor.isEditable()) {
            edit(e);
        }
    }

    /// What the action does; called only if the editor is editable.
    ///
    /// @param e the event which triggered the action.
    protected abstract void edit(ActionEvent e);

    /// An editing action which runs a command of the editor's workflow.
    ///
    /// All the action properties (name, etc.) must be set afterwards.
    ///
    /// @param editor the editor.
    /// @param command the command, e.g. `w -> w.groups().groupHorizontally()`.
    /// @return the action.
    public static EditingAction of(JMDCEditor editor, Consumer<JMDCEditorWorkflow> command) {
        Objects.requireNonNull(command);
        return new EditingAction(editor) {
            @Override
            protected void edit(ActionEvent e) {
                command.accept(this.editor.getWorkflow());
            }
        };
    }
}
