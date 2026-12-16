/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.workflow;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jsesh.document.EditingScope;
import jsesh.document.caret.MDCCaret;
import jsesh.model.Insert;
import jsesh.model.MDCPosition;
import jsesh.model.SubCadrat;
import jsesh.model.TopItem;
import jsesh.model.tools.InnerGroupBuilder;
import jsesh.render.layout.insert.InsertionRanker;
import jsesh.sharedvocabulary.InsertionDirection;

/// Editing of insertions (`%insert`): building one from two items, and
/// choosing among the ways of inserting one group into the other.
///
/// The choice is a small state machine: [#prepareChoice(InsertionRanker)]
/// computes the choices, [#select(int)], [#selectDirection(InsertionDirection)]
/// and [#changeEnlargement(int, int)] try them in the text, and
/// [#cancelChoice()] puts back the original insertion. Successive tries
/// replace each other in the undo history.
///
/// Obtained from the workflow (`JMDCEditorWorkflow#insertions()`).
public final class InsertionEditing {

    /// Largest enlargement of the frame of an insertion's main group, in percent.
    public static final int MAX_ENLARGEMENT = 200;

    private final EditingSession session;

    /// The choices prepared by [#prepareChoice(InsertionRanker)].
    private List<InsertionChoice> choices = Collections.emptyList();

    /// Index of the insertion currently in the text.
    private int selectedIndex = -1;

    /// The insertion which was in the text when the choices were prepared.
    private Insert original = null;

    /// Computes the choices again when the enlargement changes.
    private InsertionRanker ranker = null;

    /// Enlargement of the frame for the choices, in percent (see [Insert#getDw()]).
    private int dw = 0;

    /// Enlargement of the frame for the choices, in percent (see [Insert#getDh()]).
    private int dh = 0;

    /// True if the original insertion has been replaced (and the replacement can be undone).
    private boolean replaced = false;

    /// The (local) position after the insertion being chosen.
    private MDCPosition caretPosition = null;

    /// @param session the editing session shared with the workflow.
    public InsertionEditing(EditingSession session) {
        this.session = session;
    }

    /// Groups two items into an insertion (`%insert`), choosing the best way automatically.
    ///
    /// The two items are the selection, if any (it must contain exactly two
    /// items), or else the two items before the cursor. All directions, and both
    /// choices of the main group, are tried, and the one where the inserted group
    /// is the largest is kept (see [InsertionRanker]). The user can then choose
    /// another way with [#prepareChoice(InsertionRanker)].
    ///
    /// @param ranker computes the possible insertions.
    /// @return true if an insertion was built.
    public boolean group(InsertionRanker ranker) {
        session.interruptTyping();
        EditingScope scope = session.scope();
        MDCPosition[] range = GroupingHelper.selectionOrTwoPreviousItems(session.getCaret());
        if (range == null) {
            return false;
        }
        MDCPosition p1 = range[0], p2 = range[1];
        List<TopItem> items = scope.getTopItemsBetween(p1, p2);
        if (items.size() != 2) {
            return false;
        }
        SubCadrat first = GroupingHelper.toSubCadrat(items.get(0));
        SubCadrat second = GroupingHelper.toSubCadrat(items.get(1));
        if (first == null || second == null) {
            return false;
        }
        List<InsertionChoice> ranked = buildChoices(ranker, first, second, true, 0, 0);
        boolean result = scope.replaceElement(p1, p2, ranked.get(0).insert().buildTopItem());
        session.clearMark();
        return result;
    }

    /// Is the item before the cursor an insertion, whose layout could be chosen
    /// with [#prepareChoice(InsertionRanker)]?
    public boolean hasInsertionBeforeCaret() {
        return !session.getCaret().hasSelection() && getInsertionBeforeCaret() != null;
    }

    /// Prepares the choice of another way of inserting, for the insertion before the cursor.
    ///
    /// The choices are all the directions with the current main group, and the
    /// directions where the other group fits, if it is used as the main group.
    /// They are available through [#getChoices()], and [#select(int)] puts one
    /// of them in the text. The direction and the enlargement of the frame can
    /// also be changed directly, with [#selectDirection(InsertionDirection)] and
    /// [#changeEnlargement(int, int)].
    ///
    /// @param ranker computes the possible insertions.
    /// @return true if there is an insertion before the cursor.
    public boolean prepareChoice(InsertionRanker ranker) {
        session.interruptTyping();
        choices = Collections.emptyList();
        selectedIndex = -1;
        Insert current = getInsertionBeforeCaret();
        if (current == null) {
            return false;
        }
        this.ranker = ranker;
        original = current.deepCopy();
        dw = current.getDw();
        dh = current.getDh();
        replaced = false;
        caretPosition = session.getCaret().getLocalInsertPosition();
        choices = buildChoices(ranker, current.getMain(), current.getInserted(),
                current.getTarget() == Insert.TARGET_FIRST, dw, dh);
        // The choice may differ from the text by an enlargement which has no effect.
        selectedIndex = indexOfChoice(current.getMain(), current.getInserted(),
                current.getTarget(), current.getDirection());
        return selectedIndex >= 0;
    }

    /// The choices prepared by [#prepareChoice(InsertionRanker)], best first.
    ///
    /// @return an immutable list.
    public List<InsertionChoice> getChoices() {
        return choices;
    }

    /// Index, in [#getChoices()], of the insertion currently in the text.
    public int getSelectedIndex() {
        return selectedIndex;
    }

    /// The insertion currently in the text, among [#getChoices()], or null if there are no choices.
    public InsertionChoice getSelected() {
        return selectedIndex < 0 ? null : choices.get(selectedIndex);
    }

