/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.workflow;

import java.io.StringWriter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;

import jsesh.document.EditingScope;
import jsesh.document.caret.MDCCaret;
import jsesh.io.mdc.MdCModelWriter;
import jsesh.model.HieroglyphicText;
import jsesh.model.ItemSequence;
import jsesh.model.LineBreak;
import jsesh.model.LineEnd;
import jsesh.model.MDCPosition;
import jsesh.model.PageBreak;
import jsesh.model.Superscript;
import jsesh.model.Tab;
import jsesh.model.TabLine;
import jsesh.model.TextScope;
import jsesh.model.TopItem;
import jsesh.model.ZoneContent;
import jsesh.parser.MDCSyntaxError;
import jsesh.sharedvocabulary.LineAlignment;

/// Editing of lines: line and page breaks, the alignment of lines, dynamic
/// tabs (`%tab`), line numbers, and the MdC of the current line (for the MdC
/// field under the editor).
///
/// Most commands work in the innermost text with lines around the cursor: the
/// content of a zone, or the text itself. A cartouche is a single line of the
/// text around it.
///
/// Obtained from the workflow (`JMDCEditorWorkflow#lines()`).
public final class LineEditing {

    private final EditingSession session;

    /// @param session the editing session shared with the workflow.
    public LineEditing(EditingSession session) {
        this.session = session;
    }

    // ---- breaks ----

    /// Inserts a line break (`!`) at the cursor, after the sign being typed.
    /// The new break has the alignment of the line where it is inserted, so
    /// that both parts of the line keep it.
    public void insertLineBreak() {
        session.commitTyping();
        session.scope().insertElementAt(session.getCaret().getLocalInsertPosition(),
                new LineBreak(alignmentForNewBreak()).buildTopItem());
    }

    /// Inserts a page break (`!!`) at the cursor, after the sign being typed.
    /// In a zone, where a page break makes no sense, inserts a line break.
    public void insertPageBreak() {
        if (!linesScope().isRoot()) {
            insertLineBreak();
            return;
        }
        session.commitTyping();
        session.scope().insertElementAt(session.getCaret().getLocalInsertPosition(),
                new PageBreak(alignmentForNewBreak()).buildTopItem());
    }

    /// Inserts a line number (a superscript, `|vo, 3-`) at the cursor.
    ///
    /// @param line the text of the line number.
    public void insertLineNumber(String line) {
        session.interruptTyping();
        session.scope().insertElementAt(session.getCaret().getLocalInsertPosition(), new Superscript(line));
    }

    // ---- line alignment ----

    /// The alignment of the lines touched by the selection (or of the line of
    /// the cursor).
    ///
    /// The last line of a text or zone, when it has no line break, takes the
    /// alignment of the line before it.
    ///
    /// @return the alignment, or empty if the lines have different alignments.
    public Optional<LineAlignment> getAlignmentAtCaret() {
        TextScope linesScope = linesScope();
        ItemSequence sequence = linesScope.resolve(session.getCaret().getModel());
        Set<LineAlignment> found = EnumSet.noneOf(LineAlignment.class);
        for (int end : selectedLineEnds(linesScope)) {
            found.add(alignmentOfLineEndingAt(sequence, end));
        }
        return found.size() == 1 ? Optional.of(found.iterator().next()) : Optional.empty();
    }

