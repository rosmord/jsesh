/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.file;

import java.awt.event.ActionEvent;

import javax.swing.Action;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jsesh.appli.documentview.JSeshView;

import jsesh.appli.JSeshApplicationModel;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.dialogs.ExportFormatChooser;
import jsesh.appli.utils.AbstractCoreViewAction;

/// *File ▸ Export…*: asks for a format ([ExportFormatChooser]), then runs the
/// export action of this format, with its own options and file dialog.
///
/// The chosen format is remembered for [ExportAgainAction].
@SuppressWarnings("serial")
public class ExportDialogAction extends AbstractCoreViewAction {

    public static final String ID = "file.exportDialog";

    public ExportDialogAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        if (getActiveView() == null) {
            return;
        }
        JSeshApplicationModel model = (JSeshApplicationModel) getApplication().getModel();
        Action changeFolder = getApplication().getActionMap(getActiveView())
                .get(QuickPDFSelectExportFolderAction.ID);
        ExportFormatChooser chooser = new ExportFormatChooser(
                model.getLastExportFormat().orElse(ExportFormat.PDF),
                model::getQuickPDFExportFolder,
                changeFolder == null ? null
                        : () -> changeFolder.actionPerformed(new ActionEvent(this,
                                ActionEvent.ACTION_PERFORMED, QuickPDFSelectExportFolderAction.ID)));
        ExportFormat format = chooser.show(referenceComponent());
        if (format != null) {
            model.setLastExportFormat(format);
            format.export(getApplication(), getActiveView(), event.getSource());
        }
    }
}
