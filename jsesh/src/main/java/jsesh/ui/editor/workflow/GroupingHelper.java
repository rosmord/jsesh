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
import java.util.function.Function;

import jsesh.document.EditingScope;
import jsesh.document.caret.MDCCaret;
import jsesh.model.BasicItemList;
import jsesh.model.Hieroglyph;
import jsesh.model.Ligature;
import jsesh.model.MDCPosition;
import jsesh.model.ModelElement;
import jsesh.model.SubCadrat;
import jsesh.model.TopItem;
import jsesh.model.tools.BasicItemListGrouper;
import jsesh.model.tools.HieroglyphExtractor;
import jsesh.model.tools.InnerGroupBuilder;

/// What the grouping commands (quadrats, stacks, insertions, ligatures) share,
/// with each other and with typing (the `&` separator builds a ligature), and
/// what the commands which enclose the selection (cartouches, philology) share.
public final class GroupingHelper {

    private GroupingHelper() {
    }

    /// The items a grouping command works on: the selection, if any, or else
    /// the two items before the cursor.
    ///
    /// @param caret the cursor and selection.
    /// @return the start and end local positions, or null if there is no
    ///         selection and fewer than two items before the cursor.
    public static MDCPosition[] selectionOrTwoPreviousItems(MDCCaret caret) {
        if (caret.hasSelection()) {
            return new MDCPosition[] { caret.getLocalMinPosition(), caret.getLocalMaxPosition() };
        }
        MDCPosition p2 = caret.getLocalInsertPosition();
        if (p2.getLastIndex() < 2) {
            return null;
        }
        return new MDCPosition[] { p2.getPreviousPosition(2), p2 };
    }

    /// A sub-cadrat with the content of an item, for use in an insertion or a stack.
    ///
    /// @return a sub-cadrat which is not part of the text, or null if the item can't be grouped.
    public static SubCadrat toSubCadrat(TopItem item) {
        InnerGroupBuilder builder = new InnerGroupBuilder();
        builder.buildHorizontalElement(List.of(item));
        // Avoid ((n:t)) when the item is a single sub-cadrat.
        if (builder.getGroup() instanceof SubCadrat subCadrat) {
            return subCadrat.deepCopy();
        }
        BasicItemList list = new BasicItemListGrouper().extractBasicItemList(List.of(item));
        return list.getNumberOfChildren() == 0 ? null : new SubCadrat(list);
    }

    /// Replaces the selection by an item which contains it (a cartouche, a
    /// philological markup...). The selection is removed.
    ///
    /// @param session the editing session.
    /// @param enclosure builds the item from (a copy of) the content of the
    ///        selection; empty if nothing is selected.
    /// @return false, and nothing is changed, if the selection can't be
    ///         enclosed (e.g. it contains a line break).
    public static boolean wrapSelection(EditingSession session, Function<BasicItemList, TopItem> enclosure) {
        BasicItemList list = new BasicItemListGrouper().extractBasicItemList(session.selectedItems());
        if (list == null) {
            return false;
        }
        TopItem item = enclosure.apply(list);
        MDCCaret caret = session.getCaret();
        EditingScope scope = session.scope();
        MDCPosition insertPos = caret.getLocalInsertPosition();
        MDCPosition markPos = caret.getLocalMarkPosition();
        session.getCaret().unsetMark();
        scope.replaceElement(insertPos, markPos, item);
        return true;
    }

    /// A ligature (`&`) of the signs of some items.
    ///
    /// The items are not copied: they must be copies already, or not part of
    /// a text.
    ///
    /// @param elts the items, whose signs are used.
    /// @return the ligature, as a top item; or the items themselves, if they
    ///         have fewer than two signs.
    public static List<TopItem> buildLigature(List<? extends ModelElement> elts) {
        ArrayList<TopItem> result = new ArrayList<>();
        List<Hieroglyph> hieros = new HieroglyphExtractor().extractHieroglyphs(elts);
        if (hieros != null && hieros.size() > 1) {
            Ligature lig = new Ligature();
            for (Hieroglyph h : hieros) {
                lig.addHieroglyph(h.deepCopy());
            }
            result.add(lig.buildTopItem());
        } else {
            for (ModelElement e : elts) {
                result.add(e.buildTopItem());
            }
        }
        return result;
    }
}
