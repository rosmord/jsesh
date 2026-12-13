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

import jsesh.ui.export.html.HTMLExporter;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshViewCore;
import jsesh.appli.utils.AbstractCoreViewAction;

@SuppressWarnings("serial")
public class ExportAsHTMLAction extends AbstractCoreViewAction {

	public static final String ID = "file.exportHTML";

	public ExportAsHTMLAction(Application<JSeshView> app, JSeshView view) {
		super(app, view);
		BundleHelper.getInstance().configureActionWithID(this, ID);
	}

	public void actionPerformed(ActionEvent arg0) {
		viewCore().ifPresent(v -> exportAsHTML(v));
	}

	private void exportAsHTML(JSeshViewCore v) {
		HTMLExporter htmlExporter = appCore().getHTMLExporter();

		htmlExporter.setDirectory(new File(appCore()
				.getCurrentDirectory(), baseFileName()));
		htmlExporter.setBaseName(baseFileName());
		if (htmlExporter.getOptionPanel(getActiveView().getComponent(), "Export as HTML")
				.askAndSet() == JOptionPane.OK_OPTION) {
			htmlExporter.setJSeshStyle(v
					.getJSeshStyle());
			htmlExporter.exportModel(v.getHieroglyphicText());
		}
	}

}
