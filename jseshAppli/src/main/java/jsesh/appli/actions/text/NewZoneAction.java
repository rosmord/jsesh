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

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.ui.editor.JMDCEditor;

/// Puts the selection in a new zone, or inserts an empty one, with the default
/// settings. The cursor ends up in the zone.
///
/// Where the cursor is directly in a free zone, the new zone is a normal zone
/// (placed in the free zone, which can then be moved and rotated); elsewhere,
/// it is a free placement zone (`%zone[layout=free]`): a free zone is never put
/// directly in a free zone.
///
/// It also turns on the display of the limits of zones, if it wasn't.
@SuppressWarnings("serial")
public class NewZoneAction extends AbstractCoreViewAction {

    public static final String ID = "text.newZone";

    public NewZoneAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        viewCore().ifPresent(v -> {
            JMDCEditor editor = v.getEditor();
            if (editor.getWorkflow().zones().isCaretInFreeZone()) {
                editor.getWorkflow().zones().add();
            } else {
                editor.getWorkflow().zones().addFree();
            }
            // The limits of the zones are the best way to see what was made.
            // The user can turn them off (View ▸ Show Marks).
            editor.getDisplayOptions().setShowZoneLimits(true);
            editor.requestFocusInWindow();
        });
    }
}
