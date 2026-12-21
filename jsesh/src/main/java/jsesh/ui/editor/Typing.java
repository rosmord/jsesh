/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import jsesh.document.EditingScope;
import jsesh.document.caret.MDCCaret;
import jsesh.glyphs.possibilities.Possibility;
import jsesh.glyphs.possibilities.PossibilityRepository;
import jsesh.io.mdc.MdcTextHelper;
import jsesh.model.AlphabeticCharacter;
import jsesh.model.Cadrat;
import jsesh.model.HBox;
import jsesh.model.Hieroglyph;
import jsesh.model.InnerEdit;
import jsesh.model.MDCPosition;
import jsesh.model.ModelElement;
import jsesh.model.Superscript;
import jsesh.model.TopItem;
import jsesh.model.constants.ScriptCode;
import jsesh.model.constants.SymbolCodes;
import jsesh.model.tools.CadratStarInserter;
import jsesh.model.tools.HorizontalGrouper;
import jsesh.model.tools.VerticalGrouper;
import jsesh.parser.MDCSyntaxError;
import jsesh.ui.editor.workflow.EditingSession;
import jsesh.ui.editor.workflow.GroupingHelper;

/// The typing in progress in JMDCEditor's workflow.
/// Represents the keyboard entry of signs and letters, before they end up in the document itself.
///
/// It holds the *code being typed* (e.g. `A1`), the *separator* which will
/// join the next sign to the previous one (`:`, `*`, `&`; a space if none), the
/// list of *possibilities* for the sign just entered (the space key or the
/// popup replaces it by the next one), and the *input mode* (hieroglyphs,
/// latin, transliteration...). It works much like an input method for Chinese
/// or Japanese. Obtained with [JMDCEditorWorkflow#typing()].
///
/// ## When the typing ends
///
/// The editing commands don't end the typing themselves. The workflow tells
/// this object about every change of the text and of the caret; 
/// **a change it didn't make itself ends the typing in progress:**
/// possibilities are forgotten, and the next sign won't be grouped with the previous one
/// (separator becomes a space). The code being typed is kept.
///
/// This object tells its own changes from the others by counting them
/// while it makes them (`asTyping`): it relies on the caret and the text
/// model notifying their listeners *synchronously*.
///
/// When another behaviour is needed, the editing commands can use two methods of [EditingSession]:
/// [EditingSession#commitTyping()] commits the ongoing typing before doing anything else
///  and [EditingSession#keepingSeparator(Runnable)] execute some code while keeping the current separator.
///
/// Changes are reported to the [TypingListener]s.
public class Typing {

    private static final System.Logger LOGGER = System.getLogger(Typing.class.getName());

    /// The text and the caret.
    private final EditingSession session;

    /// The code being typed.
    private final StringBuilder currentCode = new StringBuilder();

    /// The separator typed after the last sign; a space if none.
    private char currentSeparator = ' ';

    /// What typed keys produce: hieroglyphs, latin text, transliteration...
    private InputMode mode = InputMode.HIEROGLYPHS;

    /// The possibilities for the sign just entered.
    private final PossibilitiesHandler possibilitiesHandler;

    /// Where the last sign was inserted by [#insertSignAtInnerPosition(String)],
    /// so that [#nextPossibility()] can replace it. Null if the last sign was
    /// added at top level.
    private MDCPosition innerRetryPosition = null;

    /// Listeners to the typing in progress.
    private final List<TypingListener> typingListeners = new ArrayList<>();

    /// Greater than 0 while this object changes the text itself: those
    /// changes don't end the typing.
    private int ownChanges = 0;

    /// Greater than 0 while a command runs in
    /// [#keepingSeparator(Runnable)].
    private int separatorKept = 0;

    /// Creates the typing of a workflow.
    ///
    /// @param session the text and caret of the workflow. They are not read
    ///        here: the workflow can create this object before its text.
    /// @param possibilityRepository where the possibilities of a code are found.
    Typing(EditingSession session, PossibilityRepository possibilityRepository) {
        this.session = session;
        this.possibilitiesHandler = new PossibilitiesHandler(possibilityRepository);
    }

