/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.workflow;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import jsesh.document.EditingScope;
import jsesh.document.caret.MDCCaret;
import jsesh.model.AbsoluteGroup;
import jsesh.model.Cadrat;
import jsesh.model.ComplexLigature;
import jsesh.model.Hieroglyph;
import jsesh.model.InnerGroup;
import jsesh.model.MDCPosition;
import jsesh.model.ShadingCode;
import jsesh.model.Stack;
import jsesh.model.SubCadrat;
import jsesh.model.TextBlock;
import jsesh.model.TopItem;
import jsesh.model.ZoneContent;
import jsesh.model.tools.ComplexLigatureExtractor;
import jsesh.model.tools.GroupExploder;
import jsesh.model.tools.HieroglyphExtractor;
import jsesh.model.tools.HorizontalGrouper;
import jsesh.model.tools.InnerGroupBuilder;
import jsesh.model.tools.VerticalGrouper;
import jsesh.model.tools.VerticallyCenteredGrouper;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.render.view.AbsoluteGroupBuilder;

/// Commands on groups of items: grouping them in quadrats, stacks and
/// ligatures, taking groups apart, centring, and the colour and shading of
/// whole items.
///
/// Most commands work on the selection or, if there is none, on the item (or
/// the two items) before the cursor. Insertions (`%insert`) have their own
/// object, [InsertionEditing].
///
/// Obtained from the workflow (`JMDCEditorWorkflow#groups()`).
public final class GroupEditing {

    private final EditingSession session;

    /// @param session the editing session shared with the workflow.
    public GroupEditing(EditingSession session) {
        this.session = session;
    }

    // ---- quadrats and stacks ----

    /// Groups items horizontally in a quadrat (`*`).
    ///
    /// The items are the selection, if any, or else the two items before the
    /// cursor. It works only if inner groups can be built from these items.
    ///
    /// @return true if success.
    public boolean groupHorizontally() {
        return groupAsCadrat(new HorizontalGrouper()::buildCadrat);
    }

    /// Stacks items vertically in a quadrat (`:`).
    ///
    /// The items are the selection, if any, or else the two items before the
    /// cursor. For quadrats, the hboxes are copied directly into the new
    /// quadrat. Alphabetic text is stored in sub-quadrats and stacked.
    ///
    /// @return true if success.
    public boolean groupVertically() {
        return groupAsCadrat(new VerticalGrouper()::buildCadrat);
    }

    /// Common code for [#groupHorizontally()] and [#groupVertically()].
    ///
    /// @param grouper builds the new quadrat, or returns null if it can't.
    private boolean groupAsCadrat(Function<List<TopItem>, Cadrat> grouper) {
        session.interruptTyping();
        MDCPosition[] range = GroupingHelper.selectionOrTwoPreviousItems(session.getCaret());
        if (range == null) {
            return false;
        }
        List<TopItem> elts = session.scope().getTopItemsBetween(range[0], range[1]);
        if (elts.isEmpty()) {
            return false;
        }
        Cadrat c = grouper.apply(elts);
        if (c == null) {
            return false;
        }
        // Refused where a quadrat can't be placed (in a free zone).
        if (!session.scope().replaceElement(range[0], range[1], c)) {
            return false;
        }
        session.clearMark();
        return true;
    }

    /// Groups two items into a stack (`%stack`): one drawn over the other.
    ///
    /// The two items are the selection, if any (it must contain exactly two
    /// items), or else the two items before the cursor. The first one is drawn
    /// first, the second one over it.
    ///
    /// @return true if a stack was built.
    public boolean groupAsStack() {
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
        boolean result = scope.replaceElement(p1, p2, new Stack(first, second).buildTopItem());
        session.clearMark();
        return result;
    }

    /// Takes apart the groups of the selection (or the group before the
    /// cursor) into smaller ones.
    public void explode() {
        GroupExploder groupExploder = new GroupExploder();
        modifyItems(groupExploder::explode);
        session.interruptTyping();
    }

    /// Centres vertically the selection (or the item before the cursor), by
    /// adding zero-sized spaces above and below.
    public void center() {
        VerticallyCenteredGrouper grouper = new VerticallyCenteredGrouper();
        modifyItems(item -> List.of(grouper.centerText(item)));
        session.interruptTyping();
    }

    // ---- ligatures ----

