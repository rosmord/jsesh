/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 * 
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.file;

import jsesh.appli.documentview.JSeshView;
import java.awt.event.ActionEvent;
import java.io.File;

import javax.swing.JOptionPane;

import jhd.applicationframework.app.Application;

import jsesh.appli.JSeshApplicationModel;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.utils.AbstractCoreApplicationAction;
import jsesh.resources.JSeshMessages;
import jsesh.ui.widgets.signimportdialog.ExternalSignImporter;

/**
 * Add a new sign in the user's own hieroglyphic folder.
 * 
 * @author Serge Rosmorduc (serge.rosmorduc@qenherkhopeshef.org)
 * 
 */
@SuppressWarnings("serial")
public class ImportNewSignAction extends AbstractCoreApplicationAction {
	public static final String ID = "file.importNewSign";

	public ImportNewSignAction(Application<JSeshView> app) {
		super(app);
		BundleHelper.getInstance().configureActionWithID(this, ID);
	}

	public void actionPerformed(ActionEvent e) {
		// Note the use of filter to check the folder is valid before processing it.
		appCore().getHieroglyphsDirectory().filter(f -> f.isDirectory() && f.canWrite())
				.ifPresentOrElse(outputFolder -> {
					JSeshApplicationModel jSeshApplicationModel = (JSeshApplicationModel) getApplication()
							.getModel();
					ExternalSignImporter importer = appCore().externalSignImporter();
					File workingFolder = jSeshApplicationModel
							.getCurrentDirectory();
					importer.setSourceDirectory(workingFolder);
					JOptionPane.showMessageDialog(getApplication().getComponent(),
							importer.getPanel(), "Import new signs",
							JOptionPane.PLAIN_MESSAGE);
					jSeshApplicationModel.setCurrentDirectory(importer
							.getSourceDirectory());
				}, () -> {
					String message = JSeshMessages.getString("file.importNewSign.notfoundMessage");
					String messageTitle = JSeshMessages.getString("file.importNewSign.notfoundMessageTitle");

					JOptionPane.showMessageDialog(null, message, messageTitle, JOptionPane.WARNING_MESSAGE);
				});
	}
}
