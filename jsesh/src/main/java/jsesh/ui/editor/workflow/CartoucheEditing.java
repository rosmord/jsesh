/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.workflow;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import jsesh.document.EditingScope;
import jsesh.document.caret.MDCCaret;
import jsesh.model.Cadrat;
import jsesh.model.Cartouche;
import jsesh.model.MDCPosition;
import jsesh.model.TextScope;
import jsesh.model.TopItem;
import jsesh.sharedvocabulary.CartouchePart;
import jsesh.sharedvocabulary.CartoucheType;

/// Editing of cartouches and the other enclosures (serekh, hwt...): creating
/// them, and their settings (`fill`, `kern`, `square`).
///
/// The settings concern the cartouches of the selection; if nothing is
/// selected, the cartouche the cursor is in, or else the item just before the
/// cursor. Only cartouches alone in their quadrat are concerned (see
/// [Cadrat#loneCartouche()]).
///
/// Obtained from the workflow (`JMDCEditorWorkflow#cartouches()`).
public final class CartoucheEditing {

    /// Value of [#getHwtSquareAtCaret()] when no hwt enclosure is concerned.
    public static final int HWT_SQUARE_NONE = -1;
    /// Value of [#getHwtSquareAtCaret()] when the hwt enclosures concerned differ.
    public static final int HWT_SQUARE_MIXED = -2;

    private final EditingSession session;

    /// @param session the editing session shared with the workflow.
    public CartoucheEditing(EditingSession session) {
        this.session = session;
    }

    /// Puts the selection in a new cartouche. If nothing is selected, the
    /// cartouche is empty.
    ///
    /// @param type the code of the enclosure (see [CartoucheType#forCode(char)]).
    /// @param start the digit of the start end (see [CartouchePart#forDigit(int)]).
    /// @param end the digit of the end.
    /// @return false if the selection can't be put in a cartouche.
    public boolean add(int type, int start, int end) {
        boolean result = GroupingHelper.wrapSelection(session,
                list -> new Cartouche(CartoucheType.forCode((char) type),
                        CartouchePart.forDigit(start), CartouchePart.forDigit(end), list).buildTopItem());
        session.interruptTyping();
        return result;
    }

    /// Do the cartouches concerned fill their tab cell?
    ///
    /// @return the state; [CartoucheFlagState#NONE] if there is no cartouche
    ///         which can fill there.
    public CartoucheFlagState getFillAtCaret() {
        return flagAtCaret(Cartouche::isFill);
    }

    /// Makes the cartouches concerned fill their tab cell, or not
    /// (`<-ra->[fill]`). The change can be undone in one step, and the cursor
    /// and selection stay where they were.
    ///
    /// @param fill the new setting.
    /// @return false if there is no cartouche which can fill there.
    public boolean setFillAtCaret(boolean fill) {
        return setFlagAtCaret(c -> c.setFill(fill), c -> true);
    }

    /// Does the content of the cartouches concerned slip into their ends (see
    /// [Cartouche#isKernLoops()])?
    ///
    /// @return the state; [CartoucheFlagState#NONE] if there is no cartouche there.
    public CartoucheFlagState getKernAtCaret() {
        return flagAtCaret(Cartouche::isKernLoops);
    }

    /// Makes the content of the cartouches concerned slip into their ends, or
    /// not (`<-ra->[kern=no]`). The change can be undone in one step, and the
    /// cursor and selection stay.
    ///
    /// @param kern the new setting.
    /// @return false if there is no cartouche there.
    public boolean setKernAtCaret(boolean kern) {
        return setFlagAtCaret(c -> c.setKernLoops(kern), c -> true);
    }

    /// The size of the squares of the hwt enclosures concerned, see
    /// [Cartouche#getHwtSquarePercent()].
    ///
    /// @return the common percentage (0 for the default size), [#HWT_SQUARE_MIXED] if
    ///         the enclosures differ, [#HWT_SQUARE_NONE] if there is no hwt enclosure there.
    public int getHwtSquareAtCaret() {
        List<Cartouche> hwts = cartouchesAtCaret().stream()
                .filter(c -> c.getType() == CartoucheType.HWT).toList();
        if (hwts.isEmpty()) {
            return HWT_SQUARE_NONE;
        }
        int percent = hwts.get(0).getHwtSquarePercent();
        return hwts.stream().allMatch(c -> c.getHwtSquarePercent() == percent) ? percent : HWT_SQUARE_MIXED;
    }

