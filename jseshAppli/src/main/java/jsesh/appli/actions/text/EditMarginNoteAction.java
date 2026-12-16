/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.text;

import java.awt.event.ActionEvent;
import java.util.Optional;
import javax.swing.JOptionPane;

import jhd.applicationframework.app.Application;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.dialogs.MarginNoteParametersPanel;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.appli.utils.JSimpleDialog;
import jsesh.model.MarginNoteParameters;
import jsesh.ui.editor.JMDCEditor;

/// Edits the settings (position, scale, distance) of the margin note around
/// the cursor, if any.
@SuppressWarnings("serial")
public class EditMarginNoteAction extends AbstractCoreViewAction {

    public static final String ID = "text.editMarginNote";

    public EditMarginNoteAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionNoIcon(this);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        JSeshView view = (JSeshView) getActiveView();
        if (view == null) {
            return;
        }
        JMDCEditor editor = view.getEditor();
        Optional<MarginNoteParameters> current = editor.getWorkflow().zones().getMarginNoteParametersAtCaret();
        if (current.isEmpty()) {
            return;
        }
        MarginNoteParametersPanel panel = new MarginNoteParametersPanel(current.get());
        JSimpleDialog dialog = new JSimpleDialog(editor, panel,
                BundleHelper.getInstance().getLabel("marginNote.dialog.editTitle"));
        int choice = dialog.show();
        dialog.dispose();
        if (choice == JOptionPane.OK_OPTION) {
            editor.getWorkflow().zones().setMarginNoteParametersAtCaret(panel.getParameters());
        }
    }
}
