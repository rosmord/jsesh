/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.actions.edit;

import java.awt.Window;
import java.awt.event.ActionEvent;

import javax.swing.JFrame;
import javax.swing.JMenuBar;
import javax.swing.SwingUtilities;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.commands.FindCommandDialog;
import jsesh.jhotdraw.commands.MenuHistory;
import jsesh.jhotdraw.utils.AbstractCoreViewAction;

/// *Edit ▸ Find Command…*: finds a command by a few words of its name, of its
/// menu, or of its former menu, and runs it ([FindCommandDialog]).
@SuppressWarnings("serial")
public class FindCommandAction extends AbstractCoreViewAction {

    public static final String ID = "edit.findCommand";

    public FindCommandAction(Application app, View view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        View view = getActiveView();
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