    // ---- listeners ----

    /// Adds a listener to the typing in progress (code, separator, input
    /// mode, focus).
    ///
    /// @param l the listener.
    public void addTypingListener(TypingListener l) {
        typingListeners.add(l);
    }

    /// Removes a listener added with [#addTypingListener(TypingListener)].
    ///
    /// @param l the listener.
    public void removeTypingListener(TypingListener l) {
        typingListeners.remove(l);
    }

    /// Tells the typing listeners that the editor has gained the focus.
    public void focusGained() {
        String code = getCurrentCode();
        for (TypingListener listener : new ArrayList<>(typingListeners)) {
            listener.focusGained(code);
        }
    }

    /// Tells the typing listeners that the editor has lost the focus.
    public void focusLost() {
        for (TypingListener listener : new ArrayList<>(typingListeners)) {
            listener.focusLost();
        }
    }

    // ---- state ----

    /// Returns the code being typed (a copy: it can't be changed from
    /// outside).
    ///
    /// @return the current glyph code being entered, possibly empty.
    public String getCurrentCode() {
        return currentCode.toString();
    }

    /// @return the separator typed after the last sign; a space if none.
    public char getCurrentSeparator() {
        return currentSeparator;
    }

    /// @return the input mode.
    public InputMode getMode() {
        return mode;
    }

    /// Sets the input mode: hieroglyphs, latin, etc. Ends the grouping with
    /// the previous sign.
    ///
    /// @param mode the new mode.
    public void setMode(InputMode mode) {
        possibilitiesHandler.clear();
        changeMode(mode);
        clearSeparator();
    }

    /// Can the selected text be changed to `target` style?
    ///
    /// The styles are the three variants of plain alphabetic text
    /// ([InputMode#LATIN], [InputMode#ITALIC], [InputMode#BOLD]).
    /// Transliteration is left out: its letters are MdC codes (`A`, `x`...), not plain text.
    ///
    /// @param target the style.
    /// @return true if `target` is a style and the selection contains a styled character.
    public boolean canRestyleSelection(InputMode target) {
        MDCCaret caret = session.getCaret();
        if (!isTextStyle(target) || !caret.hasSelection()) {
            return false;
        }
        return session.scope().getTopItemsBetween(caret.getLocalMinPosition(), caret.getLocalMaxPosition())
                .stream()
                .anyMatch(Typing::isStyledCharacter);
    }

    /// Changes the style (latin, italic, bold) of the alphabetic text in the
    /// selection. Hieroglyphs, transliteration and the other items are kept as they are.
    /// The change can be undone in one step.
    ///
    /// @param target the new style: [InputMode#LATIN], [InputMode#ITALIC] or [InputMode#BOLD].
    /// @see #canRestyleSelection(InputMode)
    public void restyleSelection(InputMode target) {
        if (!canRestyleSelection(target)) {
            return;
        }
        ScriptCode script = target.getScript().orElseThrow();
        MDCCaret caret = session.getCaret();
        MDCPosition min = caret.getLocalMinPosition();
        MDCPosition max = caret.getLocalMaxPosition();
        List<TopItem> newItems = new ArrayList<>();
        for (TopItem item : session.scope().getTopItemsBetween(min, max)) {
            if (isStyledCharacter(item)) {
                AlphabeticCharacter c = (AlphabeticCharacter) item;
                AlphabeticCharacter restyled = new AlphabeticCharacter(script, c.getCodePoint());
                restyled.setState(c.getState().duplicate());
                newItems.add(restyled);
            } else {
                newItems.add(item.deepCopy());
            }
        }
        session.scope().replaceElement(min, max, newItems);
    }

    private static boolean isTextStyle(InputMode mode) {
        return mode == InputMode.LATIN || mode == InputMode.ITALIC || mode == InputMode.BOLD;
    }

