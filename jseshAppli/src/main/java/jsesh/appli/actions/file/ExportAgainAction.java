/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.file;

import java.awt.event.ActionEvent;
import java.beans.PropertyChangeListener;

import javax.swing.Action;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jsesh.appli.documentview.JSeshView;
import jhd.applicationframework.beans.WeakPropertyChangeListener;

import jsesh.appli.JSeshApplicationModel;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.utils.AbstractCoreViewAction;

/// *File ▸ Export Again*: exports in the format last chosen in the Export
/// dialog ([ExportDialogAction]), without asking for the format again. The
/// options and file dialog of the format are still shown, filled with the
/// values of the previous export.
///
/// Its name tells the format ("Export Again as PDF"). Before any export, it
/// opens the Export dialog.
@SuppressWarnings("serial")
public class ExportAgainAction extends AbstractCoreViewAction {

    public static final String ID = "file.exportAgain";

    /// Kept here: the model only holds a weak reference to it.
    private final PropertyChangeListener formatListener = e -> updateName();

    public ExportAgainAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
        model().addPropertyChangeListener(JSeshApplicationModel.LAST_EXPORT_FORMAT_PROPERTY,
                new WeakPropertyChangeListener(formatListener));
        updateName();
    }

    private JSeshApplicationModel model() {
        return (JSeshApplicationModel) getApplication().getModel();
    }

    private void updateName() {
        BundleHelper bundle = BundleHelper.getInstance();
        putValue(Action.NAME, model().getLastExportFormat()
                .map(f -> bundle.getFormatedLabel("file.exportAgain.format.text", f.label()))
                .orElse(bundle.getLabel("file.exportAgain.text")));
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        if (getActiveView() == null) {
            return;
        }
        model().getLastExportFormat().ifPresentOrElse(
                f -> f.export(getApplication(), getActiveView(), event.getSource()),
                () -> {
                    Action chooser = getApplication().getActionMap(getActiveView()).get(ExportDialogAction.ID);
                    if (chooser != null) {
                        chooser.actionPerformed(event);
                    }
                });
    }
}
