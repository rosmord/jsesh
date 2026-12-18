/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.workflow;

import jsesh.document.caret.MDCCaret;
import jsesh.model.MDCPosition;
import jsesh.model.ZoneParameters;

/// Tries settings on a zone, before keeping them or giving them up.
///
/// Each [#apply(ZoneParameters)] starts again from the original zone. Hence,
/// however many settings were tried, the ones which are kept make **one** step
/// in the undo history. The text must not be edited by other means while the
/// preview is in use.
///
/// Obtained from [ZoneEditing#previewParametersAtCaret()].
public final class ZoneParametersPreview {

    private final ZoneEditing zones;
    private final EditingSession session;
    /// The cursor and the selection before the preview (`mark` may be null).
    private final MDCPosition cursor;
    private final MDCPosition mark;
    /// Is the text currently changed by the preview?
    private boolean applied = false;

    ZoneParametersPreview(ZoneEditing zones, EditingSession session) {
        this.zones = zones;
        this.session = session;
        MDCCaret caret = session.getCaret();
        this.cursor = caret.getInsertExactPosition();
        this.mark = caret.hasMark() ? caret.getMark().getPosition() : null;
    }

    /// Gives the zone some settings, replacing those applied before. To keep
    /// them, nothing else has to be done.
    ///
    /// @param parameters the new settings.
    public void apply(ZoneParameters parameters) {
        cancel();
        applied = zones.setParametersAtCaret(parameters);
    }

    /// Puts back the zone, the cursor and the selection as they were.
    public void cancel() {
        if (!applied) {
            return;
        }
        session.getModel().cancelLastChange();
        applied = false;
        MDCCaret caret = session.getCaret();
        caret.setInsertPosition(cursor);
        if (mark != null) {
            caret.setMarkPosition(mark);
        }
    }
}