    /// Is this item a latin, italic or bold character?
    private static boolean isStyledCharacter(TopItem item) {
        return item instanceof AlphabeticCharacter c
                && InputMode.forScript(c.getScript()).filter(Typing::isTextStyle).isPresent();
    }

    /// @param key a typed character.
    /// @return true if the typed key correspond to a possible code character.
    public boolean isCodeChar(char key) {
        return (Character.isLetterOrDigit(key) || key == '\'' || key == '-');
    }

    /// @param key a typed character.
    /// @return true if key corresponds to a MDC separator.
    public boolean isSeparatorChar(char key) {
        return (key == ' ') || (key == ':') || (key == '*') || (key == '&');
    }

    // ---- typing ----

    /// Sends a typed character, with neither Shift nor Caps-Lock information
    /// (see [#keyTyped(char, boolean, boolean)]). It is processed according
    /// to the mode and the typing in progress.
    ///
    /// @param key the character.
    public void keyTyped(char key) {
        keyTyped(key, false, false);
    }

    /// Sends a typed character, with the state of the modifiers. It is
    /// processed according to the mode and the typing in progress.
    ///
    /// The modifiers only matter in transliteration, where, as in the
    /// transliteration keyboards of JSesh, **Shift and Caps-Lock are
    /// separate**: Shift chooses the letter, following the Manuel de Codage
    /// (`x` gives ḫ, `X` gives ẖ), and Caps-Lock makes it a capital (Caps-Lock
    /// `x` gives Ḫ, Caps-Lock Shift `x` gives H̱). The character given by the
    /// system is not enough: with Caps-Lock, macOS gives `X` with or without
    /// Shift.
    ///
    /// `^` has no effect in transliteration (in the Manuel de Codage, it marks
    /// the next letter as a capital, and on some keyboards it is a dead key).
    ///
    /// @param key the character.
    /// @param shiftDown is the Shift key down?
    /// @param capsLock is Caps-Lock on?
    public void keyTyped(char key, boolean shiftDown, boolean capsLock) {
        asTyping(() -> {
            if (mode == InputMode.HIEROGLYPHS) {
                if (currentSeparator == ' ' && key == ' ' && currentCode.length() == 0) {
                    nextPossibility();
                } else if (key == 8) {
                    doBackspace();
                } else if (key == ',') {
                    // Shortcut for Ff1. There should be a more general system, but
                    // right now, I want my Ff1 sign !
                    currentCode.replace(0, currentCode.length(), "Ff1");
                    notifyCodeChangeListeners();
                } else if (isSeparatorChar(key)) {
                    acceptSeparator(key);
                } else if (isCodeChar(key)) {
                    addToCode(key);
                }
            } else if (isTransliteration() && capsLock && Character.isLetter(key)) {
                char letter = shiftDown ? Character.toUpperCase(key) : Character.toLowerCase(key);
                addAlphabeticChar(letter, true);
            } else {
                addAlphabeticChar(key, false);
            }
        });
    }

    /// Adds a character to the code being typed.
    ///
    /// @param c the character.
    public void addToCode(char c) {
        possibilitiesHandler.clear();
        currentCode.append(c);
        notifyCodeChangeListeners();
    }

    /// Accepts a separator, and possibly inserts the current code in the
    /// text.
    ///
    /// The separator is used to group new signs; it can be ' ', '*', ':' or
    /// '&'. If the code being typed is not empty, the corresponding sign is
    /// added to the text, grouped with the previous one according to the
    /// previous separator. If it is empty, the previous separator groups the
    /// last two signs before the cursor. Then `sep` becomes the current
    /// separator.
    ///
    /// @param sep the next separator.
    public void acceptSeparator(char sep) {
        asTyping(() -> {
            if (currentCode.length() != 0) {
                possibilitiesHandler.init(getCurrentCode(), currentSeparator);
                addCodeAndThenGroup();
            } else {
                groupTwoPreviousBySeparator();
            }
            session.getCaret().unsetMark();
            currentSeparator = sep;
            notifyCodeChangeListeners();
            notifySeparatorChangeListeners();
        });
    }

