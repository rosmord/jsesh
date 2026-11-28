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

/// Puts the selection in a new free zone (`%zone[layout=free]`), or inserts
/// an empty one. The selected items other than zones and pictures are put in
/// a zone at (0, 0). The cursor ends up in the free zone.
@SuppressWarnings("serial")
public class InsertFreeZoneAction extends AbstractCoreViewAction {

    public static final String ID = "text.insertFreeZone";

    public InsertFreeZoneAction(Application app, View view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        viewCore().ifPresent(v -> {
            v.getEditor().getWorkflow().addFreeZone();
            v.getEditor().requestFocusInWindow();
        });
    }
}
