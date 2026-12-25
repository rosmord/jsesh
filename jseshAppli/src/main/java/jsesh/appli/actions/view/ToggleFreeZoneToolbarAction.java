/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.view;

import java.awt.event.ActionEvent;

import javax.swing.Action;

import jhd.applicationframework.app.Application;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;

/// *View ▸ Free Zones Toolbar*: shows or hides the part of the toolbar for free
/// placement zones (free move mode, rotation, creation). The choice is
/// remembered for new windows (hidden at first).
@SuppressWarnings("serial")
public class ToggleFreeZoneToolbarAction extends AbstractCoreViewAction {

    public static final String ID = "view.toggleFreeZoneToolbar";

    public ToggleFreeZoneToolbarAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
        putValue(Action.SELECTED_KEY, false);
    }

    /// Makes the check box of the menu follow the window.
    public void updateState() {
        JSeshView view = getActiveView();
        if (view != null && view.getViewComponent() != null) {
            putValue(Action.SELECTED_KEY, view.getViewComponent().isFreeZoneToolBarVisible());
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        JSeshView view = getActiveView();
        if (view != null) {
            boolean visible = !view.getViewComponent().isFreeZoneToolBarVisible();
            view.getViewComponent().setFreeZoneToolBarVisible(visible);
            appCore().setFreeZoneToolBarVisible(visible);
            putValue(Action.SELECTED_KEY, visible);
        }
    }
}