    /// Adds a sign whose code is `code` to the text, at the cursor, and
    /// empties the code being typed. Used for signs which don't come from the
    /// keyboard (palette, embedded signs...): this ends the typing in
    /// progress.
    ///
    /// @param code the sign code (which has the form of an identifier).
    public void addSign(String code) {
        session.scope().insertElementAt(session.getCaret().getLocalInsertPosition(),
                buildItemForSignCode(code));
        clearCode();
    }

    /// Erases text according to the context.
    ///
    /// The erased text might be: an incomplete code (if any), a separator (if
    /// any), a whole selection (if any) or the item just in front of the
    /// cursor (still if any).
    ///
    /// When the cursor stands inside a quadrat (see
    /// [jsesh.model.CaretGranularity#INNER]), the item just in front of the
    /// cursor is the element of the quadrat which precedes it.
    public void doBackspace() {
        possibilitiesHandler.clear();
        MDCCaret caret = session.getCaret();
        if (currentCode.length() > 0) {
            currentCode.setLength(currentCode.length() - 1);
            notifyCodeChangeListeners();
        } else if (currentSeparator != ' ') {
            clearSeparator();
        } else if (caret.hasSelection()) {
            removeSelectedText();
        } else if (caret.isInsertInner()) {
            applyInnerEdit(new InnerEdit(session.getModel().getHieroglyphicText(),
                    caret.getInsertExactPosition()).deleteBefore());
        } else if (session.scope().getElementBefore(caret.getLocalInsertPosition()) instanceof Superscript) {
            // Line numbers (superscripts) are edited letter by letter;
            // alphabetic characters are elements of their own.
            removeSingleLetter();
        } else {
            removeTopItem();
        }
        clearSeparator();
    }

    /// Erases the element after the cursor, when the cursor stands inside a
    /// quadrat (see [jsesh.model.CaretGranularity#INNER]); erases the
    /// selection, if any. Does nothing otherwise, or while a code or a
    /// separator is being typed.
    public void doDelete() {
        possibilitiesHandler.clear();
        if (currentCode.length() > 0 || currentSeparator != ' ') {
            return;
        }
        MDCCaret caret = session.getCaret();
        if (caret.hasSelection()) {
            removeSelectedText();
        } else if (caret.isInsertInner()) {
            applyInnerEdit(new InnerEdit(session.getModel().getHieroglyphicText(),
                    caret.getInsertExactPosition()).deleteAfter());
        }
    }

    // ---- possibilities ----

    /// Replaces the sign just entered by its next possibility.
    ///
    /// Does nothing if the text or the cursor have changed since the sign
    /// was entered.
    public void nextPossibility() {
        if (possibilitiesHandler.hasPossibilities()) {
            replaceLastPossibility(possibilitiesHandler::next);
        }
    }

    /// Prepares the choice of a possibility in a list, as an alternative to
    /// cycling with [#nextPossibility()].
    ///
    /// Like the space key, this accepts the code being typed (if any), using
    /// its first possibility. The choices are then available through
    /// [#getPossibilityChoices()] and [#selectPossibility(int)].
    ///
    /// @return true if the sign just entered has several possibilities to
    ///         choose from.
    public boolean prepareChoiceOfPossibility() {
        if (mode != InputMode.HIEROGLYPHS) {
            return false;
        }
        if (currentCode.length() != 0) {
            acceptSeparator(' ');
        }
        return currentSeparator == ' ' && currentCode.length() == 0
                && possibilitiesHandler.getChoices().size() > 1;
    }

    /// The possibilities for the sign just entered.
    ///
    /// @return an immutable list, empty when there is nothing to choose from.
    public List<Possibility> getPossibilityChoices() {
        return possibilitiesHandler.getChoices();
    }

