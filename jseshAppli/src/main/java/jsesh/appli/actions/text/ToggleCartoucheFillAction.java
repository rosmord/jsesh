/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.text;

import java.awt.event.ActionEvent;

import javax.swing.Action;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.ui.editor.JMDCEditorWorkflow;
import jsesh.ui.editor.workflow.CartoucheFlagState;

/// Makes the cartouches of the selection (or the cartouche around the cursor)
/// fill their tab cell, or not: `<-ra-ms->[fill]`.
///
/// Meant for a `JCheckBoxMenuItem`. The menu has to call [#refresh()] when it
/// is about to be shown: the state depends on the cursor.
@SuppressWarnings("serial")
public class ToggleCartoucheFillAction extends AbstractCoreViewAction {

    public static final String ID = "text.cartoucheFill";

    public ToggleCartoucheFillAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
        putValue(Action.SELECTED_KEY, false);
        setEnabled(false);
    }

    private JMDCEditorWorkflow workflow() {
        JSeshView view = (JSeshView) getActiveView();
        return view == null ? null : view.getEditor().getWorkflow();
    }

    /// Updates the state of the menu item: checked if all the cartouches
    /// concerned fill; disabled if there is no cartouche which can fill.
    public void refresh() {
        JMDCEditorWorkflow workflow = workflow();
        CartoucheFlagState state = workflow == null ? CartoucheFlagState.NONE : workflow.cartouches().getFillAtCaret();
        setEnabled(state != CartoucheFlagState.NONE);
        putValue(Action.SELECTED_KEY, state == CartoucheFlagState.ON);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        JMDCEditorWorkflow workflow = workflow();
        if (workflow == null) {
            return;
        }
        // Mixed selections are made to fill.
        boolean fill = workflow.cartouches().getFillAtCaret() != CartoucheFlagState.ON;
        workflow.cartouches().setFillAtCaret(fill);
        refresh();
    }
}
