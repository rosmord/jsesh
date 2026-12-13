/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.edit;

import java.awt.Window;
import java.awt.event.ActionEvent;

import javax.swing.JFrame;
import javax.swing.JMenuBar;
import javax.swing.SwingUtilities;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.commands.FindCommandDialog;
import jsesh.appli.commands.MenuHistory;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;

/// *Edit ▸ Find Command…*: finds a command by a few words of its name, of its
/// menu, or of its former menu, and runs it ([FindCommandDialog]).
@SuppressWarnings("serial")
public class FindCommandAction extends AbstractCoreViewAction {

    public static final String ID = "edit.findCommand";

    public FindCommandAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        JSeshView view = getActiveView();
        if (view == null) {
            return;
        }
        new FindCommandDialog(SwingUtilities.getWindowAncestor(view.getComponent()),
                MenuHistory.collect(menuBarOf(view), getApplication().getActionMap(view)).commands(),
                view.getComponent()).show();
    }

    /// The menu bar of the window of a view, or null.
    public static JMenuBar menuBarOf(View view) {
        Window window = SwingUtilities.getWindowAncestor(view.getComponent());
        return window instanceof JFrame frame ? frame.getJMenuBar() : null;
    }
}
