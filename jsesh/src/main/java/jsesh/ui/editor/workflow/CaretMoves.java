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
import jsesh.model.AlphabeticCharacter;
import jsesh.model.CaretGranularity;
import jsesh.model.HieroglyphicText;
import jsesh.model.ItemSequence;
import jsesh.model.MDCMark;
import jsesh.model.MDCPosition;
import jsesh.model.TextScope;
import jsesh.model.ZoneContent;

/// Moves of the cursor, and the selection.
///
/// A move of the cursor removes the selection, ends the sign being typed, and
/// adapts the input mode to the text around the new position (typing after a
/// word continues the word). The `expandSelection...` methods move the cursor
/// but keep (or create) the mark.
///
/// Obtained from the workflow (`JMDCEditorWorkflow#moves()`).
public final class CaretMoves {

    private final EditingSession session;

    /// Can the cursor stand inside quadrats, or only between top-level items?
    private CaretGranularity granularity = CaretGranularity.QUADRAT;

    /// @param session the editing session shared with the workflow.
    public CaretMoves(EditingSession session) {
        this.session = session;
    }

    // ---- granularity ----

    /// @return the kind of positions the cursor can stand on.
    public CaretGranularity getGranularity() {
        return granularity;
    }

    /// Sets the kind of positions the cursor can stand on. Going back to
    /// [CaretGranularity#QUADRAT] moves a cursor which lies inside a quadrat
    /// back to the position before this quadrat.
    ///
    /// With both granularities, the cursor enters cartouches and sub-quadrats:
    /// their content is an editing *scope* (see [TextScope]), where the editor
    /// works exactly as at the top level of the text. With
    /// [CaretGranularity#INNER], [#next()] and [#previous()] (hence the arrow
    /// keys moving along the text) also stop inside the quadrats. There, the
    /// insertion of signs, `doBackspace` and `doDelete` edit the quadrat around
    /// the cursor (see [jsesh.model.InnerEdit]), and the cursor stays inside it
    /// when possible. All other commands (selection, word movements, sign
    /// modifications...) work on the gap of the scope just before the quadrat
    /// which contains the cursor.
    ///
    /// @param granularity the new granularity.
    public void setGranularity(CaretGranularity granularity) {
        this.granularity = granularity;
        if (granularity == CaretGranularity.QUADRAT) {
            session.getCaret().snapToScopeLevel();
        }
    }

    // ---- moves of the cursor ----

    /// Puts the cursor at a position.
    ///
    /// @param position a position in the whole text; nothing is done if null.
    public void setCursor(MDCPosition position) {
        if (position != null) {
            session.forgetPossibilities();
            session.getCaret().setInsertPosition(position);
            session.interruptTyping();
            session.followCaret();
        }
    }

    /// Moves the cursor to the next stop (quadrat, or position in a quadrat,
    /// according to the granularity).
    public void next() {
        session.forgetPossibilities();
        session.getCaret().moveInsert(1, granularity);
        endMove();
    }

    /// Moves the cursor to the previous stop.
    public void previous() {
        session.forgetPossibilities();
        session.getCaret().moveInsert(-1, granularity);
        endMove();
    }

    /// Moves the cursor to the start of the next line (see [#verticalPosition(boolean)]).
    public void down() {
        session.getCaret().setInsertPosition(verticalPosition(true));
        endMove();
    }

    /// Moves the cursor to the start of the previous line.
    ///
    /// The horizontal position is not kept (yet).
    public void up() {
        session.getCaret().setInsertPosition(verticalPosition(false));
        endMove();
    }

    /// Moves the cursor to the beginning of the current line.
    public void toLineStart() {
        session.forgetPossibilities();
        EditingScope scope = session.scope();
        MDCCaret caret = session.getCaret();
        caret.setInsertPosition(scope.toTextPosition(scope.getLineFirstPosition(caret.getLocalInsertPosition())));
        endMove();
    }

    /// Moves the cursor to the end of the current line.
    public void toLineEnd() {
        session.forgetPossibilities();
        EditingScope scope = session.scope();
        MDCCaret caret = session.getCaret();
        caret.setInsertPosition(scope.toTextPosition(scope.getLineLastPosition(caret.getLocalInsertPosition())));
        endMove();
    }

