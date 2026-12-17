/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.text;

import java.awt.event.ActionEvent;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jsesh.appli.documentview.JSeshView;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.ui.widgets.embeddedsigns.EmbeddedSignOperations;

/// Adds a sign drawn by the user (an SVG file) to the current document, and
/// inserts it at the cursor.
///
/// The sign is stored in the document, with the code `sign1`, `sign2`...
@SuppressWarnings("serial")
public class AddEmbeddedSignAction extends AbstractCoreViewAction {

    public static final String ID = "text.addEmbeddedSign";

    public AddEmbeddedSignAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        viewCore().ifPresent(v -> EmbeddedSignOperations
                .addFromSvgFile(v.getViewComponent(), v.getEmbeddedSigns(), getCurrentDirectory())
                .ifPresent(sign -> {
                    v.getEditor().getWorkflow().typing().addSign(sign.code());
                    v.getEditor().requestFocusInWindow();
                }));
    }
}
