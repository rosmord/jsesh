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
import jhd.applicationframework.app.View;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.dialogs.ZoneParametersPanel;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.appli.utils.JSimpleDialog;
import jsesh.model.ZoneParameters;
import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.editor.workflow.ZoneParametersPreview;

/// Edits the settings of the zone around the cursor, if any. The "Apply" button
/// shows the effect of the settings without closing the dialog.
@SuppressWarnings("serial")
public class EditZoneAction extends AbstractCoreViewAction {

    public static final String ID = "text.editZone";

    public EditZoneAction(Application<JSeshView> app, JSeshView view) {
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
        Optional<ZoneParameters> current = editor.getWorkflow().zones().getParametersAtCaret();
        if (current.isEmpty()) {
            return;
        }
        ZoneParametersPanel panel = new ZoneParametersPanel(current.get(),
                editor.getWorkflow().zones().isCurrentZoneInFreeZone());
        JSimpleDialog dialog = new JSimpleDialog(editor, panel,
                BundleHelper.getInstance().getLabel("zone.dialog.editTitle"));
        ZoneParametersPreview preview = editor.getWorkflow().zones().previewParametersAtCaret().orElseThrow();
        dialog.setApplyAction(() -> preview.apply(panel.getParameters()));
        int choice = dialog.show();
        dialog.dispose();
        if (choice == JOptionPane.OK_OPTION) {
            preview.apply(panel.getParameters());
        } else {
            preview.cancel();
        }
    }
}
