/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.workflow;

import jsesh.document.EditingScope;
import jsesh.document.caret.MDCCaret;
import jsesh.model.Hieroglyph;
import jsesh.model.MDCPosition;
import jsesh.model.Philology;

/// Philological markup: editor's additions, erased signs, and so on
/// (`[& ... &]`, `[[ ... ]]`...).
///
/// The document decides how the markup is represented
/// (`HieroglyphicTextModel#isPhilologyIsSign()`):
///
/// - as **signs** (the default for documents): an opening and a closing sign,
///   independent items of the text;
/// - as a **structure**: a [Philology] item, which contains the marked text.
///
/// Obtained from the workflow (`JMDCEditorWorkflow#philology()`).
public final class PhilologyEditing {

    private final EditingSession session;

    /// @param session the editing session shared with the workflow.
    public PhilologyEditing(EditingSession session) {
        this.session = session;
    }

    /// Marks the selection.
    ///
    /// - As signs: inserts the opening sign before the selection and the
    ///   closing one after it, and puts the cursor after the closing sign. With
    ///   no selection, the two signs are inserted at the cursor. Undo removes
    ///   one sign at a time.
    /// - As a structure: replaces the selection by a [Philology] which contains
    ///   it (an empty one, if nothing is selected).
    ///
    /// @param type the kind of markup, as a *structure* code of
    ///        [jsesh.model.constants.SymbolCodes]: `ERASEDSIGNS`,
    ///        `EDITORADDITION`, `EDITORSUPERFLUOUS`, `PREVIOUSLYREADABLE`,
    ///        `SCRIBEADDITION`... The signs used in the other representation
    ///        have the codes `type * 2` (opening) and `type * 2 + 1` (closing),
    ///        e.g. `BEGINEDITORADDITION` and `ENDEDITORADDITION` for
    ///        `EDITORADDITION`.
    /// @return true if the markup was added; false if the selection can't be
    ///         put in a structure.
    public boolean add(int type) {
        boolean result;
        session.forgetPossibilities();
        if (session.getModel().isPhilologyIsSign()) {
            EditingScope scope = session.scope();
            MDCCaret caret = session.getCaret();
            MDCPosition max = caret.getLocalMaxPosition();
            MDCPosition min = caret.getLocalMinPosition();
            scope.insertElementAt(max, new Hieroglyph(type * 2 + 1).buildTopItem());
            scope.insertElementAt(min, new Hieroglyph(type * 2).buildTopItem());
            caret.setInsertPosition(scope.toTextPosition(scope.getNextPosition(max, 1)));
            result = true;
        } else {
            result = GroupingHelper.wrapSelection(session, list -> new Philology(type, list).buildTopItem());
        }
        session.interruptTyping();
        return result;
    }
}
