/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 * 
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.file;

import java.awt.event.ActionEvent;

import jhd.applicationframework.app.Application;
import org.qenherkhopeshef.swingUtils.portableFileDialog.FileOperationResult;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.documentview.JSeshViewCore;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.ui.export.generic.ExportData;
import jsesh.ui.export.generic.GraphicalExporter;

@SuppressWarnings("serial")
public class GenericExportAction extends AbstractCoreViewAction {

    private final GraphicalExporter exporter;

    public GenericExportAction(Application<JSeshView> app, JSeshView view,
            GraphicalExporter exporter, String actionID) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, actionID);
        this.exporter = exporter;
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        viewCore().ifPresent(v -> genericExport(v));
    }

    private void genericExport(JSeshViewCore v) {
        if (!v.hasSelection()) {
                // The page of the whole text, even if the cursor is in a zone.
                v.selectCurrentTextPage();
            }
            exporter.setDirectory(getCurrentDirectory());
            exporter.setOriginalDocumentFile(getURI());
            if (exporter.askUser(getActiveView().getComponent()) == FileOperationResult.OK) {
                ExportData exportData = v.createExportData(1.0);
                exporter.export(exportData);
                setCurrentDirectory(exporter.getDirectory());
            }
    }
}