    /// Index, in [#getPossibilityChoices()], of the possibility currently in
    /// the text, or -1.
    public int getSelectedPossibilityIndex() {
        return possibilitiesHandler.hasPossibilities() ? possibilitiesHandler.getSelectedIndex() : -1;
    }

    /// Replaces the sign just entered by another of its possibilities.
    ///
    /// Does nothing if the text or the cursor have changed since the sign
    /// was entered.
    ///
    /// @param index index in [#getPossibilityChoices()].
    public void selectPossibility(int index) {
        if (possibilitiesHandler.hasPossibilities()
                && index >= 0 && index < possibilitiesHandler.getChoices().size()) {
            replaceLastPossibility(() -> possibilitiesHandler.select(index));
        }
    }

    /// Undoes the last insertion of a possibility, changes the selected
    /// possibility with `selector`, and inserts the new one.
    private void replaceLastPossibility(Runnable selector) {
        asTyping(() -> {
            session.getModel().undo();
            if (innerRetryPosition != null) {
                // The undo has put the caret back at top level.
                session.getCaret().setInsertPosition(innerRetryPosition);
            }
            selector.run();
            addCodeAndThenGroup();
        });
    }

    // ---- for the workflow and its domains ----

    /// Ends the sign being typed by putting it in the text, as a space would.
    /// See [EditingSession#commitTyping()].
    void commit() {
        possibilitiesHandler.clear();
        acceptSeparator(' ');
    }

    /// Runs a command whose changes keep the separator. See
    /// [EditingSession#keepingSeparator(Runnable)].
    ///
    /// @param command the command.
    void keepingSeparator(Runnable command) {
        separatorKept++;
        try {
            command.run();
        } finally {
            separatorKept--;
        }
    }

    /// Called by the workflow when the text or the caret change. A change
    /// made by someone else than this object ends the typing in progress.
    void externalChange() {
        if (ownChanges > 0) {
            return;
        }
        possibilitiesHandler.clear();
        innerRetryPosition = null;
        if (separatorKept == 0) {
            clearSeparator();
        }
    }

    /// Forgets the whole state of the typing, including the code being
    /// typed (when the text is cleared).
    void reset() {
        possibilitiesHandler.clear();
        innerRetryPosition = null;
        clearCode();
        clearSeparator();
    }

    /// After a caret move (not while typing), adapts the mode to the text
    /// around the caret: typing after a word continues the word, typing after
    /// hieroglyphs types hieroglyphs.
    ///
    /// The element before the caret is used; at the beginning of a line, the
    /// element after the caret. Comments, tabulations, etc. don't change the
    /// mode.
    void followCaret() {
        EditingScope scope = session.scope();
        MDCPosition p = session.getCaret().getLocalInsertPosition();
        TopItem reference = scope.getElementBefore(p);
        if (reference == null || reference.isBreak()) {
            reference = scope.getElementAfter(p);
        }
        if (reference instanceof AlphabeticCharacter c) {
            InputMode.forScript(c.getScript()).ifPresent(this::changeMode);
        } else if (reference instanceof Cadrat) {
            changeMode(InputMode.HIEROGLYPHS);
        } else if (reference instanceof Superscript) {
            changeMode(InputMode.LINE_NUMBER);
        }
    }

    /// Runs `change`; the changes of the text and the caret it makes don't
    /// end the typing.
    private void asTyping(Runnable change) {
        ownChanges++;
        try {
            change.run();
        } finally {
            ownChanges--;
        }
    }

    // ---- private: state ----

    /// Empties the code being typed. Doesn't touch the possibilities or the
    /// separator.
    private void clearCode() {
        if (currentCode.length() > 0) {
            currentCode.setLength(0);
            notifyCodeChangeListeners();
        }
    }