    /// Sets the size of the squares of the hwt enclosures concerned:
    /// `<h2-i-h3>[square=30]`. The change can be undone in one step, and the
    /// cursor and selection stay where they were.
    ///
    /// @param percent the size, as a percentage of the dimension across the text; 0 for the default size.
    /// @return false if there is no hwt enclosure there.
    public boolean setHwtSquareAtCaret(int percent) {
        return setFlagAtCaret(c -> {
            if (c.getType() == CartoucheType.HWT) {
                c.setHwtSquarePercent(percent);
            }
        }, c -> c.getType() == CartoucheType.HWT);
    }

    // ---- the cartouches concerned ----

    /// The items concerned by the settings of cartouches: the selected items
    /// of the current scope; if nothing is selected, the quadrat made of the
    /// cartouche the cursor is in, or else the item just before the cursor.
    ///
    /// @param scope the scope of the items.
    /// @param from the position before the first item.
    /// @param to the position after the last item.
    private record Targets(TextScope scope, MDCPosition from, MDCPosition to) {
    }

    /// Where to look for the cartouches whose settings are read or changed.
    ///
    /// The items are at the top level of a text or of a zone, as the cartouche
    /// around the cursor is the content of the nested scope of a cartouche.
    private Targets targets() {
        MDCCaret caret = session.getCaret();
        MDCPosition min = caret.getLocalMinPosition();
        MDCPosition max = caret.getLocalMaxPosition();
        TextScope current = caret.getScope();
        if (!caret.hasSelection() && !current.isRoot()) {
            // The scope is the content of a cartouche: [..., quadrat, hbox, cartouche, list].
            int[] path = current.getPath();
            if (path.length >= 4) {
                TextScope parent = TextScope.of(Arrays.copyOf(path, path.length - 4));
                int index = path[path.length - 4];
                return new Targets(parent, new MDCPosition(index), new MDCPosition(index + 1));
            }
        }
        if (!caret.hasSelection() && min.getIndex() > 0) {
            // Just after a cartouche.
            return new Targets(current, min.getPreviousPosition(1), min);
        }
        return new Targets(current, min, max);
    }

    /// Copies of the cartouches concerned.
    private List<Cartouche> cartouchesAtCaret() {
        Targets targets = targets();
        EditingScope scope = new EditingScope(session.getModel(), targets.scope());
        return lonelyCartouches(scope.getTopItemsBetween(targets.from(), targets.to()));
    }

    /// The cartouches alone in their quadrats, among some items.
    private static List<Cartouche> lonelyCartouches(List<? extends TopItem> items) {
        List<Cartouche> result = new ArrayList<>();
        for (TopItem item : items) {
            if (item instanceof Cadrat cadrat) {
                cadrat.loneCartouche().ifPresent(result::add);
            }
        }
        return result;
    }

    private CartoucheFlagState flagAtCaret(Predicate<Cartouche> flag) {
        List<Cartouche> cartouches = cartouchesAtCaret();
        long on = cartouches.stream().filter(flag).count();
        if (cartouches.isEmpty()) {
            return CartoucheFlagState.NONE;
        } else if (on == 0) {
            return CartoucheFlagState.OFF;
        } else {
            return on == cartouches.size() ? CartoucheFlagState.ON : CartoucheFlagState.MIXED;
        }
    }

    /// Changes the cartouches concerned, if at least one of them is
    /// `concerned`; the cursor and the selection stay where they were.
    private boolean setFlagAtCaret(Consumer<Cartouche> change, Predicate<Cartouche> concerned) {
        Targets targets = targets();
        EditingScope scope = new EditingScope(session.getModel(), targets.scope());
        // These are copies.
        List<TopItem> items = scope.getTopItemsBetween(targets.from(), targets.to());
        List<Cartouche> cartouches = lonelyCartouches(items);
        if (cartouches.stream().noneMatch(concerned)) {
            return false;
        }
        cartouches.forEach(change);
        MDCCaret caret = session.getCaret();
        MDCPosition insert = caret.getInsertExactPosition();
        MDCPosition mark = caret.hasSelection() ? caret.getMark().getPosition() : null;
        scope.replaceElement(targets.from(), targets.to(), items);
        // The structure is unchanged: the cursor and the mark are still valid.
        if (mark != null) {
            caret.setMarkPosition(mark);
        }
        caret.setInsertPosition(insert);
        session.interruptTyping();
        return true;
    }
}
