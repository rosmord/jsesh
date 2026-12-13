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
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.ui.widgets.pictures.PictureOperations;

/// Writes the pictures stored in the current document as SVG files
/// (`pic1.svg`...), byte for byte as they were added.
@SuppressWarnings("serial")
public class ExportPicturesAction extends AbstractCoreViewAction {

    public static final String ID = "file.export.pictures";

    public ExportPicturesAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        viewCore().ifPresent(v -> PictureOperations
                .exportSvgFiles(v.getViewComponent(), v.getPictures(), getCurrentDirectory())
                .ifPresent(this::setCurrentDirectory));
    }
}