    /// Ligatures all the signs of the selection (`&`).
    ///
    /// @return false if nothing is selected.
    public boolean ligature() {
        List<TopItem> elts = session.selectedItems();
        if (elts.isEmpty()) {
            return false;
        }
        MDCCaret caret = session.getCaret();
        MDCPosition minPos = caret.getLocalMinPosition();
        MDCPosition maxPos = caret.getLocalMaxPosition();
        session.scope().replaceElement(minPos, maxPos, GroupingHelper.buildLigature(elts));
        session.clearMark();
        session.interruptTyping();
        return true;
    }

    /// Ligatures the first sign of the selection with the group after it.
    public void ligatureHieroglyphWithGroup() {
        complexLigature(0);
    }

    /// Ligatures the group at the start of the selection with the last sign.
    public void ligatureGroupWithHieroglyph() {
        complexLigature(-1);
    }

    /// Ligatures one or two group(s) and a hieroglyph.
    ///
    /// The items of the selection before the sign go in the first place of the
    /// ligature, those after it in the second. If the sign is already in a
    /// ligature, the free place is used.
    ///
    /// @param signPos position of the sign in the selection; -1 for the last one.
    private void complexLigature(int signPos) {
        List<TopItem> elts = session.selectedItems();
        MDCCaret caret = session.getCaret();
        EditingScope scope = session.scope();
        MDCPosition minPos = caret.getLocalMinPosition();
        MDCPosition maxPos = caret.getLocalMaxPosition();
        if (elts.size() > 1 && signPos < elts.size()) {
            InnerGroup group1 = null;
            InnerGroup group2 = null;
            Hieroglyph h = null;

            if (signPos == -1) {
                signPos = elts.size() - 1;
            }

            // See if the main element is already a ligature,
            // in which case we will ligature the rest in either positions
            // group1 or group2, one of which is supposed to be free.
            ComplexLigatureExtractor ligatureExtractor = new ComplexLigatureExtractor();
            ligatureExtractor.extract(elts.get(signPos));
            if (!ligatureExtractor.foundOtherElements()
                    && ligatureExtractor.getComplexLigature() != null) {
                ComplexLigature c1 = ligatureExtractor.getComplexLigature();
                if (c1.getBeforeGroup() != null) {
                    group1 = (InnerGroup) c1.getBeforeGroup().deepCopy();
                }
                if (c1.getAfterGroup() != null) {
                    group2 = (InnerGroup) c1.getAfterGroup().deepCopy();
                }
                h = c1.getHieroglyph().deepCopy();
            }

            // If the element is not already a ligature, it might be a lone
            // hieroglyph.
            if (h == null) {
                List<Hieroglyph> hieros = new HieroglyphExtractor()
                        .extractHieroglyphs(elts.subList(signPos, signPos + 1));
                if (hieros.size() == 1) {
                    h = hieros.get(0).deepCopy();
                }
            }

            // We should not ligature if the ligature slot is already occupied.
            boolean error = false;
            if (h != null) {
                // Build first group with elements in front of the sign
                if (signPos > 0) {
                    if (group1 == null) {
                        InnerGroupBuilder innerGroupBuilder = new InnerGroupBuilder();
                        innerGroupBuilder.buildHorizontalElement(elts.subList(0, signPos));
                        group1 = innerGroupBuilder.getGroup();
                    } else {
                        error = true;
                    }
                }
                // Build second group with elements after the sign
                if (signPos < elts.size() - 1) {
                    if (group2 == null) {
                        InnerGroupBuilder innerGroupBuilder = new InnerGroupBuilder();
                        innerGroupBuilder.buildHorizontalElement(elts.subList(signPos + 1, elts.size()));
                        group2 = innerGroupBuilder.getGroup();
                    } else {
                        error = true;
                    }
                }
                if (!error && (group1 != null || group2 != null)) {
                    ComplexLigature ligature = new ComplexLigature(group1, h, group2);
                    scope.replaceElement(minPos, maxPos, ligature.buildTopItem());
                    session.clearMark();
                }
            }
        }
        session.interruptTyping();
    }

    // ---- absolute groups (the group editor) ----