    /// Resets the current separator, so that the next sign goes in a quadrat
    /// of its own.
    private void clearSeparator() {
        if (currentSeparator != ' ') {
            currentSeparator = ' ';
            notifySeparatorChangeListeners();
        }
    }

    /// Changes the mode, and warns the listeners.
    private void changeMode(InputMode newMode) {
        if (mode != newMode) {
            mode = newMode;
            for (TypingListener listener : new ArrayList<>(typingListeners)) {
                listener.inputModeChanged(newMode);
            }
        }
    }

    private void notifyCodeChangeListeners() {
        String code = getCurrentCode();
        for (TypingListener listener : new ArrayList<>(typingListeners)) {
            listener.codeChanged(code);
        }
    }

    private void notifySeparatorChangeListeners() {
        for (TypingListener listener : new ArrayList<>(typingListeners)) {
            listener.separatorChanged(currentSeparator);
        }
    }

    // ---- private: signs ----

    /// Adds the element(s) corresponding to the current code (or to the
    /// selected possibility), and groups them using the current separator.
    private void addCodeAndThenGroup() {
        // signCode: the sign to add, or null when a Manuel de Codage text is added.
        String signCode;
        List<TopItem> items;
        if (!possibilitiesHandler.hasPossibilities()) {
            signCode = currentCode.toString();
            items = Collections.singletonList(buildItemForSignCode(signCode));
        } else {
            switch (possibilitiesHandler.getPossibility()) {
                case Possibility.Sign sign -> {
                    signCode = sign.code();
                    items = Collections.singletonList(buildItemForSignCode(signCode));
                }
                case Possibility.MdCText text -> {
                    signCode = null;
                    items = parsePossibilityText(text.mdc());
                }
            }
        }
        MDCCaret caret = session.getCaret();
        // Inside a quadrat, the container tells how the sign is combined with its neighbours.
        innerRetryPosition = null;
        if (caret.isInsertInner() && !caret.hasSelection() && signCode != null) {
            if (insertSignAtInnerPosition(signCode)) {
                clearCode();
                return;
            }
        }
        // Now, add the item. If the cursor is inside a quadrat which can't take
        // the sign, the sign goes before the quadrat, and so does the cursor.
        caret.snapToScopeLevel();
        EditingScope scope = session.scope();
        MDCPosition pos1 = caret.getLocalInsertPosition();
        MDCPosition pos2 = pos1.getPreviousPosition(1);
        TopItem head = scope.getItemBefore(pos1);

        List<TopItem> newElements = groupBy(head, items, possibilitiesHandler.getSeparator());
        scope.replaceElement(pos1, pos2, newElements);
        clearCode();
    }

    /// Groups the two elements in front of the cursor according to the
    /// current separator.
    private void groupTwoPreviousBySeparator() {
        MDCCaret caret = session.getCaret();
        if (caret.isInsertInner()) {
            // Inside a quadrat, signs are combined as they are inserted.
            return;
        }
        EditingScope scope = session.scope();
        MDCPosition pos2 = caret.getLocalInsertPosition();
        MDCPosition pos1 = pos2.getPreviousPosition(2);
        List<TopItem> items = scope.getTopItemsBetween(pos1, pos2);
        if (items.size() == 2) {
            List<TopItem> newElements = groupBy(items.get(0),
                    items.subList(1, items.size()), currentSeparator);
            scope.replaceElement(pos1, pos2, newElements);
        }
    }

    /// Inserts a sign where the cursor stands, inside a quadrat. The container
    /// of the cursor decides how the sign is combined with its neighbours (see
    /// [InnerEdit]).
    ///
    /// @param code the code of the sign.
    /// @return true if the sign has been inserted. False if this kind of
    ///         container does not support insertion yet.
    private boolean insertSignAtInnerPosition(String code) {
        MDCPosition where = session.getCaret().getInsertExactPosition();
        boolean done = applyInnerEdit(new InnerEdit(session.getModel().getHieroglyphicText(), where)
                .insertSign(buildHieroglyphFromCode(code)));
        innerRetryPosition = done ? where : null;
        return done;
    }

