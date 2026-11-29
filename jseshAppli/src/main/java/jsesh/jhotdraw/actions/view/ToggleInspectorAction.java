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

import org.jhotdraw_7_6.app.Application;
import org.jhotdraw_7_6.app.View;

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.documentview.JSeshView;
import jsesh.jhotdraw.utils.AbstractCoreViewAction;

/// *View ▸ Inspector*: shows or hides the inspector of the window
/// (`jsesh.jhotdraw.documentview.InspectorPanel`).
///
/// The choice is remembered: new windows open with the inspector shown or
/// hidden, as it was last chosen.
@SuppressWarnings("serial")
public class ToggleInspectorAction extends AbstractCoreViewAction {

    public static final String ID = "view.toggleInspector";

    public ToggleInspectorAction(Application app, View view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
        putValue(Action.SELECTED_KEY, false);
    }

    /// Makes the check box of the menu follow the window.
    public void updateState() {
        if (getActiveView() instanceof JSeshView view && view.getViewComponent() != null) {
            putValue(Action.SELECTED_KEY, view.getViewComponent().isInspectorVisible());
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (getActiveView() instanceof JSeshView view) {
            boolean visible = !view.getViewComponent().isInspectorVisible();
            view.getViewComponent().setInspectorVisible(visible);
            appCore().setInspectorVisible(visible);
            putValue(Action.SELECTED_KEY, visible);
            view.getEditor().requestFocusInWindow();
        }
    }
}