    /// Moves the cursor to the end of the current (or next) word of
    /// alphabetic text; outside of text, moves to the next position.
    public void nextWord() {
        session.forgetPossibilities();
        moveToWordBoundary(1);
        endMove();
    }

    /// Moves the cursor to the start of the current (or previous) word of
    /// alphabetic text; outside of text, moves to the previous position.
    public void previousWord() {
        session.forgetPossibilities();
        moveToWordBoundary(-1);
        endMove();
    }

    /// After a move of the cursor: no selection, no sign being typed, and the
    /// input mode follows the text.
    private void endMove() {
        session.getCaret().unsetMark();
        session.interruptTyping();
        session.followCaret();
    }

    // ---- selection ----

    /// Expands (or restricts) the selection, by moving the cursor and keeping
    /// the mark (set at the cursor if there is none).
    ///
    /// @param dir -1 or 1 for the previous or next stop; -2 or 2 for the start
    ///        of the previous or next line.
    public void expandSelection(int dir) {
        MDCCaret caret = session.getCaret();
        if (!caret.hasMark()) {
            caret.setMarkPosition(caret.getInsertExactPosition());
        }
        switch (dir) {
            case 1, -1 -> caret.moveInsert(dir, granularity);
            case 2 -> caret.setInsertPosition(verticalPosition(true));
            case -2 -> caret.setInsertPosition(verticalPosition(false));
            default -> throw new IllegalArgumentException("Unexpected dir " + dir);
        }
    }

    /// Expands the selection to the next (`dir > 0`) or previous (`dir < 0`)
    /// word boundary.
    public void expandSelectionByWord(int dir) {
        MDCCaret caret = session.getCaret();
        if (!caret.hasMark()) {
            caret.setMarkPosition(caret.getInsertExactPosition());
        }
        moveToWordBoundary(dir);
    }

    /// Selects the whole text.
    public void selectAll() {
        session.forgetPossibilities();
        MDCCaret caret = session.getCaret();
        caret.setInsertPosition(session.getModel().buildFirstPosition());
        caret.setMarkPosition(session.getModel().getLastPosition());
        session.interruptTyping();
    }

    /// Selects the line around the cursor, in the current scope.
    public void selectCurrentLine() {
        session.forgetPossibilities();
        EditingScope scope = session.scope();
        MDCCaret caret = session.getCaret();
        List<MDCPosition> limits = scope.getLineLimitsAround(caret.getLocalInsertPosition());
        caret.setInsertPosition(scope.toTextPosition(limits.get(0)));
        caret.setMarkPosition(scope.toTextPosition(limits.get(1)));
    }

    /// Selects the page around the cursor, in the current scope.
    public void selectCurrentPage() {
        session.forgetPossibilities();
        EditingScope scope = session.scope();
        MDCCaret caret = session.getCaret();
        List<MDCPosition> limits = scope.getPageLimitsAround(caret.getLocalInsertPosition());
        caret.setInsertPosition(scope.toTextPosition(limits.get(0)));
        caret.setMarkPosition(scope.toTextPosition(limits.get(1)));
    }

    /// Selects the page of the whole text around the cursor, even when the
    /// cursor is inside a zone or a cartouche (unlike [#selectCurrentPage()],
    /// which selects the page of the current scope). Used by the exports,
    /// which can only export top items.
    public void selectCurrentTextPage() {
        session.forgetPossibilities();
        MDCCaret caret = session.getCaret();
        List<MDCPosition> limits = session.getModel()
                .getPageLimitsAround(caret.getInsert().getTopLevelPosition());
        caret.setInsertPosition(limits.get(0));
        caret.setMarkPosition(limits.get(1));
    }

    /// Removes the selection; the cursor stays where it is.
    public void clearSelection() {
        session.getCaret().unsetMark();
        session.interruptTyping();
    }

    /// Puts the mark (the other end of the selection) at a position.
    ///
    /// @param position a position in the whole text; nothing is done if null.
    public void setMark(MDCPosition position) {
        if (position != null) {
            session.forgetPossibilities();
            MDCCaret caret = session.getCaret();
            caret.setMark(new MDCMark(caret.getModel(), position));
            session.interruptTyping();
        }
    }