    /// Replaces the top item which holds the cursor by its edited version,
    /// and moves the cursor to the place computed by the edit.
    ///
    /// @param edit the result of an [InnerEdit] operation.
    /// @return true if there was an edit to apply.
    private boolean applyInnerEdit(Optional<InnerEdit.Result> edit) {
        if (edit.isEmpty()) {
            return false;
        }
        InnerEdit.Result result = edit.get();
        MDCCaret caret = session.getCaret();
        MDCPosition start = caret.getInsertPosition();
        MDCPosition end = new MDCPosition(start.getIndex() + 1);
        List<TopItem> replacement = result.replacement().map(List::of).orElse(List.of());
        session.getModel().replaceElement(start, end, replacement);
        caret.setInsertPosition(result.caret());
        caret.unsetMark();
        return true;
    }

    /// Deletes the current selection.
    private void removeSelectedText() {
        MDCCaret caret = session.getCaret();
        session.scope().removeElements(caret.getLocalMinPosition(), caret.getLocalMaxPosition());
    }

    /// Removes the element in front of the cursor.
    private void removeTopItem() {
        MDCPosition position = session.getCaret().getLocalInsertPosition();
        session.scope().removeElements(position.getPreviousPosition(1), position);
    }

    /// Removes a single letter from the line number (superscript) in front of
    /// the cursor. Erases it if it becomes empty.
    private void removeSingleLetter() {
        EditingScope scope = session.scope();
        MDCPosition position = session.getCaret().getLocalInsertPosition();
        if (scope.getElementBefore(position) instanceof Superscript txt) {
            if (txt.getText().length() <= 1) {
                removeTopItem();
            } else {
                Superscript newText = txt.deepCopy();
                newText.setText(txt.getText().substring(0, txt.getText().length() - 1));
                scope.replaceElementBefore(position, newText);
            }
        }
    }

    /// The items of a Manuel de Codage text proposed as a possibility (a
    /// glossary word, for instance), or an error sign if it can't be parsed.
    private List<TopItem> parsePossibilityText(String mdc) {
        try {
            return MdcTextHelper.parse(mdc).asList();
        } catch (MDCSyntaxError e) {
            LOGGER.log(System.Logger.Level.WARNING, "Invalid MdC in a possibility: " + mdc, e);
            return Collections.singletonList(buildItemForSignCode("erroringlossary"));
        }
    }

    private TopItem buildItemForSignCode(String code) {
        // Avoid codes which would create unreadable files.
        if (!code.matches("[@0-9a-zA-Z]+")) {
            code = "illegalCode";
        }
        Cadrat cadrat = new Cadrat();
        HBox hbox = new HBox();
        cadrat.addHBox(hbox);
        hbox.addHorizontalListElement(buildHieroglyphFromCode(code));
        return cadrat.buildTopItem();
    }

    private Hieroglyph buildHieroglyphFromCode(String code) {
        if ("o".equals(code)) {
            return new Hieroglyph(SymbolCodes.REDPOINT);
        }
        return new Hieroglyph(code);
    }

    /// Groups the item before the cursor with the new items, according to a
    /// separator. All parameters should be copies of the original elements.
    ///
    /// @param head the item just before the group which should be inserted
    ///        (may be null).
    /// @param tail the 'new' items (usually one, but a glossary entry might be
    ///        a whole word).
    /// @param sep one of ' ', '*', ':' or '&'.
    /// @return the list of items which should replace head.
    private List<TopItem> groupBy(TopItem head, List<TopItem> tail, char sep) {
        if (sep == ' ') {
            ArrayList<TopItem> result = new ArrayList<>();
            if (head != null) {
                result.add(head);
            }
            result.addAll(tail);
            return result;
        }
        if (head == null) {
            return tail;
        }
        if (tail.isEmpty()) {
            return Collections.singletonList(head);
        }
        // Try to group tail as one quadrat.
        TopItem secondElement;
        if (tail.size() == 1) {
            secondElement = tail.get(0);
        } else {
            List<ModelElement> tmpList = new ArrayList<>(tail);
            secondElement = new HorizontalGrouper().buildCadrat(tmpList);
        }
        return switch (sep) {
            case '*' -> buildCombinedQuadrat(head, secondElement);
            case ':' -> buildVerticalStack(head, secondElement);
            case '&' -> {
                ArrayList<TopItem> list = new ArrayList<>();
                list.add(head);
                list.addAll(tail);
                yield GroupingHelper.buildLigature(list);
            }
            default -> throw new IllegalArgumentException("bad separator " + sep);
        };
    }