    /// A working copy of the selection, as an absolute group (each sign with
    /// its own position and size), for the group editor. The text is not
    /// changed.
    ///
    /// Side effect: if nothing is selected, the item before the cursor is
    /// selected.
    ///
    /// @param jseshRenderContext the render context to use for building the group.
    /// @param jseshTechRenderContext the technical render context to use for building the group.
    /// @return the group, or null if there is nothing to build it from.
    public AbsoluteGroup buildAbsoluteGroup(JSeshRenderContext jseshRenderContext,
            JSeshTechRenderContext jseshTechRenderContext) {
        MDCCaret caret = session.getCaret();
        // ensure there is a selection if possible.
        if (!caret.hasSelection() && caret.getLocalInsertPosition().hasPrevious()) {
            caret.setLocalMarkPosition(caret.getLocalInsertPosition().getPreviousPosition(1));
        }
        if (!caret.hasSelection()) {
            return null;
        }
        return new AbsoluteGroupBuilder().createAbsoluteGroupFrom(session.selectedItems(),
                jseshRenderContext, jseshTechRenderContext);
    }

    /// Replaces the selection by an absolute group (built with the group
    /// editor). Nothing is done if the group has only one sign.
    ///
    /// @param g the group.
    public void replaceSelectionByAbsoluteGroup(AbsoluteGroup g) {
        session.interruptTyping();
        MDCCaret caret = session.getCaret();
        if (caret.hasSelection() && !g.containsOnlyOneSign()) {
            g.compact();
            session.scope().replaceElement(caret.getLocalInsertPosition(),
                    caret.getLocalMarkPosition(), g.buildTopItem());
        }
    }

    // ---- colour and shading of whole items ----

    /// Shades parts of the quadrats of the selection (or of the quadrat before
    /// the cursor).
    ///
    /// @param shade the shaded quarters, as a sum of [ShadingCode] values.
    public void shadeQuadrats(int shade) {
        session.forgetPossibilities();
        modifyItems(t -> {
            if (t instanceof Cadrat c) {
                c.setShading(shade);
            }
            return List.of(t);
        });
    }

    /// Shades the whole items of the selection (or the item before the
    /// cursor), or removes their shading. In a zone, all the items it contains
    /// are changed.
    ///
    /// Formerly `shadeZone`/`unshadeZone`: "zone" was the old name of the
    /// selection.
    ///
    /// @param shaded true to shade, false to remove the shading.
    public void setShaded(boolean shaded) {
        session.interruptTyping();
        modifyItems(t -> {
            forEachItemInZones(t, item -> item.setShaded(shaded));
            return List.of(t);
        });
    }

    /// Paints the quadrats of the selection (or the quadrat before the cursor)
    /// in red, or in black. In a zone, all the quadrats it contains are changed.
    ///
    /// Formerly `paintZoneInRed`/`paintZoneInBlack`: "zone" was the old name of
    /// the selection.
    ///
    /// @param red true for red, false for black.
    public void setRed(boolean red) {
        session.forgetPossibilities();
        modifyItems(t -> {
            forEachItemInZones(t, item -> {
                if (item instanceof Cadrat c) {
                    c.setRed(red);
                }
            });
            return List.of(t);
        });
        session.interruptTyping();
    }

    // ---- common code ----

    /// Replaces each item of the selection (or the item before the cursor) by
    /// what `modifier` returns for it. The change can be undone in one step.
    ///
    /// @param modifier takes a copy of an item, and returns what replaces it.
    private void modifyItems(Function<TopItem, List<TopItem>> modifier) {
        MDCCaret caret = session.getCaret();
        EditingScope scope = session.scope();
        MDCPosition p1, p2;
        if (caret.hasSelection()) {
            p1 = caret.getLocalMinPosition();
            p2 = caret.getLocalMaxPosition();
        } else if (caret.getLocalInsertPosition().hasPrevious()) {
            p2 = caret.getLocalInsertPosition();
            p1 = p2.getPreviousPosition(1);
        } else {
            return;
        }
        List<TopItem> modified = new ArrayList<>();
        for (TopItem currentItem : scope.getTopItemsBetween(p1, p2)) {
            modified.addAll(modifier.apply(currentItem));
        }
        if (!modified.isEmpty()) {
            scope.replaceElement(p1, p2, modified);
        }
    }

    /// Applies an action to an item and, if it is a zone, to all the items nested in it.
    ///
    /// The state of a zone itself is never drawn nor saved: what counts is
    /// the state of the items it contains.
    private static void forEachItemInZones(TopItem item, Consumer<TopItem> action) {
        action.accept(item);
        if (item instanceof TextBlock block) {
            ZoneContent content = block.getContent();
            for (int i = 0; i < content.getNumberOfChildren(); i++) {
                forEachItemInZones(content.getItemAt(i), action);
            }
        }
    }
}
