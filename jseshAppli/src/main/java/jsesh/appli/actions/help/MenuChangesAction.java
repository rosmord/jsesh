/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.help;

import jsesh.appli.documentview.JSeshView;
import java.awt.event.ActionEvent;

import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.action.AbstractApplicationAction;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.actions.edit.FindCommandAction;
import jsesh.appli.commands.FindCommandDialog;
import jsesh.appli.commands.MenuChangesPage;
import jsesh.appli.commands.MenuHistory;
import jsesh.resources.JSeshMessages;

/// *Help ▸ Where Did My Menu Go?*: shows where the menu entries of JSesh 7
/// are now ([MenuChangesPage]).
///
/// The current places are read from the menus of the active document window,
/// so the page needs one.
@SuppressWarnings("serial")
public class MenuChangesAction extends AbstractApplicationAction<JSeshView> {

    public static final String ID = "help.menuChanges";

    public MenuChangesAction(Application<JSeshView> app) {
        super(app);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent event) {
        JSeshView view = getApplication().getActiveView();
        if (view == null) {
            JOptionPane.showMessageDialog(getApplication().getComponent(),
                    JSeshMessages.getString("menuChanges.noDocument"),
                    JSeshMessages.getString("menuChanges.title"), JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        ActionMap map = getApplication().getActionMap(view);
        Action find = map.get(FindCommandAction.ID);
        String shortcut = find != null && find.getValue(Action.ACCELERATOR_KEY) instanceof KeyStroke k
                ? FindCommandDialog.shortcutText(k)
                : "";
        new MenuChangesPage(SwingUtilities.getWindowAncestor(view.getComponent()),
                MenuHistory.lines(MenuHistory.collect(FindCommandAction.menuBarOf(view), map)), shortcut).show();
    }
}