    /// The choice with the same groups as the current insertion, and another direction.
    ///
    /// @return the choice, or null if there are no choices.
    public InsertionChoice getChoice(InsertionDirection direction) {
        InsertionChoice current = getSelected();
        if (current == null) {
            return null;
        }
        Insert insert = current.insert();
        int index = indexOfChoice(insert.getMain(), insert.getInserted(), insert.getTarget(), direction);
        return index < 0 ? null : choices.get(index);
    }

    /// The horizontal enlargement of the frame used for the choices, in percent.
    ///
    /// For directions where it has no effect, the choices have no enlargement.
    public int getDw() {
        return dw;
    }

    /// The vertical enlargement of the frame used for the choices, in percent.
    ///
    /// For directions where it has no effect, the choices have no enlargement.
    public int getDh() {
        return dh;
    }

    /// Replaces the insertion before the cursor by one of the choices.
    ///
    /// Successive choices replace each other in the undo history: only the last
    /// one remains, and coming back to the original insertion leaves no trace.
    ///
    /// @param index index in [#getChoices()].
    public void select(int index) {
        if (index < 0 || index >= choices.size() || index == selectedIndex) {
            return;
        }
        apply(choices.get(index).insert());
        selectedIndex = index;
    }

    /// Changes the direction of the insertion before the cursor, keeping its groups.
    public void selectDirection(InsertionDirection direction) {
        InsertionChoice current = getSelected();
        if (current != null) {
            Insert insert = current.insert();
            select(indexOfChoice(insert.getMain(), insert.getInserted(), insert.getTarget(), direction));
        }
    }

    /// Changes the enlargement of the frame of the main group.
    ///
    /// The choices are computed again, and the insertion before the cursor is
    /// replaced by the one with the same groups and direction. Enlargements are
    /// between 0 and [#MAX_ENLARGEMENT].
    ///
    /// @param deltaDw change of the horizontal enlargement, in percent.
    /// @param deltaDh change of the vertical enlargement, in percent.
    public void changeEnlargement(int deltaDw, int deltaDh) {
        InsertionChoice current = getSelected();
        if (current == null) {
            return;
        }
        dw = Math.clamp(dw + deltaDw, 0, MAX_ENLARGEMENT);
        dh = Math.clamp(dh + deltaDh, 0, MAX_ENLARGEMENT);
        Insert insert = current.insert();
        choices = buildChoices(ranker, insert.getMain(), insert.getInserted(),
                insert.getTarget() == Insert.TARGET_FIRST, dw, dh);
        int index = indexOfChoice(insert.getMain(), insert.getInserted(), insert.getTarget(),
                insert.getDirection());
        selectedIndex = -1;
        select(index);
    }

    /// Puts back the insertion which was in the text when the choices were prepared.
    public void cancelChoice() {
        if (original != null) {
            apply(original);
        }
        choices = Collections.emptyList();
        selectedIndex = -1;
    }

    /// Replaces the insertion before the cursor, undoing the previous replacement if any.
    private void apply(Insert insert) {
        MDCCaret caret = session.getCaret();
        if (replaced) {
            session.getModel().undo();
            caret.setLocalInsertPosition(caretPosition);
            replaced = false;
        }
        if (!insert.equalsIgnoreId(original)) {
            replaced = session.scope().replaceElementBefore(caretPosition,
                    insert.deepCopy().buildTopItem());
            caret.setLocalInsertPosition(caretPosition);
        }
    }

    /// Index of the choice with the given groups, target and direction (whatever its enlargement), or -1.
    private int indexOfChoice(SubCadrat main, SubCadrat inserted, int target, InsertionDirection direction) {
        for (int i = 0; i < choices.size(); i++) {
            Insert candidate = choices.get(i).insert();
            if (candidate.getDirection() == direction && candidate.getTarget() == target
                    && candidate.getMain().equalsIgnoreId(main)
                    && candidate.getInserted().equalsIgnoreId(inserted)) {
                return i;
            }
        }
        return -1;
    }

    /// The insertion which is the only content of the item before the cursor, or null.
    private Insert getInsertionBeforeCaret() {
        TopItem item = session.scope().getElementBefore(session.getCaret().getLocalInsertPosition());
        if (item == null) {
            return null;
        }
        InnerGroupBuilder builder = new InnerGroupBuilder();
        builder.buildHorizontalElement(List.of(item));
        return builder.getGroup() instanceof Insert insert ? insert : null;
    }

    /// The ranked ways of inserting one group into the other.
    ///
    /// Keeps all the candidates where `main` is the main group, and those where
    /// `other` is the main group and something fits. The enlargements are only
    /// kept for the directions where they have an effect.
    ///
    /// The groups stay in reading order in the choices: choosing the other group
    /// as the main one changes the `target`, not the order of the arguments.
    ///
    /// @param mainIsFirst true if `main` comes first in reading order, false if it comes second.
    private static List<InsertionChoice> buildChoices(InsertionRanker ranker, SubCadrat main,
            SubCadrat other, boolean mainIsFirst, int dw, int dh) {
        List<InsertionChoice> result = new ArrayList<>();
        SubCadrat first = mainIsFirst ? main : other;
        SubCadrat second = mainIsFirst ? other : main;
        for (InsertionRanker.Candidate c : ranker.rank(main, other, dw, dh)) {
            if (!c.swapped() || c.fits()) {
                boolean firstIsTarget = mainIsFirst != c.swapped();
                InsertionDirection direction = c.direction();
                Insert insert = new Insert(direction, first.deepCopy(), second.deepCopy(),
                        firstIsTarget ? Insert.TARGET_FIRST : Insert.TARGET_SECOND,
                        direction.usesDw() ? dw : 0, direction.usesDh() ? dh : 0);
                result.add(new InsertionChoice(insert, c.scale(), c.fits()));
            }
        }
        return Collections.unmodifiableList(result);
    }
}
