/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.workflow;

import java.util.List;
import java.util.Optional;

import jsesh.document.EditingScope;
import jsesh.document.caret.MDCCaret;
import jsesh.model.ItemSequence;
import jsesh.model.MDCPosition;
import jsesh.model.Picture;
import jsesh.model.PictureParameters;
import jsesh.model.TextScope;
import jsesh.model.ZoneContent;

/// Editing of pictures (`%picture`): inserting one, and changing the picture
/// around the cursor.
///
/// The commands which change a picture work on the selection, if it is one
/// picture; else on the item just before the cursor, if it is a picture; else
/// on the item just after it.
///
/// Moving a picture in a free zone with the mouse is done by
/// [ZoneEditing#moveFreeItem(MDCPosition, int, int)], as for zones.
///
/// Obtained from the workflow (`JMDCEditorWorkflow#pictures()`).
public final class PictureEditing {

    private final EditingSession session;

    /// @param session the editing session shared with the workflow.
    public PictureEditing(EditingSession session) {
        this.session = session;
    }

    /// Inserts a picture at the cursor (replacing the selection, if any). In a
    /// free zone, it is placed at the position of its parameters.
    ///
    /// Pictures can't be placed in a cartouche: there, nothing is done.
    ///
    /// @param parameters the picture (its `ref`), its position and size.
    /// @return true if the picture was inserted.
    public boolean insert(PictureParameters parameters) {
        session.interruptTyping();
        Picture picture = new Picture(parameters);
        EditingScope scope = session.scope();
        if (!scope.accepts(List.of(picture))) {
            return false;
        }
        MDCCaret caret = session.getCaret();
        MDCPosition minPos = caret.getLocalMinPosition();
        MDCPosition maxPos = caret.getLocalMaxPosition();
        session.clearMark();
        scope.replaceElement(minPos, maxPos, picture);
        session.interruptTyping();
        return true;
    }

    /// The parameters of the picture around the cursor.
    ///
    /// @return the parameters, or empty if there is no picture there.
    public Optional<PictureParameters> getParametersAtCaret() {
        return pictureAtCaret().map(l -> l.picture().getParameters());
    }

    /// Is the picture around the cursor in a free zone (where it has a
    /// position)?
    public boolean isInFreeZone() {
        return pictureAtCaret()
                .map(l -> l.picture().getParent() instanceof ZoneContent c && c.isFree())
                .orElse(false);
    }

    /// Changes the picture around the cursor. The change can be undone; the
    /// cursor and the selection stay where they were.
    ///
    /// @param parameters the new parameters (`ref`, position and size).
    /// @return false if there is no picture there.
    public boolean setParametersAtCaret(PictureParameters parameters) {
        Optional<PictureLocation> location = pictureAtCaret();
        if (location.isEmpty()) {
            return false;
        }
        PictureLocation l = location.get();
        MDCCaret caret = session.getCaret();
        MDCPosition cursor = caret.getInsertExactPosition();
        MDCPosition mark = caret.hasMark() ? caret.getMarkPosition() : null;
        EditingScope scope = new EditingScope(session.getModel(), l.scope());
        scope.replaceElement(new MDCPosition(l.index()), new MDCPosition(l.index() + 1),
                l.picture().withParameters(parameters));
        caret.setInsertPosition(cursor);
        if (mark != null) {
            caret.setMarkPosition(mark);
        }
        session.interruptTyping();
        return true;
    }

    /// Where the picture concerned by the picture commands is: its scope and
    /// index.
    private record PictureLocation(TextScope scope, int index, Picture picture) {
    }

    /// The picture the picture commands work on (see the class comment).
    private Optional<PictureLocation> pictureAtCaret() {
        MDCCaret caret = session.getCaret();
        TextScope current = caret.getScope();
        ItemSequence sequence = current.resolve(caret.getModel());
        int min = caret.getLocalMinPosition().getIndex();
        int max = caret.getLocalMaxPosition().getIndex();
        List<Integer> candidates = caret.hasSelection()
                ? (max - min == 1 ? List.of(min) : List.of())
                : List.of(min - 1, min);
        for (int i : candidates) {
            if (i >= 0 && i < sequence.getNumberOfChildren() && sequence.getItemAt(i) instanceof Picture p) {
                return Optional.of(new PictureLocation(current, i, p));
            }
        }
        return Optional.empty();
    }
}
