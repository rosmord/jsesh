/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.actions.view;

import java.awt.event.ActionEvent;
import java.beans.PropertyChangeListener;

import javax.swing.Action;

import org.jhotdraw_7_6.app.Application;
import org.jhotdraw_7_6.app.View;

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.documentview.JSeshView;
import jsesh.jhotdraw.utils.AbstractCoreViewAction;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;

/// The two toolbar buttons which switch the whole document between
/// left-to-right and right-to-left, and between lines and columns.
///
/// They give back the one-click access of the former *File ▸ Format* menu;
/// the same settings are in *File ▸ Document Settings… ▸ Layout*. "Selected"
/// means right-to-left, or columns.
@SuppressWarnings("serial")
public final class ToggleDocumentLayoutAction extends AbstractCoreViewAction {

    public static final String DIRECTION_ID = "format.toggleTextDirection";
    public static final String ORIENTATION_ID = "format.toggleTextOrientation";

    private final boolean direction;

    /// Follows the document (Document Settings, file loading...).
    private final PropertyChangeListener documentListener = e -> updateState();

    private ToggleDocumentLayoutAction(Application app, View view, String id, boolean direction) {
        super(app, view);
        this.direction = direction;
        BundleHelper.getInstance().configureActionWithID(this, id);
        if (view != null) {
            view.addPropertyChangeListener(documentListener);
        }
        putValue(Action.SELECTED_KEY, false);
    }

    public static ToggleDocumentLayoutAction direction(Application app, View view) {
        return new ToggleDocumentLayoutAction(app, view, DIRECTION_ID, true);
    }

    public static ToggleDocumentLayoutAction orientation(Application app, View view) {
        return new ToggleDocumentLayoutAction(app, view, ORIENTATION_ID, false);
    }

    /// Makes the button follow the document.
    public void updateState() {
        if (getActiveView() instanceof JSeshView view && view.getEditor() != null) {
            boolean selected = direction
                    ? view.getEditor().getTextDirection() == TextDirection.RIGHT_TO_LEFT
                    : view.getEditor().getTextOrientation() == TextOrientation.VERTICAL;
            putValue(Action.SELECTED_KEY, selected);
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (getActiveView() instanceof JSeshView view) {
            if (direction) {
                boolean rtl = view.getEditor().getTextDirection() == TextDirection.RIGHT_TO_LEFT;
                view.setTextDirection(rtl ? TextDirection.LEFT_TO_RIGHT : TextDirection.RIGHT_TO_LEFT);
            } else {
                boolean vertical = view.getEditor().getTextOrientation() == TextOrientation.VERTICAL;
                view.setTextOrientation(vertical ? TextOrientation.HORIZONTAL : TextOrientation.VERTICAL);
            }
            updateState();
            view.getEditor().requestFocusInWindow();
        }
    }
}
