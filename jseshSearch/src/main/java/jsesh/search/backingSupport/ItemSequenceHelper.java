/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.search.backingSupport;

import java.util.function.BiConsumer;

import jsesh.model.ItemSequence;
import jsesh.model.MDCPosition;
import jsesh.model.TextBlock;
import jsesh.model.TopItem;

/// Traversal of an [ItemSequence] for searches.
///
/// @author rosmord
public class ItemSequenceHelper {

    private ItemSequenceHelper() {
    }

    /// Visits, in document order, the items of a sequence, entering zones and
    /// margin notes (see [TextBlock]).
    ///
    /// The blocks themselves are not passed to `action`, only their content.
    /// Each item comes with the position just before it, which is nested for
    /// an item in a zone.
    ///
    /// @param text   a whole text (positions are relative to it).
    /// @param action called for each item and its position.
    public static void forEachItem(ItemSequence text, BiConsumer<TopItem, MDCPosition> action) {
        for (int i = 0; i < text.getNumberOfChildren(); i++) {
            visit(text.getItemAt(i), new MDCPosition(i), action);
        }
    }

    private static void visit(TopItem item, MDCPosition position, BiConsumer<TopItem, MDCPosition> action) {
        if (item instanceof TextBlock block) {
            // The content is the only child of the block.
            MDCPosition content = position.child(0);
            for (int i = 0; i < block.getContent().getNumberOfChildren(); i++) {
                visit(block.getContent().getItemAt(i), content.child(i), action);
            }
        } else {
            action.accept(item, position);
        }
    }
}
