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
import jhd.applicationframework.app.action.AbstractViewAction;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.ui.editor.EditorDisplayOptions;

/// Shows or hides the limits of the zones (`%zone(...)`) of a document window, which
/// are otherwise invisible.
///
/// The setting belongs to the window and is not saved; printing and exports never
/// show the limits. Meant for a `JCheckBoxMenuItem`, which follows the editor's
/// option (other commands, as *New zone*, may turn the limits on).
@SuppressWarnings("serial")
public class ToggleZoneLimitsAction extends AbstractViewAction<JSeshView> {

    public static final String ID = "view.toggleZoneLimits";

    public ToggleZoneLimitsAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
        putValue(Action.SELECTED_KEY, false);
        if (view.getEditor() != null) {
            EditorDisplayOptions options = view.getEditor().getDisplayOptions();
            putValue(Action.SELECTED_KEY, options.isShowZoneLimits());
            options.addPropertyChangeListener(e -> {
                if (EditorDisplayOptions.SHOW_ZONE_LIMITS_PROPERTY.equals(e.getPropertyName())) {
                    putValue(Action.SELECTED_KEY, e.getNewValue());
                }
            });
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        JSeshView view = (JSeshView) getActiveView();
        if (view != null) {
            boolean show = !view.getEditor().getDisplayOptions().isShowZoneLimits();
            view.getEditor().getDisplayOptions().setShowZoneLimits(show);
            putValue(Action.SELECTED_KEY, show);
        }
    }
}
