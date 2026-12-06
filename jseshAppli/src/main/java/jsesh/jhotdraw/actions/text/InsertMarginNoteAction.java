/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.actions.text;

import java.awt.event.ActionEvent;
import javax.swing.JOptionPane;

import org.jhotdraw_7_6.app.Application;
import org.jhotdraw_7_6.app.View;

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.dialogs.MarginNoteParametersPanel;
import jsesh.jhotdraw.documentview.JSeshView;
import jsesh.jhotdraw.utils.AbstractCoreViewAction;
import jsesh.jhotdraw.utils.JSimpleDialog;
import jsesh.ui.editor.JMDCEditor;

/// Asks for the settings of a margin note, then creates it at the caret, with
/// the selection as content.
@SuppressWarnings("serial")
public class InsertMarginNoteAction extends AbstractCoreViewAction {

    public static final String ID = "text.insertMarginNote";

    public InsertMarginNoteAction(Application app, View view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        JSeshView view = (JSeshView) getActiveView();
        if (view == null) {
            return;
        }
        JMDCEditor editor = view.getEditor();
        if (!editor.isEditable()) {
            return;
        }
        MarginNoteParametersPanel panel = new MarginNoteParametersPanel();
        JSimpleDialog dialog = new JSimpleDialog(editor, panel,
                BundleHelper.getInstance().getLabel("marginNote.dialog.title"));
        int choice = dialog.show();
        dialog.dispose();
        if (choice == JOptionPane.OK_OPTION) {
            editor.getWorkflow().addMarginNote(panel.getParameters());
        }
    }
}
