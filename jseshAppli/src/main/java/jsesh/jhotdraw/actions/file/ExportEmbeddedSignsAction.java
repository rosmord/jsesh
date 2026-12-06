/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.actions.file;

import java.awt.event.ActionEvent;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.utils.AbstractCoreViewAction;
import jsesh.ui.widgets.embeddedsigns.EmbeddedSignOperations;

/// Writes the signs embedded in the current document as SVG files
/// (`sign1.svg`...), for instance to add them to a font.
@SuppressWarnings("serial")
public class ExportEmbeddedSignsAction extends AbstractCoreViewAction {

    public static final String ID = "file.export.embeddedSigns";

    public ExportEmbeddedSignsAction(Application app, View view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        viewCore().ifPresent(v -> EmbeddedSignOperations
                .exportSvgFiles(v.getViewComponent(), v.getEmbeddedSigns(), getCurrentDirectory())
                .ifPresent(this::setCurrentDirectory));
    }
}