    /// Puts the mark at the cursor (an empty selection, to be expanded).
    public void setMarkToCursor() {
        session.forgetPossibilities();
        MDCCaret caret = session.getCaret();
        caret.setMarkPosition(caret.getInsertExactPosition());
        session.interruptTyping();
    }

    // ---- computing positions ----

    /// Moves the insertion point to the next (`dir > 0`) or previous word
    /// boundary, in the current scope.
    private void moveToWordBoundary(int dir) {
        EditingScope scope = session.scope();
        ItemSequence items = scope.getSequence();
        MDCPosition current = session.getCaret().getLocalInsertPosition();
        MDCPosition target = dir > 0 ? nextWordPosition(items, current) : previousWordPosition(items, current);
        session.getCaret().setInsertPosition(scope.toTextPosition(target));
    }

    /// The position after the next word: skips spaces, then letters, staying
    /// in the same run of text.
    private static MDCPosition nextWordPosition(ItemSequence items, MDCPosition position) {
        int n = items.getNumberOfChildren();
        int index = position.getIndex();
        if (index >= n) {
            return new MDCPosition(n);
        }
        if (!(items.getItemAt(index) instanceof AlphabeticCharacter first)) {
            return new MDCPosition(index + 1);
        }
        int i = index;
        while (i < n && items.getItemAt(i) instanceof AlphabeticCharacter c
                && c.isSameScriptAs(first) && c.isSpace()) {
            i++;
        }
        while (i < n && items.getItemAt(i) instanceof AlphabeticCharacter c
                && c.isSameScriptAs(first) && !c.isSpace()) {
            i++;
        }
        return new MDCPosition(i);
    }

    /// The position before the previous word: skips spaces, then letters,
    /// staying in the same run of text.
    private static MDCPosition previousWordPosition(ItemSequence items, MDCPosition position) {
        int index = position.getIndex();
        if (index <= 0) {
            return new MDCPosition(0);
        }
        if (!(items.getItemAt(index - 1) instanceof AlphabeticCharacter last)) {
            return new MDCPosition(index - 1);
        }
        int i = index;
        while (i > 0 && items.getItemAt(i - 1) instanceof AlphabeticCharacter c
                && c.isSameScriptAs(last) && c.isSpace()) {
            i--;
        }
        while (i > 0 && items.getItemAt(i - 1) instanceof AlphabeticCharacter c
                && c.isSameScriptAs(last) && !c.isSpace()) {
            i--;
        }
        return new MDCPosition(i);
    }

    /// The start of the next (or previous) line, from the insertion point.
    ///
    /// Lines are those of the innermost text with lines around the insertion
    /// point: the content of a zone, or the text itself (a cartouche is a single
    /// line). From the last (or first) line of a zone, the move goes on in the
    /// enclosing text, from the zone.
    ///
    /// @param down true to move down, false to move up.
    /// @return the new insertion position.
    private MDCPosition verticalPosition(boolean down) {
        MDCCaret caret = session.getCaret();
        HieroglyphicText text = caret.getModel();
        MDCPosition position = caret.getInsertExactPosition();
        TextScope textScope = TextScope.containing(text, position);
        while (true) {
            while (!textScope.isRoot() && !(textScope.resolve(text) instanceof ZoneContent)) {
                textScope = textScope.enclosing(text);
            }
            EditingScope scope = new EditingScope(session.getModel(), textScope);
            MDCPosition local = new MDCPosition(textScope.localIndexOf(position));
            Optional<MDCPosition> result = down ? scope.getDownPosition(local) : scope.getUpPosition(local);
            if (result.isPresent()) {
                return scope.toTextPosition(result.get());
            }
            if (textScope.isRoot()) {
                return scope.toTextPosition(down ? scope.getLastPosition() : scope.getLineFirstPosition(local));
            }
            // First or last line of a zone: go on from the zone, in the
            // enclosing text.
            position = MDCPosition.of(textScope.getPath());
            textScope = textScope.enclosing(text);
        }
    }
}
