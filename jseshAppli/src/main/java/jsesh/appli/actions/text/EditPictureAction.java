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
import jsesh.appli.dialogs.PictureParametersPanel;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.appli.utils.JSimpleDialog;
import jsesh.model.PictureParameters;
import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.editor.JMDCEditorWorkflow;

/// Edits the picture at the cursor: the selected picture, or else the one just
/// before the cursor, or else the one just after it. Its code, size and, in a
/// free zone, position can be changed; the change can be undone.
@SuppressWarnings("serial")
public class EditPictureAction extends AbstractCoreViewAction {

    public static final String ID = "text.editPicture";

    public EditPictureAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        viewCore().ifPresent(v -> {
            JMDCEditor editor = v.getEditor();
            JMDCEditorWorkflow workflow = editor.getWorkflow();
            Optional<PictureParameters> current = workflow.pictures().getParametersAtCaret();
            if (current.isEmpty()) {
                JOptionPane.showMessageDialog(editor, BundleHelper.getInstance().getLabel("picture.edit.none"));
                return;
            }
            PictureParametersPanel panel = new PictureParametersPanel(current.get(),
                    PictureInsertion.codes(v), workflow.pictures().isInFreeZone());
            JSimpleDialog dialog = new JSimpleDialog(editor, panel,
                    BundleHelper.getInstance().getLabel("picture.dialog.editTitle"));
            int choice = dialog.show();
            dialog.dispose();
            if (choice == JOptionPane.OK_OPTION) {
                workflow.pictures().setParametersAtCaret(panel.getParameters());
            }
            editor.requestFocusInWindow();
        });
    }
}
