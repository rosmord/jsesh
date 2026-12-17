/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.workflow;

import java.util.List;

import jsesh.document.EditingScope;
import jsesh.document.HieroglyphicTextModel;
import jsesh.document.caret.MDCCaret;
import jsesh.model.TopItem;

/// What the editing commands of a domain (insertions, zones, cartouches...)
/// share with the editor's workflow: the text, the caret, and a way of ending
/// the sign being typed.
///
/// The commands don't know about the state of typing itself (the code being
/// typed, the separator, the list of possible signs): they only tell the
/// workflow that a command is starting, with [#interruptTyping()] or
/// [#commitTyping()], and that the selection must go, with [#clearMark()].
///
/// The text model and the caret can change (when a new text is edited): ask
/// for them each time, don't keep them.
///
/// Implemented by a private inner class of the workflow
/// (`jsesh.ui.editor.JMDCEditorWorkflow`), so that the `*Editing` classes can
/// also be tested against a small fake session.
public interface EditingSession {

    /// @return the text being edited.
    HieroglyphicTextModel getModel();

    /// @return the cursor and selection.
    MDCCaret getCaret();

    /// The editing scope of the cursor (the text, or the content of a
    /// cartouche or a zone). A new, short-lived object.
    default EditingScope scope() {
        return new EditingScope(getModel(), getCaret().getScope());
    }

    /// A copy of the selected items, in the scope of the cursor.
    ///
    /// @return the items, or an empty list if nothing is selected.
    default List<TopItem> selectedItems() {
        MDCCaret caret = getCaret();
        if (!caret.hasMark()) {
            return List.of();
        }
        return scope().getTopItemsBetween(caret.getLocalMinPosition(), caret.getLocalMaxPosition());
    }

    /// Ends the sign being typed: the list of possible signs is forgotten, and
    /// the next sign won't be grouped with the previous one.
    void interruptTyping();

    /// Forgets the list of possible signs for the last sign typed (the next
    /// "possibility" key won't replace it), but keeps the separator typed
    /// (`:`, `*`...), unlike [#interruptTyping()]. Used when the last sign
    /// itself is changed (rotated, resized...).
    void forgetPossibilities();

    /// Ends the sign being typed by putting it in the text, as a space would
    /// (the code typed so far becomes a sign, grouped with the previous one if
    /// a separator was typed). Commands which insert an item after what is
    /// being typed (a line break, a tab) use this, not [#interruptTyping()].
    void commitTyping();

    /// Removes the selection (the mark), and ends the grouping with the
    /// previous sign.
    void clearMark();

    /// After a move of the cursor, adapts the input mode to the text around it
    /// (typing after a word continues the word, after hieroglyphs types
    /// hieroglyphs).
    void followCaret();
}
