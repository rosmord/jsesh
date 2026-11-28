/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.actions.text;

import java.awt.event.ActionEvent;

import org.jhotdraw_7_6.app.Application;
import org.jhotdraw_7_6.app.View;

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.utils.AbstractCoreViewAction;
import jsesh.ui.widgets.pictures.PictureOperations;

/// Adds a picture (an SVG file) to the current document, and inserts it at the
/// cursor (`%picture[ref=pic1,...]`), after asking for its size and, in a free
/// zone, its position.
@SuppressWarnings("serial")
public class InsertPictureAction extends AbstractCoreViewAction {

    public static final String ID = "text.insertPicture";

    public InsertPictureAction(Application app, View view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        viewCore().ifPresent(v -> PictureOperations
                .addFromSvgFile(v.getViewComponent(), v.getPictures(), getCurrentDirectory())
                .ifPresent(picture -> PictureInsertion.askAndInsert(v, picture.code())));
    }
}
