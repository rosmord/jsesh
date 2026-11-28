/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.actions.text;

import java.awt.event.ActionEvent;
import java.util.Optional;
import javax.swing.JOptionPane;

import org.jhotdraw_7_6.app.Application;
import org.jhotdraw_7_6.app.View;

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.dialogs.ZoneParametersPanel;
import jsesh.jhotdraw.documentview.JSeshView;
import jsesh.jhotdraw.utils.AbstractCoreViewAction;
import jsesh.jhotdraw.utils.JSimpleDialog;
import jsesh.model.ZoneParameters;
import jsesh.ui.editor.JMDCEditor;

/// Edits the settings of the zone around the cursor, if any.
@SuppressWarnings("serial")
public class EditZoneAction extends AbstractCoreViewAction {

    public static final String ID = "text.editZone";

    public EditZoneAction(Application app, View view) {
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
        Optional<ZoneParameters> current = editor.getWorkflow().getZoneParametersAtCaret();
        if (current.isEmpty()) {
            return;
        }
        ZoneParametersPanel panel = new ZoneParametersPanel(current.get(),
                editor.getWorkflow().isZoneAtCaretInFreeZone());
        JSimpleDialog dialog = new JSimpleDialog(editor, panel,
                BundleHelper.getInstance().getLabel("zone.dialog.editTitle"));
        int choice = dialog.show();
        dialog.dispose();
        if (choice == JOptionPane.OK_OPTION) {
            editor.getWorkflow().setZoneParametersAtCaret(panel.getParameters());
        }
    }
}