    /// Changes the alignment of the lines touched by the selection (or of the
    /// line of the cursor). The change is undone in one step, and the cursor
    /// and selection stay.
    ///
    /// The alignment is written on the line breaks which end the lines. If the
    /// last line of the text (or zone) has no line break, one is added after
    /// it, unless it already gets the new alignment from the line before it.
    ///
    /// @param alignment the new alignment.
    public void setAlignment(LineAlignment alignment) {
        session.interruptTyping();
        MDCCaret caret = session.getCaret();
        HieroglyphicText text = caret.getModel();
        TextScope linesScope = linesScope();
        ItemSequence sequence = linesScope.resolve(text);
        int size = sequence.getNumberOfChildren();
        List<Integer> ends = selectedLineEnds(linesScope);
        int first = lineStart(sequence, ends.get(0));
        int lastEnd = ends.get(ends.size() - 1);
        int replacedEnd = Math.min(lastEnd + 1, size);
        List<TopItem> items = new ArrayList<>(sequence.getItemsBetween(first, replacedEnd));
        boolean changed = false;
        for (int end : ends) {
            if (end < size) {
                TopItem old = items.get(end - first);
                if (LineEnd.alignmentOf(old) != alignment) {
                    items.set(end - first, ((LineEnd) old).withAlignment(alignment));
                    changed = true;
                }
            }
        }
        if (lastEnd == size) {
            // The last line has no break: it takes the alignment of the line before it.
            int previousBreak = lineStart(sequence, lastEnd) - 1;
            LineAlignment inherited = previousBreak < 0 ? LineAlignment.START
                    : previousBreak >= first ? LineEnd.alignmentOf(items.get(previousBreak - first))
                    : LineEnd.alignmentOf(sequence.getItemAt(previousBreak));
            if (inherited != alignment) {
                items.add(new LineBreak(alignment));
                changed = true;
            }
        }
        if (!changed) {
            return;
        }
        MDCPosition insert = caret.getInsertExactPosition();
        MDCPosition mark = caret.hasMark() ? caret.getMark().getPosition() : null;
        EditingScope scope = new EditingScope(session.getModel(), linesScope);
        scope.replaceElement(new MDCPosition(first), new MDCPosition(replacedEnd), items);
        // The items before the end of the scope are unchanged: the positions are still valid.
        caret.setInsertPosition(insert);
        if (mark != null) {
            caret.setMarkPosition(mark);
        }
        session.interruptTyping();
    }

    // ---- dynamic tabs ----

    /// Inserts a dynamic tab (`%tab`) at the cursor, after the sign being typed.
    ///
    /// @return false if a tab can't be placed there (in a cartouche, for
    ///         instance).
    public boolean insertTab() {
        session.commitTyping();
        return session.scope().insertElementAt(session.getCaret().getLocalInsertPosition(), new Tab());
    }

    /// Moves the tab near the cursor to the next tab stop (see
    /// [#moveTab(int)]).
    ///
    /// @return false if there is no tab near the cursor.
    public boolean moveTabToNextStop() {
        return moveTab(1);
    }

    /// Moves the tab near the cursor to the previous tab stop (see
    /// [#moveTab(int)]).
    ///
    /// @return false if there is no tab near the cursor, or if it can't move
    ///         back (it would reach the stop of the previous tab, or stop 0).
    public boolean moveTabToPreviousStop() {
        return moveTab(-1);
    }

    /// Sets the alignment of the cell before the tab near the cursor (the tab
    /// is found as for [#moveTabToNextStop()]).
    ///
    /// @param alignment the new alignment.
    /// @return false if there is no tab near the cursor, or if it already has
    ///         this alignment.
    public boolean setTabAlignment(LineAlignment alignment) {
        return changeTabLine((line, position) -> {
            Tab tab = (Tab) line.get(position);
            if (tab.getAlignment() == alignment) {
                return Optional.empty();
            }
            List<TopItem> result = new ArrayList<>(line);
            result.set(position, tab.withAlignment(alignment));
            return Optional.of(result);
        });
    }

    /// Moves a tab to the next or previous tab stop, as
    /// [TabLine#moveTab(List, int, int)] does: the following tabs of the line
    /// move forward too if needed. The change is undone in one step, and the
    /// cursor and selection stay.
    ///
    /// The tab is the first one in the selection, or else the one just
    /// before the cursor, or else the one just after it.
    ///
    /// @param delta +1 for the next stop, -1 for the previous one.
    /// @return false if nothing was changed.
    private boolean moveTab(int delta) {
        return changeTabLine((line, position) -> TabLine.moveTab(line, position, delta));
    }

