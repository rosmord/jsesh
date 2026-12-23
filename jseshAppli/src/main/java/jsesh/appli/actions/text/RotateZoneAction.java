/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.text;

import java.awt.event.ActionEvent;

import jhd.applicationframework.app.Application;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;
import javax.swing.SwingUtilities;

import jsesh.model.ZoneParameters;
import jsesh.model.operations.ModelOperation;
import jsesh.document.caret.MDCCaret;
import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.editor.MDCModelEditionListener;

/// Rotates the zone around the cursor by a fixed angle, if this zone is in a
/// free zone (only these can be rotated). The change can be undone.
@SuppressWarnings("serial")
public class RotateZoneAction extends AbstractCoreViewAction {

    public static final String LEFT_ID = "text.rotateZoneLeft";
    public static final String RIGHT_ID = "text.rotateZoneRight";

    /// The angle of one step, in degrees.
    public static final int STEP = 15;

    private final int delta;

    /// @param clockwise true for the clockwise action ([#RIGHT_ID]).
    public RotateZoneAction(Application<JSeshView> app, JSeshView view, boolean clockwise) {
        super(app, view);
        this.delta = clockwise ? STEP : -STEP;
        BundleHelper.getInstance().configureActionWithID(this, clockwise ? RIGHT_ID : LEFT_ID);
    }

    /// Makes the action enabled only when the cursor is in a zone of a free
    /// zone, and follows the cursor and the text from now on.
    ///
    /// @param editor the editor of the view this action belongs to.
    public void follow(JMDCEditor editor) {
        editor.getWorkflow().addMDCModelListener(new MDCModelEditionListener() {
            @Override
            public void caretChanged(MDCCaret caret) {
                update(editor);
            }

            @Override
            public void textEdited(ModelOperation op) {
                update(editor);
            }

            @Override
            public void textChanged() {
                update(editor);
            }
        });
        update(editor);
    }

    /// Updates the enabled state, once the change being notified is over (the
    /// cursor may not be valid yet in the middle of an edit).
    private void update(JMDCEditor editor) {
        SwingUtilities.invokeLater(() -> {
            try {
                setEnabled(editor.getWorkflow().zones().isCurrentZoneInFreeZone());
            } catch (RuntimeException ex) {
                setEnabled(false);
            }
        });
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        viewCore().ifPresent(v -> {
            JMDCEditor editor = v.getEditor();
            if (editor.getWorkflow().zones().isCurrentZoneInFreeZone()) {
                editor.getWorkflow().zones().getParametersAtCaret().ifPresent(
                        (ZoneParameters p) -> editor.getWorkflow().zones()
                                .setParametersAtCaret(p.withRotation(p.rotation() + delta)));
            }
            editor.requestFocusInWindow();
        });
    }
}
