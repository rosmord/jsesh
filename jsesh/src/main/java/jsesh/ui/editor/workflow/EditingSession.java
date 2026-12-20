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
/// share with the editor's workflow: the text and the caret.
///
/// ## The typing in progress
///
/// The commands don't know about the state of typing (the code being typed,
/// the separator, the list of possible signs), and normally they don't have
/// to do anything about it: the workflow watches the text and the caret, and
/// any change made by a command ends the typing in progress (the
/// possibilities are forgotten, and the next sign won't be grouped with the
/// previous one). A command which changes nothing leaves it alone.
///
/// Two methods are there for the commands which need a different behaviour:
///
/// - [#commitTyping()]: *before* the command, put the sign being typed in the
///   text (a line break goes after it);
/// - [#keepingSeparator(Runnable)]: the changes made keep the separator (a
///   change of the last sign, between `A1:` and `B1`).
///
/// And after a *move* of the cursor, [#followCaret()] adapts the input mode
/// to the text around it.
///
/// The text model and the caret can change (when a new text is edited): ask
/// for them each time, don't keep them.
///
/// Implemented by a private inner class of the workflow
/// (`jsesh.ui.editor.JMDCEditorWorkflow`).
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

    /// Ends the sign being typed by putting it in the text, as a space would
    /// (the code typed so far becomes a sign, grouped with the previous one if
    /// a separator was typed). Commands which insert an item after what is
    /// being typed (a line break, a tab) call this first.
    void commitTyping();

    /// Runs a command whose changes of the text keep the separator typed
    /// (`:`, `*`...): the possibilities of the last sign are forgotten, but
    /// the next sign is still grouped with it. Used when the last sign itself
    /// is changed (rotated, resized...): `A1:`, *reverse*, `B1` gives
    /// `A1:B1`.
    ///
    /// @param command the command.
    void keepingSeparator(Runnable command);

    /// After a move of the cursor, adapts the input mode to the text around it
    /// (typing after a word continues the word, after hieroglyphs types
    /// hieroglyphs).
    void followCaret();
}
