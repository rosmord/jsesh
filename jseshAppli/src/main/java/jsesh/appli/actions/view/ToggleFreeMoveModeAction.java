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
import jsesh.ui.editor.JMDCEditor;

/// Turns the free move mode of the editor on or off: in this mode, dragging a
/// zone or a picture of a free zone moves it (as Alt-drag does), and dragging
/// elsewhere doesn't select text.
///
/// The state belongs to the window and is not saved. The button follows the
/// editor ([JMDCEditor#FREE_MOVE_MODE_PROPERTY]).
@SuppressWarnings("serial")
public class ToggleFreeMoveModeAction extends AbstractCoreViewAction {

    public static final String ID = "view.toggleFreeMoveMode";

    public ToggleFreeMoveModeAction(Application<JSeshView> app, JSeshView view) {
        super(app, view);
        BundleHelper.getInstance().configureActionWithID(this, ID);
        putValue(Action.SELECTED_KEY, false);
    }

    /// Makes the button follow the free move mode of the editor of the window.
    ///
    /// @param editor the editor of the view this action belongs to.
    public void follow(JMDCEditor editor) {
        editor.addPropertyChangeListener(JMDCEditor.FREE_MOVE_MODE_PROPERTY,
                e -> putValue(Action.SELECTED_KEY, e.getNewValue()));
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (getActiveView() instanceof JSeshView view) {
            JMDCEditor editor = view.getEditor();
            editor.setFreeMoveMode(!editor.isFreeMoveMode());
            putValue(Action.SELECTED_KEY, editor.isFreeMoveMode());
            editor.requestFocusInWindow();
        }
    }
}
