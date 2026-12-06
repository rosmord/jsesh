/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.actions.view;

import java.awt.event.ActionEvent;

import javax.swing.Action;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.documentview.JSeshView;
import jsesh.jhotdraw.utils.AbstractCoreViewAction;

/// *View ▸ Toolbar*: shows or hides the toolbar of the window. The choice is
/// remembered for new windows (shown at first).
@SuppressWarnings("serial")
public class ToggleToolbarAction extends AbstractCoreViewAction {

    public static final String ID = "view.toggleToolbar";

    public ToggleToolbarAction(Application app, View view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
        putValue(Action.SELECTED_KEY, true);
    }

    /// Makes the check box of the menu follow the window.
    public void updateState() {
        if (getActiveView() instanceof JSeshView view && view.getViewComponent() != null) {
            putValue(Action.SELECTED_KEY, view.getViewComponent().isToolBarVisible());
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (getActiveView() instanceof JSeshView view) {
            boolean visible = !view.getViewComponent().isToolBarVisible();
            view.getViewComponent().setToolBarVisible(visible);
            appCore().setToolBarVisible(visible);
            putValue(Action.SELECTED_KEY, visible);
        }
    }
}
