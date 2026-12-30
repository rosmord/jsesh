/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.file;

import java.awt.event.ActionEvent;

import javax.swing.JOptionPane;

import jhd.applicationframework.app.Application;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.preferences.document.ui.DocumentSettingsPresenter;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.render.style.JSeshStyle;
import jsesh.ui.editor.arrows.ArrowKeyPolicy;

/// Opens the *Document Settings* dialog: layout, pages, and the model for new
/// documents. See [DocumentSettingsPresenter].
///
/// It replaces, in the menus, Document Properties, Pagination, the
/// Document Format submenu, Set as Model and Use Model preferences.
@SuppressWarnings("serial")
public class DocumentSettingsAction extends AbstractCoreViewAction {

	public static final String ID = "file.documentSettings";

	public DocumentSettingsAction(Application<JSeshView> app, JSeshView view) {
		super(app, view);
		BundleHelper.getInstance().configureActionWithID(this, ID);
	}

	@Override
	public void actionPerformed(ActionEvent event) {
		if (!(getActiveView() instanceof JSeshView view)) {
			return;
		}
		DocumentSettingsPresenter presenter = new DocumentSettingsPresenter(
				() -> appCore().newDocumentStyle(),
				style -> appCore().setNewDocumentStyle(style));
		// The style when the dialog was opened: Cancel goes back to it.
		JSeshStyle original = view.core().getJSeshStyle();
		presenter.loadPreferences(original);
		// The preview may change the arrow keys mode, which Cancel restores too.
		ArrowKeyPolicy originalArrows = view.core().getEditor().getArrowKeyPolicy();
		int result = presenter.showDialog(view.core().getViewComponent(), view::setJSeshStyle);
		if (result == JOptionPane.OK_OPTION) {
			view.setJSeshStyle(presenter.updatePreferences());
		} else if (view.core().getJSeshStyle() != original) {
			view.setJSeshStyle(original);
			view.core().getEditor().setArrowKeyPolicy(originalArrows);
		}
	}
}
