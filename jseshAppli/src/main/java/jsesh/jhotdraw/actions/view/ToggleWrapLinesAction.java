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
import jhd.applicationframework.app.action.AbstractViewAction;

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.documentview.JSeshView;

/// Wraps or unwraps the lines of a document window to the width of the window.
///
/// This is a view option: the document is not changed, and printing and exports
/// never wrap. The choice is deliberately *not* stored in the preferences: every
/// window starts unwrapped, as wrapping works badly with wide zones (columns).
/// Meant for a `JCheckBoxMenuItem`.
@SuppressWarnings("serial")
public class ToggleWrapLinesAction extends AbstractViewAction {

    public static final String ID = "view.toggleWrapLines";

    public ToggleWrapLinesAction(Application app, View view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
        boolean wrap = false;
        if (view instanceof JSeshView jseshView) {
            jseshView.getEditor().setWrapToComponentWidth(wrap);
        }
        putValue(Action.SELECTED_KEY, wrap);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        JSeshView view = (JSeshView) getActiveView();
        if (view != null) {
            boolean wrap = !view.getEditor().isWrapToComponentWidth();
            view.getEditor().setWrapToComponentWidth(wrap);
            putValue(Action.SELECTED_KEY, wrap);
        }
    }
}
