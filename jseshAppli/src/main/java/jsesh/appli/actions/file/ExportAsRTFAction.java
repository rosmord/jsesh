/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 * 
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.file;

import java.awt.event.ActionEvent;
import java.io.File;

import javax.swing.JOptionPane;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jsesh.appli.documentview.JSeshView;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.constants.ExportType;
import jsesh.appli.documentview.JSeshViewCore;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.resources.JSeshMessages;
import jsesh.ui.export.rtf.RTFExporterPresenter;

// TODO : cleanup this class and improve the architecture.

@SuppressWarnings("serial")
public class ExportAsRTFAction extends AbstractCoreViewAction {
	public static final String ID = "file.export.rtf";

	public ExportAsRTFAction(Application<JSeshView> app, JSeshView view) {
		super(app, view);
		BundleHelper.getInstance().configureActionWithID(this, ID);
	}

	public void actionPerformed(ActionEvent event) {
		viewCore().ifPresent(v -> exportAsRTF(v));
	}

	private void exportAsRTF(JSeshViewCore v) {
		RTFExporterPresenter rtfExporterUI;
		File exportFile = createDefaultExportFile("rtf");
		rtfExporterUI = new RTFExporterPresenter(exportFile,
				appCore().getRTFExportPreferences(ExportType.FILE));

		if (rtfExporterUI.getOptionPanel(getActiveView().getComponent(),
				JSeshMessages.getString("exportAsRTF.title")).askAndSet() == JOptionPane.OK_OPTION) {
			rtfExporterUI.exportModel(v.getRenderContext(),
					v.getHieroglyphicText());
			setCurrentDirectory(rtfExporterUI.getFile()
					.getParentFile());
		}
	}

}
