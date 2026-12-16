/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor.workflow;

import java.util.List;
import java.util.function.Consumer;

import jsesh.document.EditingScope;
import jsesh.document.caret.MDCCaret;
import jsesh.model.Hieroglyph;
import jsesh.model.MDCPosition;
import jsesh.model.ShadingCode;
import jsesh.model.TopItem;
import jsesh.model.tools.DeepHieroglyphsProcessor;
import jsesh.model.tools.LastHieroglyphSelector;
import jsesh.sharedvocabulary.WordEnding;

/// Changes of signs (hieroglyphs): size, rotation, reversal, shading, colour,
/// word endings and the other flags of a sign.
///
/// With a selection, every sign in it is changed, at any depth (in quadrats,
/// cartouches, zones...). Without, only the last sign of the item before the
/// cursor. Each change can be undone in one step.
///
/// Obtained from the workflow (`JMDCEditorWorkflow#signs()`).
public final class SignEditing {

    private final EditingSession session;

    /// @param session the editing session shared with the workflow.
    public SignEditing(EditingSession session) {
        this.session = session;
    }

    /// Is there a sign for the sign commands to act on? With a selection, a
    /// sign anywhere in it; without, the last sign of the item before the
    /// cursor.
    public boolean hasSignAtCaret() {
        MDCCaret caret = session.getCaret();
        if (!caret.hasSelection()) {
            return lastHieroglyph(itemBeforeCaret()) != null;
        }
        List<TopItem> items = session.scope().getTopItemsBetween(caret.getLocalMinPosition(),
                caret.getLocalMaxPosition());
        boolean[] found = { false };
        new DeepHieroglyphsProcessor().processItems(items, h -> found[0] = true);
        return found[0];
    }

    /// Sets the rotation of the signs.
    ///
    /// @param angle the angle, in degrees.
    public void setAngle(int angle) {
        apply(h -> h.setAngle(angle));
    }

    /// Sets the size of the signs, relative to their normal size.
    ///
    /// @param size the size, in percent.
    public void resize(int size) {
        apply(h -> h.setRelativeSize(size));
    }

    /// Reverses the signs (or reverses them back).
    public void reverse() {
        apply(h -> h.setReversed(!h.isReversed()));
    }

    /// Shades the signs (`#1234`).
    ///
    /// @param shade the shaded quarters, as a sum of [ShadingCode] values; 0 for no shading.
    public void shade(int shade) {
        // The sign shading system is somehow awkward.
        StringBuilder code = new StringBuilder();
        if ((shade & ShadingCode.TOP_START) != 0) {
            code.append('1');
        }
        if ((shade & ShadingCode.TOP_END) != 0) {
            code.append('2');
        }
        if ((shade & ShadingCode.BOTTOM_START) != 0) {
            code.append('3');
        }
        if ((shade & ShadingCode.BOTTOM_END) != 0) {
            code.append('4');
        }
        if (code.isEmpty()) {
            code.append('0');
        }
        int shading = Integer.parseInt(code.toString());
        apply(h -> h.getModifiers().setInteger("shading", shading));
    }

    /// Marks the signs as ending a sentence.
    public void setSentenceEnd() {
        apply(h -> h.setEndingCode(WordEnding.SENTENCE_END));
    }

    /// Marks the signs as ending a word.
    public void setWordEnd() {
        apply(h -> h.setEndingCode(WordEnding.WORD_END));
    }

    /// Marks the signs as inside a word (no ending).
    public void setInsideWord() {
        apply(h -> h.setEndingCode(WordEnding.NONE));
    }

    /// Toggles the grammatical flag of the signs.
    public void toggleGrammar() {
        apply(h -> h.setGrammar(!h.isGrammar()));
    }

    /// Toggles the "ignored" flag (`\i`) of the signs.
    public void toggleIgnored() {
        toggleModifier("i");
    }

    /// Toggles the red colour (`\red`) of the signs.
    public void toggleRed() {
        toggleModifier("red");
    }

    /// Toggles the determinative flag (`\det`) of the signs.
    public void toggleDeterminative() {
        toggleModifier("det");
    }

    /// Toggles the "wide" flag (`\l`) of the signs.
    public void toggleWide() {
        toggleModifier("l");
    }

    private void toggleModifier(String name) {
        apply(h -> h.getModifiers().setBoolean(name, !h.getModifiers().getBoolean(name)));
    }

    /// Changes either the last sign, or all the signs of the selection.
    ///
    /// Without a selection, the separator typed (`:`, `*`...) is kept: see
    /// [EditingSession#forgetPossibilities()].
    private void apply(Consumer<Hieroglyph> change) {
        MDCCaret caret = session.getCaret();
        session.forgetPossibilities();
        if (!caret.hasSelection()) {
            changeLastSign(change);
        } else {
            session.interruptTyping();
            EditingScope scope = session.scope();
            MDCPosition min = caret.getLocalMinPosition();
            MDCPosition max = caret.getLocalMaxPosition();
            List<TopItem> newItems = scope.getTopItemsBetween(min, max);
            new DeepHieroglyphsProcessor().processItems(newItems, change);
            scope.replaceElement(min, max, newItems);
        }
    }

    /// Changes the last sign of the item before the cursor (and only this sign).
    private void changeLastSign(Consumer<Hieroglyph> change) {
        TopItem current = itemBeforeCaret();
        if (current != null) {
            TopItem item = current.deepCopy();
            Hieroglyph h = lastHieroglyph(item);
            if (h != null) {
                change.accept(h);
            }
            session.scope().replaceElementBefore(session.getCaret().getLocalInsertPosition(), item);
        }
    }

    /// The item just before the cursor, in its scope, or null.
    private TopItem itemBeforeCaret() {
        return session.scope().getElementBefore(session.getCaret().getLocalInsertPosition());
    }

    /// The last hieroglyph of an item, or null.
    private static Hieroglyph lastHieroglyph(TopItem t) {
        return t == null ? null : new LastHieroglyphSelector().findLastHieroglyph(t);
    }
}