    /// Stacks two items.
    private List<TopItem> buildVerticalStack(TopItem head, TopItem secondElement) {
        Cadrat c = new VerticalGrouper().buildCadrat(new ArrayList<>(List.of(head, secondElement)));
        return c != null ? List.of(c) : List.of(head, secondElement);
    }

    /// Groups two quadrats, inserting the second in the *lower* row of the
    /// first.
    private List<TopItem> buildCombinedQuadrat(TopItem head, TopItem secondElement) {
        Cadrat c = new CadratStarInserter().buildCadrat(head, secondElement);
        return c != null ? List.of(c) : List.of(head, secondElement);
    }

    // ---- private: alphabetic text ----

    /// Is the current mode a transliteration mode?
    private boolean isTransliteration() {
        return mode == InputMode.TRANSLITERATION || mode == InputMode.UPPERCASE_TRANSLITERATION;
    }

    /// Called when a regular letter is typed.
    ///
    /// @param key the character.
    /// @param capital in transliteration, should it be a capital letter?
    private void addAlphabeticChar(char key, boolean capital) {
        possibilitiesHandler.clear();
        if (key == 8) {
            doBackspace();
        } else {
            insertOrExtendAlphabeticText(key, capital);
        }
        clearSeparator();
    }

    /// Inserts key at the caret: a new alphabetic character, or, in line
    /// number mode, a letter added to the Superscript before the caret.
    ///
    /// @param key the character.
    /// @param capital in transliteration, should it be a capital letter? A
    ///        capital is also given by the mode
    ///        [InputMode#UPPERCASE_TRANSLITERATION], for one letter.
    private void insertOrExtendAlphabeticText(char key, boolean capital) {
        EditingScope scope = session.scope();
        MDCPosition position = session.getCaret().getLocalInsertPosition();
        TopItem elementBefore = scope.getElementBefore(position);

        if (mode == InputMode.LINE_NUMBER) {
            String toAdd = Character.toString(key);
            if (elementBefore instanceof Superscript superscript) {
                Superscript txt = superscript.deepCopy();
                txt.setText(txt.getText() + toAdd);
                scope.replaceElementBefore(position, txt);
            } else {
                scope.insertElementAt(position, new Superscript(toAdd).buildTopItem());
            }
        } else if (isTransliteration() && key == '^') {
            // The MdC mark of capitals: capitals come from Caps-Lock (or the
            // mode), and '^' is a dead key on some keyboards.
        } else {
            char scriptCode = mode.getScript().orElseThrow().getMdcCode();
            String mdcText = Character.toString(key);
            if (mode == InputMode.UPPERCASE_TRANSLITERATION) {
                // Most of the time, only one uppercase char will be needed !!!
                changeMode(InputMode.TRANSLITERATION);
                capital = true;
            }
            if (capital) {
                mdcText = "^" + key;
            }
            // (for transliteration, fromMdcText also handles the Utrecht font
            // conventions, e.g. "!" for uppercase h).
            List<TopItem> characters = new ArrayList<>(AlphabeticCharacter.fromMdcText(scriptCode, mdcText));
            if (!characters.isEmpty()) {
                scope.insertTypedElementsAt(position, characters);
            }
        }
    }
}
