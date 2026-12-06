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
import java.text.MessageFormat;

import javax.swing.JOptionPane;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jsesh.appli.documentview.JSeshView;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshViewCore;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.resources.JSeshMessages;
import jsesh.ui.export.pdfExport.PDFExportPreferences;
import jsesh.ui.export.pdfExport.PDFExporter;

@SuppressWarnings("serial")
public class ExportAsPDFAction extends AbstractCoreViewAction {
	public static final String ID = "file.export.pdf";

	public ExportAsPDFAction(Application<JSeshView> app, JSeshView view) {
		super(app, view);
		BundleHelper.getInstance().configureActionWithID(this, ID);
	}

	@Override
	public void actionPerformed(ActionEvent arg0) {
		viewCore().ifPresent(v -> exportAsPDF(v));
	}

	private void exportAsPDF(JSeshViewCore v) {
		PDFExportPreferences pdfExportPreferences = appCore()
				.getPDFExportPreferences();
		PDFExporter pdfExporter = new PDFExporter();
		pdfExporter.setPdfExportPreferences(pdfExportPreferences);
		pdfExportPreferences.setJSeshStyle(v
				.getJSeshStyle());

		// WE SHOULD REMOVE FILE FROM THE PDF PREFERENCES. MEANWHILE...
		// (WHILE WE ARE THERE, WE SHOULD PROBABLY DELEGATE NEW FILES NAMES CREATION TO
		// SOME CLASS).
		pdfExportPreferences.setFile(createDefaultExportFile("pdf"));
		if (pdfExporter.getOptionPanel(referenceComponent(), "Export as PDF")
				.askAndSet() == JOptionPane.OK_OPTION) {
			try {
				pdfExporter.exportModel(v.getHieroglyphicText(),
						v.getCaret(), v.getRenderContext());
				appCore().setCurrentDirectory(pdfExportPreferences
						.getFile().getParentFile());
			} catch (IOException e1) {
				String message = JSeshMessages.getString("exportAsPdf.error");
				MessageFormat.format(message,
						new Object[] { e1.getMessage() });
				String messageTitle = JSeshMessages
						.getString("exportAsPdf.errorTitle");
				JOptionPane.showMessageDialog(referenceComponent(), message,
						messageTitle, JOptionPane.ERROR_MESSAGE);
				e1.printStackTrace();
			}
		}
	}
}
