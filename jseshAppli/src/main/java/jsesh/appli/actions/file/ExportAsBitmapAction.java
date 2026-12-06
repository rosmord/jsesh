/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 * 
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.file;

import java.awt.event.ActionEvent;
import java.io.IOException;

import javax.swing.JOptionPane;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jsesh.appli.documentview.JSeshView;

import jsesh.ui.export.bitmaps.BitmapExporter;
import jsesh.ui.export.generic.ExportData;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshViewCore;
import jsesh.appli.utils.AbstractCoreViewAction;

@SuppressWarnings("serial")
public class ExportAsBitmapAction extends AbstractCoreViewAction {
	public static final String ID = "file.export.bitmap";

	public ExportAsBitmapAction(Application<JSeshView> app, JSeshView view) {
		super(app, view);
		BundleHelper.getInstance().configureActionWithID(this, ID);
	}

	public void actionPerformed(ActionEvent e) {
		viewCore().ifPresent(v -> exportAsBitmap(v));
	}

	private void exportAsBitmap(JSeshViewCore v) {
		BitmapExporter bitmapExporter = new BitmapExporter(getActiveView()
				.getComponent());

		boolean selectionOnly = v.getCaret().hasSelection();
		if (bitmapExporter.askUser(selectionOnly) == JOptionPane.OK_OPTION) {
			ExportData exportData = v.createExportData(2.0);
			if (selectionOnly) {
				bitmapExporter.export(exportData);
			} else {
				try {
					bitmapExporter.exportAll(exportData);
				} catch (IOException exception) {
					throw new RuntimeException(exception);
				}
			}
			bitmapExporter.savePreferences();
		}
	}

}