    /// Replaces the items of the line which contains the tab near the cursor.
    /// The change is undone in one step, and the cursor and selection stay.
    ///
    /// @param change computes the new items of the line from the items of the
    ///        line and the position of the tab in them; empty for "no change".
    /// @return false if nothing was changed.
    private boolean changeTabLine(
            BiFunction<List<? extends TopItem>, Integer, Optional<List<TopItem>>> change) {
        session.interruptTyping();
        MDCCaret caret = session.getCaret();
        TextScope linesScope = linesScope();
        ItemSequence sequence = linesScope.resolve(caret.getModel());
        int tabIndex = tabNearCaret(linesScope, sequence);
        if (tabIndex < 0) {
            return false;
        }
        int start = lineStart(sequence, tabIndex);
        int end = lineEnd(sequence, tabIndex);
        Optional<List<TopItem>> moved = change.apply(sequence.getItemsBetween(start, end), tabIndex - start);
        if (moved.isEmpty()) {
            return false;
        }
        MDCPosition insert = caret.getInsertExactPosition();
        MDCPosition mark = caret.hasMark() ? caret.getMark().getPosition() : null;
        EditingScope scope = new EditingScope(session.getModel(), linesScope);
        scope.replaceElement(new MDCPosition(start), new MDCPosition(end), moved.get());
        // The number of items is unchanged: the positions are still valid.
        caret.setInsertPosition(insert);
        if (mark != null) {
            caret.setMarkPosition(mark);
        }
        session.interruptTyping();
        return true;
    }

    /// The index of the tab a tab command works on, in a scope: the first tab
    /// in the selection, else the item just before the cursor, else the item
    /// just after it.
    ///
    /// @return the index of the tab in the sequence, or -1 if there is none.
    private int tabNearCaret(TextScope linesScope, ItemSequence sequence) {
        MDCCaret caret = session.getCaret();
        int a = linesScope.localIndexOf(caret.getInsertExactPosition());
        if (caret.hasMark()) {
            int b = linesScope.localIndexOf(caret.getMark().getPosition());
            for (int i = Math.min(a, b); i < Math.max(a, b); i++) {
                if (sequence.getItemAt(i) instanceof Tab) {
                    return i;
                }
            }
        }
        if (a > 0 && sequence.getItemAt(a - 1) instanceof Tab) {
            return a - 1;
        }
        if (a < sequence.getNumberOfChildren() && sequence.getItemAt(a) instanceof Tab) {
            return a;
        }
        return -1;
    }

    // ---- the current line as MdC ----

    /// The MdC of the current line of the text, with its final `!` or `!!`
    /// if any. The line is a line of the whole text: inside a cartouche or a
    /// zone, the line of the text which contains it.
    ///
    /// @return the MdC of the line.
    public String getCurrentLineAsMdc() {
        List<MDCPosition> limits = getLineLimits();
        StringWriter sw = new StringWriter();
        new MdCModelWriter().write(sw, session.getModel().getHieroglyphicText(),
                limits.get(0), limits.get(1));
        return sw.toString();
    }

    /// Replaces the current line of the text (see [#getCurrentLineAsMdc()])
    /// by some MdC. The cursor goes to the start of the line.
    ///
    /// @param mdc the new content of the line.
    /// @return false if the MdC is not correct (nothing is changed then).
    public boolean setCurrentLineFromMdc(String mdc) {
        session.interruptTyping();
        try {
            List<MDCPosition> limits = getLineLimits();
            session.getModel().replaceWithMDCText(limits.get(0), limits.get(1), mdc);
            session.getCaret().setInsertPosition(limits.get(0));
            session.interruptTyping();
            return true;
        } catch (MDCSyntaxError e) {
            return false;
        }
    }

    /// The limits of the current line of the text, including the final `!` or
    /// `!!` if any. These are top-level positions.
    private List<MDCPosition> getLineLimits() {
        MDCCaret caret = session.getCaret();
        HieroglyphicText text = caret.getModel();
        MDCPosition first = text.getLineFirstPosition(caret.getInsertPosition());
        MDCPosition second = text.getLineLastPosition(caret.getInsertPosition());
        if (text.hasNext(second)) {
            second = text.getNextPosition(second, 1);
        }
        return List.of(first, second);
    }

    // ---- finding the lines ----

    /// The alignment a new line break inserted at the cursor should have: the
    /// one of the line where it is inserted, so that both parts of the line
    /// keep it.
    private LineAlignment alignmentForNewBreak() {
        TextScope linesScope = linesScope();
        ItemSequence sequence = linesScope.resolve(session.getCaret().getModel());
        int gap = linesScope.localIndexOf(session.getCaret().getInsertExactPosition());
        return alignmentOfLineEndingAt(sequence, lineEnd(sequence, gap));
    }

    /// The innermost text with lines around the cursor (or the selection): the
    /// content of a zone, or the text itself. A cartouche is a single line of
    /// the text around it.
    private TextScope linesScope() {
        MDCCaret caret = session.getCaret();
        HieroglyphicText text = caret.getModel();
        TextScope scope = caret.getScope();
        while (!scope.isRoot() && !(scope.resolve(text) instanceof ZoneContent)) {
            scope = scope.enclosing(text);
        }
        return scope;
    }

    /// The ends of the lines touched by the selection (or of the line of the
    /// cursor) in a scope: the index of the break which ends each line, or the
    /// size of the sequence for a last line without break.
    ///
    /// A selection which ends at the very start of a line (just after a break)
    /// does not touch that line.
    private List<Integer> selectedLineEnds(TextScope linesScope) {
        MDCCaret caret = session.getCaret();
        ItemSequence sequence = linesScope.resolve(caret.getModel());
        int size = sequence.getNumberOfChildren();
        int a = linesScope.localIndexOf(caret.getInsertExactPosition());
        int b = caret.hasMark() ? linesScope.localIndexOf(caret.getMark().getPosition()) : a;
        int min = Math.min(a, b);
        int max = Math.max(a, b);
        if (max > min && sequence.getItemAt(max - 1).isBreak()) {
            max--;
        }
        List<Integer> ends = new ArrayList<>();
        int gap = min;
        while (true) {
            int end = lineEnd(sequence, gap);
            ends.add(end);
            if (end >= size || end + 1 > max) {
                break;
            }
            gap = end + 1;
        }
        return ends;
    }

    /// The index of the break which ends the line containing a gap, or the size
    /// of the sequence if the line has none.
    private static int lineEnd(ItemSequence sequence, int gap) {
        int i = gap;
        while (i < sequence.getNumberOfChildren() && !sequence.getItemAt(i).isBreak()) {
            i++;
        }
        return i;
    }

    /// The index of the first item of the line containing a gap.
    private static int lineStart(ItemSequence sequence, int gap) {
        int i = Math.min(gap, sequence.getNumberOfChildren());
        while (i > 0 && !sequence.getItemAt(i - 1).isBreak()) {
            i--;
        }
        return i;
    }

    /// The alignment of a line, given the index of its end (see
    /// [#lineEnd(ItemSequence, int)]): the one of its break, or of the
    /// previous line if it has none.
    private static LineAlignment alignmentOfLineEndingAt(ItemSequence sequence, int end) {
        if (end < sequence.getNumberOfChildren()) {
            return LineEnd.alignmentOf(sequence.getItemAt(end));
        }
        int previousBreak = lineStart(sequence, end) - 1;
        return previousBreak < 0 ? LineAlignment.START : LineEnd.alignmentOf(sequence.getItemAt(previousBreak));
    }
}
