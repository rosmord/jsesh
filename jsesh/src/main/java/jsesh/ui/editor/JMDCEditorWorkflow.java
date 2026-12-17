/*
 Copyright Serge Rosmorduc
 contributor(s) : Serge J. P. Thomas for the fonts
 serge.rosmorduc@qenherkhopeshef.org

 This software is a computer program whose purpose is to edit ancient egyptian hieroglyphic texts.

 This software is governed by the CeCILL license under French law and
 abiding by the rules of distribution of free software.  You can  use, 
 modify and/ or redistribute the software under the terms of the CeCILL
 license as circulated by CEA, CNRS and INRIA at the following URL
 "http://www.cecill.info". 

 As a counterpart to the access to the source code and  rights to copy,
 modify and redistribute granted by the license, users are provided only
 with a limited warranty  and the software's author,  the holder of the
 economic rights,  and the successive licensors  have only  limited
 liability. 

 In this respect, the user's attention is drawn to the risks associated
 with loading,  using,  modifying and/or developing or reproducing the
 software by the user in light of its specific status of free software,
 that may mean  that it is complicated to manipulate,  and  that  also
 therefore means  that it is reserved for developers  and  experienced
 professionals having in-depth computer knowledge. Users are therefore
 encouraged to load and test the software's suitability as regards their
 requirements in conditions enabling the security of their systems and/or 
 data to be ensured and,  more generally, to use and operate it in the 
 same conditions as regards security. 

 The fact that you are presently reading this means that you have had
 knowledge of the CeCILL license and that you accept its terms.
 */
/*
 * Created on 30 sept. 2004 by rosmord
 * TODO: find a better inner representation, perhaps a state-oriented one, to manage data like the "currentSeparator".
 *       The same kind of information might be used to keep the horizontal position for up/down movement.
 * 		 Basically: we always clear the states, except in some particular transitions
 * 2005/05/03 : now, most moves and significant changes clear the "currentSeparator".
 * 	We will get a more intuitive behaviour.
 *
 **/
package jsesh.ui.editor;

import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;

import org.qenherkhopeshef.observable.ObservableEventListener;

import jsesh.document.events.NewTextEvent;
import jsesh.document.events.TextEvent;
import jsesh.document.events.TextOperationEvent;
import jsesh.glyphs.possibilities.Possibility;
import jsesh.glyphs.possibilities.PossibilityRepository;
import jsesh.parser.MDCSyntaxError;
import jsesh.model.constants.SymbolCodes;
import jsesh.model.AlphabeticCharacter;
import jsesh.model.constants.ScriptCode;
import jsesh.model.Cadrat;
import jsesh.model.HBox;
import jsesh.model.Hieroglyph;
import jsesh.model.InnerEdit;
import jsesh.model.LineBreak;
import jsesh.model.MDCPosition;
import jsesh.model.ModelElement;
import jsesh.model.Superscript;
import jsesh.model.TopItem;
import jsesh.model.HieroglyphicText;
import jsesh.model.operations.ModelOperation;
import jsesh.model.tools.CadratStarInserter;
import jsesh.model.tools.HorizontalGrouper;
import jsesh.model.tools.VerticalGrouper;
import jsesh.ui.editor.workflow.CaretMoves;
import jsesh.ui.editor.workflow.CartoucheEditing;
import jsesh.ui.editor.workflow.EditingSession;
import jsesh.ui.editor.workflow.GroupEditing;
import jsesh.ui.editor.workflow.GroupingHelper;
import jsesh.ui.editor.workflow.InsertionEditing;
import jsesh.ui.editor.workflow.LineEditing;
import jsesh.ui.editor.workflow.PhilologyEditing;
import jsesh.ui.editor.workflow.PictureEditing;
import jsesh.ui.editor.workflow.SignEditing;
import jsesh.ui.editor.workflow.ZoneEditing;
import jsesh.document.EditingScope;
import jsesh.document.HieroglyphicTextModel;
import jsesh.document.caret.MDCCaret;
import jsesh.document.caret.MDCCaretChangeListener;
import jsesh.io.mdc.MdCModelWriter;
import jsesh.io.mdc.MdcTextHelper;

/**
 * An abstract representation of the editing process of a hieroglyphic text.
 * <p>
 * The manipulations themselves live in the classes of
 * `jsesh.ui.editor.workflow` (reached through a private `EditingSession`);
 * this class keeps the typing state (code, separator, possibilities), the mode
 * and the undo access.
 * <p>
 * TODO : current version: sign insertion should be done in two steps.
 * <ol>
 * <li>find what text needs to be written
 * <li>replace the "old text" by this new text
 * <li>in a second step, try to implement the "events contain undo commands"
 * system. It's likely that the current system is too precise. We always go
 * through TextModel, and the events can be generated at that level (and not at
 * the model element actual level, which is probably too fine ?)
 * </ol>
 * TODO : check if we didn't implement the previous TODO !!!
 * <p>
 * TODO : cleanup. find unused methods from previous versions, and suppress
 * them.
 * <p>
 * TODO: the editor should be able to work on MDCDocuments, in order to capture
 * the text orientation IN the model (or move the orientation in the
 * HieroglyphicTextModel ?? (LOGICAL THING TO DO!!!)
 *
 * @author rosmord
 */

public class JMDCEditorWorkflow implements MDCCaretChangeListener {

    private static final System.Logger LOGGER = System.getLogger(JMDCEditorWorkflow.class.getName());

  
    // NOTE : each method which has been reread for undo/redo capability will be
    // associated with a comment

    /**
     * Cursor position and selection.
     */
    private MDCCaret caret;

    /// Where the last sign was inserted by [#insertSignAtInnerPosition(String)],
    /// so that [#nextPossibility()] can replace it. Null if the last sign was
    /// added at top level.
    private MDCPosition innerRetryPosition = null;

    /**
     * The code being typed
     */
    private final StringBuffer currentCode;

    private char currentSeparator = ' ';

    /**
     * The current hieroglyphic text.
     */
    private HieroglyphicTextModel hieroglyphicTextModel;

    /**
     * What typed keys produce: hieroglyphs, latin text, transliteration...
     */
    private InputMode mode;

    /**
     * System for handling multiple choices of glyphs.
     */
    private final PossibilitiesHandler possibilitiesHandler;

    /**
     * Internal event listener.
     */
    private ObservableEventListener<TextEvent> textChangeListener = e -> textChanged(e);

    /// Listeners to the text and the caret.
    private final List<MDCModelEditionListener> listeners;

    /// Listeners to the typing in progress.
    private final List<TypingListener> typingListeners = new ArrayList<>();

    /// What the editing commands of each domain share with this workflow.
    private final EditingSession session = new Session();

    /// Building and choosing insertions (`%insert`).
    private final InsertionEditing insertions = new InsertionEditing(session);

    /// Zones (`%zone`) and margin notes.
    private final ZoneEditing zones = new ZoneEditing(session);

    /// Pictures (`%picture`).
    private final PictureEditing pictures = new PictureEditing(session);

    /// Cartouches and other enclosures.
    private final CartoucheEditing cartouches = new CartoucheEditing(session);

    /// Line and page breaks, alignment of lines, tabs, line numbers.
    private final LineEditing lines = new LineEditing(session);

    /// Changes of signs (size, rotation, flags...).
    private final SignEditing signs = new SignEditing(session);

    /// Grouping, ligatures, colour and shading of whole items.
    private final GroupEditing groups = new GroupEditing(session);

    /// Moves of the cursor, and the selection.
    private final CaretMoves moves = new CaretMoves(session);

    /// Philological markup.
    private final PhilologyEditing philology = new PhilologyEditing(session);

    public JMDCEditorWorkflow(PossibilityRepository possibilityRepository) {
        this(new HieroglyphicTextModel(), possibilityRepository);
    }

    public JMDCEditorWorkflow(HieroglyphicTextModel data, PossibilityRepository possibilityRepository) {
        listeners = new ArrayList<>();
        possibilitiesHandler = new PossibilitiesHandler(possibilityRepository);
        // The state must be ready before the text is set: setting the text
        // puts the caret at the start, and the mode follows what is there.
        currentCode = new StringBuffer();
        mode = InputMode.HIEROGLYPHS;
        setHieroglyphicTextModel(data);
    }

    /// Adds a listener to the text and the caret.
    ///
    /// @param l the listener.
    public void addMDCModelListener(MDCModelEditionListener l) {
        listeners.add(l);
    }

    /// Removes a listener added with [#addMDCModelListener(MDCModelEditionListener)].
    ///
    /// @param l the listener.
    public void removeMDCModelListener(MDCModelEditionListener l) {
        listeners.remove(l);
    }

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

    /**
     * Adds a sign coorresponding to currentCode to the cadrat before the
     * insertion point.
     */

    public void addSameLevel() {
        EditingScope scope = scope();
        ModelElement elt = scope.getElementBefore(caret.getLocalInsertPosition());
        if (elt instanceof Cadrat) {
            Cadrat c = (Cadrat) elt.deepCopy(); // Won't be needed in the future
            // if getElementBefore sends
            // copies too.
            // get last hbox.
            HBox hbox = c.getHBox(c.getNumberOfChildren() - 1);
            // add sign :
            Hieroglyph hiero = buildHieroglyphFromCode(currentCode.toString());
            hbox.addHorizontalListElement(hiero);
            scope.replaceElementBefore(caret.getLocalInsertPosition(), c);
            clearCode();
            clearSeparator();
        }
    }

    /**
     * Accept a separator, and possibly insert the current code in the text.
     * <p>
     * The separator is used to groups new signs ; it can be ' ', '*', ':' or
     * '&'. The exact effect depends on currentCode and on the presence of a
     * previous separator.
     * <p>
     * if currentCode is empty and there is no current separator, the separator
     * becomes the current separator. if there is a current separator, the
     * current separator is used to group the last two signs before the
     * separator, and the new separator becomes the current separator.
     *
     * <p>
     * If currentCode is not empty, add the corresponding glyph to the model,
     * according to the current separator, and then make sep the current
     * separator.
     *
     * @param sep the next separator.
     */

    // New implementation in two steps
    // Step a) build the new text fragment
    // Step b) replace the old text fragment (possibly empty) with the new one.
    public void acceptSeparator(char sep) {
        if (currentCode.length() != 0) {
            possibilitiesHandler.init(getCurrentCode(), currentSeparator);
            addCodeAndThenGroup();
        } else {
            groupTwoPreviousBySeparator();
        }
        clearMark();
        currentSeparator = sep;
        notifyCodeChangeListeners();
        notifySeparatorChangeListeners();
    }

    /**
     * Use next possible choice for the previously input code.
     */
    public void nextPossibility() {
        if (possibilitiesHandler.hasPossibilities()) {
            replaceLastPossibility(possibilitiesHandler::next);
        }
    }

    /// Prepares the choice of a possibility in a list, as an alternative to
    /// cycling with [#nextPossibility()].
    ///
    /// Like the space key, this accepts the code being typed (if any), using its
    /// first possibility. The choices are then available through
    /// [#getPossibilityChoices()] and [#selectPossibility(int)].
    ///
    /// @return true if the sign just entered has several possibilities to choose from.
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

    /// Index, in [#getPossibilityChoices()], of the possibility currently in the text.
    public int getSelectedPossibilityIndex() {
        return possibilitiesHandler.hasPossibilities() ? possibilitiesHandler.getSelectedIndex() : -1;
    }

    /// Replaces the sign just entered by another of its possibilities.
    ///
    /// Does nothing if the cursor has moved since the sign was entered.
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
        hieroglyphicTextModel.undo();
        if (innerRetryPosition != null) {
            // The undo has put the caret back at top level.
            caret.setInsertPosition(innerRetryPosition);
        }
        selector.run();
        addCodeAndThenGroup();
    }

    /**
     * Adds a sign whose code is "code" to the text.
     *
     * @param code the sign code (which has the form of an identifier).
     */

    public void addSign(String code) {
        scope().insertElementAt(caret.getLocalInsertPosition(),
                buildItemForSignCode(code));
        clearCode();
    }

    /**
     * @param c
     */
    public void addToCode(char c) {
        possibilitiesHandler.clear();
        currentCode.append(c);
        notifyCodeChangeListeners();
    }

    @Override
    public void caretChanged(MDCCaret caret) {
        for (Iterator<MDCModelEditionListener> i = listeners.iterator(); i
                .hasNext();) {
            MDCModelEditionListener l = i.next();
            l.caretChanged(caret);
        }
    }

    /**
     * Clear the text in the current model.
     */
    public void clear() {
        possibilitiesHandler.clear();
        hieroglyphicTextModel.clear();
        clearCode();
        clearSeparator();
    }

    /// Empties the code being typed (and tells the listeners). Doesn't touch
    /// the possibilities or the separator.
    private void clearCode() {
        currentCode.setLength(0);
        notifyCodeChangeListeners();
    }

    /// Removes the selection, and resets the separator.
    private void clearMark() {
        caret.unsetMark();
        clearSeparator();
    }

    /// Resets the current separator, so that the next sign goes in a quadrat
    /// of its own.
    private void clearSeparator() {
        currentSeparator = ' ';
        notifySeparatorChangeListeners();
    }

    /**
     * Deletes the current selection.
     */
    public void removeSelectedText() {
        possibilitiesHandler.clear();
        scope().removeElements(caret.getLocalMinPosition(),
                caret.getLocalMaxPosition());
        clearSeparator();
    }

    public void deleteCursorChangeListener(MDCCaretChangeListener l) {
        caret.removeCaretChangeListener(l);
    }

    /// Erases the element after the cursor, when the cursor stands inside a
    /// quadrat (see [jsesh.model.CaretGranularity#INNER]); erases the selection, if any.
    /// Does nothing otherwise.
    public void doDelete() {
        possibilitiesHandler.clear();
        if (currentCode.length() > 0 || currentSeparator != ' ') {
            return;
        }
        if (caret.hasSelection()) {
            removeSelectedText();
        } else if (caret.isInsertInner()) {
            applyInnerEdit(new InnerEdit(getHieroglyphicTextModel().getHieroglyphicText(),
                    caret.getInsertExactPosition()).deleteAfter());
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
        MDCPosition where = caret.getInsertExactPosition();
        boolean done = applyInnerEdit(new InnerEdit(getHieroglyphicTextModel().getHieroglyphicText(), where)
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
        MDCPosition start = caret.getInsertPosition();
        MDCPosition end = new MDCPosition(start.getIndex() + 1);
        List<TopItem> replacement = result.replacement().map(List::of).orElse(List.of());
        hieroglyphicTextModel.replaceElement(start, end, replacement);
        caret.setInsertPosition(result.caret());
        caret.unsetMark();
        return true;
    }

    /**
     * Erase text according to the context.
     * <p>
     * The erased text might be : an incomplete code (if any), a separator (if
     * any) a whole selection (if any) or the item just in front of the cursor
     * (still if any).
     * <p>
     * When the cursor stands inside a quadrat (see {@link jsesh.model.CaretGranularity#INNER}),
     * the item just in front of the cursor is the element of the quadrat which
     * precedes it.
     */
    public void doBackspace() {

        possibilitiesHandler.clear();

        if (currentCode.length() > 0) {
            currentCode.replace(currentCode.length() - 1, currentCode.length(),
                    "");
            notifyCodeChangeListeners();
        } else if (currentSeparator != ' ') {
            clearSeparator();
        } else {
            // Line numbers (superscripts) are edited letter by letter;
            // alphabetic characters are elements of their own.
            if (caret.hasSelection()) {
                removeSelectedText();
            } else if (caret.isInsertInner()) {
                applyInnerEdit(new InnerEdit(getHieroglyphicTextModel().getHieroglyphicText(),
                        caret.getInsertExactPosition()).deleteBefore());
            } else if (scope().getElementBefore(caret.getLocalInsertPosition()) instanceof Superscript) {
                removeSingleLetter();
            } else {
                removeTopItem();
            }
        }
        clearSeparator();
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

    public MDCCaret getCaret() {
        return caret;
    }

    /// Returns the code being typed (a copy: it can't be changed from
    /// outside).
    ///
    /// @return the current glyph code being entered, possibly empty.
    public String getCurrentCode() {
        return currentCode.toString();
    }

    /**
     * @return Returns the currentSeparator.
     */

    public char getCurrentSeparator() {
        return currentSeparator;
    }

    /**
     * Return the manuel de codage text for the current model.
     *
     * @return the manuel de codage text for the current model.
     */

    public String getMDCCode() {
        StringWriter sw = new StringWriter();
        new MdCModelWriter().write(sw, hieroglyphicTextModel.getHieroglyphicText(),
                hieroglyphicTextModel.buildFirstPosition(), hieroglyphicTextModel.getLastPosition());
        return sw.toString();
    }

    // Set the data of the current model to String

    public void setMDCCode(String txt) throws MDCSyntaxError {
        possibilitiesHandler.clear();
        hieroglyphicTextModel.setMDCCode(txt);
        clearSeparator();
    }

    /**
     * @return Returns the mode.
     */

    public InputMode getMode() {
        return mode;
    }

    /// Sets the writing mode : hieroglyphs, latin, etc.
    ///
    /// @param mode the new mode.
    public void setMode(InputMode mode) {
        possibilitiesHandler.clear();
        changeMode(mode);
        clearSeparator();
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

    /// After a caret move (not while typing), adapts the mode to the text
    /// around the caret: typing after a word continues the word, typing after
    /// hieroglyphs types hieroglyphs.
    ///
    /// The element before the caret is used; at the beginning of a line, the
    /// element after the caret. Comments, tabulations, etc. don't change the
    /// mode.
    private void followCaret() {
        EditingScope scope = scope();
        MDCPosition p = caret.getLocalInsertPosition();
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

    /**
     * Returns a <em>copy</em> of the selection, as a new HieroglyphicText.
     *
     * @return
     */

    public HieroglyphicText getSelectionAsHieroglyphicText() {
        HieroglyphicText topItemList = new HieroglyphicText();
        if (caret.hasMark()) {
            List<TopItem> l = scope().getTopItemsBetween(
                    caret.getLocalMinPosition(), caret.getLocalMaxPosition());
            topItemList.addAll(l);
        }
        return topItemList;
    }

    /**
     * Insert a list of TopItems in the text.
     *
     * @param elements a
     */

    @SuppressWarnings("unchecked")
    public boolean insertElements(List elements) {
        possibilitiesHandler.clear();
        return scope().insertElementsAt(caret.getLocalInsertPosition(),
                (List<TopItem>) elements);
    }

    /**
     *
     */

    public void insertHalfSpace() {
        possibilitiesHandler.clear();
        Hieroglyph h = new Hieroglyph(SymbolCodes.HALFSPACE);
        scope().insertElementAt(caret.getLocalInsertPosition(),
                h.buildTopItem());
    }

    /**
     * @param mdcText
     */

    public void insertMDC(String mdcText) {
        try {
            possibilitiesHandler.clear();
            scope().insertMDCText(caret.getLocalInsertPosition(), mdcText);
        } catch (MDCSyntaxError e) {
            throw new RuntimeException(e);
        }
    }

    /**
     *
     */

    public void insertSpace() {
        possibilitiesHandler.clear();
        Hieroglyph h = new Hieroglyph(SymbolCodes.FULLSPACE);
        scope().insertElementAt(caret.getLocalInsertPosition(),
                h.buildTopItem());
    }

    /**
     * @param key
     * @return true if the typed key correspond to a possible code character..
     */

    public boolean isCodeChar(char key) {
        return (Character.isLetterOrDigit(key) || key == '\'' || key == '-');
    }

    /**
     * @param key
     * @return true if key corresponds to a MDC separator.
     */

    public boolean isSeparatorChar(char key) {
        return (key == ' ') || (key == ':') || (key == '*') || (key == '&');
    }

    /**
     * Send a char to the current editing process. The char will be processed
     * according to the current state of the workflow.
     *
     * @param key
     */

    public void keyTyped(char key) {
        if (mode == InputMode.HIEROGLYPHS) {
            if (currentSeparator == ' ' && key == ' '
                    && currentCode.length() == 0) {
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
        } else {
            addAlphabeticChar(key);
        }
    }

    /// Building insertions (`%insert`), and choosing among the ways of inserting.
    public InsertionEditing insertions() {
        return insertions;
    }

    /// Zones (`%zone`) and margin notes: creating them, changing their
    /// settings, moving in and out of them.
    public ZoneEditing zones() {
        return zones;
    }

    /// Pictures (`%picture`): inserting them and changing their settings.
    public PictureEditing pictures() {
        return pictures;
    }

    /// Cartouches and other enclosures: creating them, and their settings
    /// (`fill`, `kern`, `square`).
    public CartoucheEditing cartouches() {
        return cartouches;
    }

    /// Lines: line and page breaks, alignment of lines, dynamic tabs, line
    /// numbers, and the MdC of the current line.
    public LineEditing lines() {
        return lines;
    }

    /// Changes of signs: size, rotation, reversal, shading, word endings and
    /// other flags, for the signs of the selection or the last sign.
    public SignEditing signs() {
        return signs;
    }

    /// Commands on groups of items: quadrats, stacks, ligatures, taking groups
    /// apart, centring, the group editor, and the colour and shading of whole
    /// items.
    public GroupEditing groups() {
        return groups;
    }

    /// Moves of the cursor (by stops, lines, words), the selection, and the
    /// granularity of the cursor.
    public CaretMoves moves() {
        return moves;
    }

    /// Philological markup (editor's additions, erased signs...), as signs or
    /// as structures, as the document says.
    public PhilologyEditing philology() {
        return philology;
    }

    public void redo() {
        hieroglyphicTextModel.redo();
    }

    /**
     * Remove the element in front of the cursor.
     */

    public void removeTopItem() {
        possibilitiesHandler.clear();
        MDCPosition position = caret.getLocalInsertPosition();
        scope().removeElements(position.getPreviousPosition(1), position);
        clearSeparator();
    }

    public void undo() {
        hieroglyphicTextModel.undo();
    }

    /**
     * Process a notification of text change from the text model.
     * <p>
     * Update our data, and notify our own observers.
     * 
     * @param e
     */
    private void textChanged(TextEvent e) {

        switch (e) {
            case NewTextEvent _tmp_ -> {
                // A new Text has been loaded.
                // We set up the caret, but this should be placed in the caret
                // itself !
                caret.changeModel(hieroglyphicTextModel.getHieroglyphicText());

                for (MDCModelEditionListener l : listeners) {
                    l.textChanged();
                }
                clearSeparator();
            }
            case TextOperationEvent(ModelOperation operation) -> {
                for (MDCModelEditionListener l : listeners) {
                    l.textEdited(operation);
                }
            }
        }        
    }

    public HieroglyphicTextModel getHieroglyphicTextModel() {
        return hieroglyphicTextModel;
    }

    public final void setHieroglyphicTextModel(
            HieroglyphicTextModel newHieroglyphicTextModel) {

        if (this.hieroglyphicTextModel == newHieroglyphicTextModel) {
            return;
        }

        if (hieroglyphicTextModel != null) {
            hieroglyphicTextModel.removeListener(textChangeListener);
            caret.removeCaretChangeListener(this);
        }
        this.hieroglyphicTextModel = newHieroglyphicTextModel;
        hieroglyphicTextModel.addListener(textChangeListener);
        caret = new MDCCaret(hieroglyphicTextModel.getHieroglyphicText());
        moves.setCursor(hieroglyphicTextModel.buildFirstPosition());
        caret.addCaretChangeListener(this);
        possibilitiesHandler.clear();
        textChanged(new NewTextEvent()); // We have changed the whole text.
    }

    /**
     * Add an element specified by an external layer.
     *
     * @param element
     */
    public void insertElement(ModelElement element) {
        possibilitiesHandler.clear();
        scope().insertElementAt(caret.getLocalInsertPosition(),
                element.buildTopItem());
    }

    /// Inserts plain text (e.g. pasted from another application) at the
    /// caret, as alphabetic characters in the script of the current mode
    /// (latin in hieroglyphic mode). Line breaks in the text become line
    /// breaks in the document.
    ///
    /// @param text the text.
    public void insertPlainText(String text) {
        possibilitiesHandler.clear();
        char scriptCode = mode.getScript().orElse(ScriptCode.LATIN).getMdcCode();
        List<TopItem> items = new ArrayList<>();
        String[] textLines = text.split("\r\n|\n|\r", -1);
        for (int i = 0; i < textLines.length; i++) {
            if (i > 0) {
                items.add(new LineBreak());
            }
            items.addAll(AlphabeticCharacter.fromMdcText(scriptCode, textLines[i]));
        }
        if (!items.isEmpty()) {
            scope().insertElementsAt(caret.getLocalInsertPosition(), items);
        }
    }

    public boolean canUndo() {
        return hieroglyphicTextModel.canUndo();
    }

    public boolean canRedo() {
        return hieroglyphicTextModel.canRedo();
    }

    public boolean mustSave() {
        return hieroglyphicTextModel.mustSave();
    }

    // --------------------------------------------------------------------------------------------------------------
    // Private methods
    // --------------------------------------------------------------------------------------------------------------

    /// The scope where the editing commands work: the text itself, or the
    /// content of the cartouche where the cursor stands (see
    /// [MDCCaret#getScope()]). Positions in it are the caret's *local*
    /// positions ([MDCCaret#getLocalInsertPosition()]...).
    private EditingScope scope() {
        return new EditingScope(hieroglyphicTextModel, caret.getScope());
    }

    /**
     * Method called when a regular letter is added to the text.
     *
     * @param key
     */

    private void addAlphabeticChar(char key) {
        possibilitiesHandler.clear();
        if (key == 8) {
            doBackspace();
        } else {
            insertOrExtendAlphabeticText(key);
        }
        clearSeparator();
    }

    /**
     * Inserts key at the caret: a new alphabetic character, or, in line number
     * mode, a letter added to the Superscript before the caret.
     */
    private void insertOrExtendAlphabeticText(char key) {
        EditingScope scope = scope();
        MDCPosition position = caret.getLocalInsertPosition();
        TopItem elementBefore = scope.getElementBefore(position);

        if (mode == InputMode.LINE_NUMBER) {
            String toAdd = Character.toString(key);
            if (elementBefore instanceof Superscript) {
                Superscript txt = ((Superscript) elementBefore).deepCopy();
                txt.setText(txt.getText() + toAdd);
                scope.replaceElementBefore(position, txt);
            } else {
                scope.insertElementAt(position,
                        new Superscript(toAdd).buildTopItem());
            }
        } else if (mode == InputMode.TRANSLITERATION && key == '^') {
            // MdC notation for "next letter is uppercase".
            changeMode(InputMode.UPPERCASE_TRANSLITERATION);
        } else {
            char scriptCode = mode.getScript().orElseThrow().getMdcCode();
            String mdcText = Character.toString(key);
            if (mode == InputMode.UPPERCASE_TRANSLITERATION) {
                // Most of the time, only one uppercase char will be needed !!!
                changeMode(InputMode.TRANSLITERATION);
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

    /**
     * Remove a single letter from the line number (superscript) in front of
     * the cursor. Erase it if it becomes empty.
     */
    private void removeSingleLetter() {
        EditingScope scope = scope();
        if (scope.getElementBefore(caret.getLocalInsertPosition()) instanceof Superscript txt) {
            // If txt is or would be empty, suppress it
            if (txt.getText().length() <= 1) {
                removeTopItem();
            } else {
                Superscript newText = txt.deepCopy();
                // Suppress only one char.
                newText.setText(txt.getText().substring(0,
                        txt.getText().length() - 1));
                scope.replaceElementBefore(
                        caret.getLocalInsertPosition(), newText);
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

    /**
     * Add the element(s) corresponding to the current code, and group them
     * using the current separator.
     */
    private void addCodeAndThenGroup() {
        // Build a list of items to add.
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
        EditingScope scope = scope();
        MDCPosition pos1, pos2;
        pos1 = caret.getLocalInsertPosition();
        pos2 = pos1.getPreviousPosition(1);
        TopItem head = scope.getItemBefore(pos1);

        List<TopItem> newElements = groupBy(head, items, possibilitiesHandler.getSeparator());
        scope.replaceElement(pos1, pos2, newElements);
        clearCode();
    }

    /**
     * Group the two elements in front of the cursor according to the
     */
    private void groupTwoPreviousBySeparator() {
        if (caret.isInsertInner()) {
            // Inside a quadrat, signs are combined as they are inserted.
            return;
        }
        // group only.
        EditingScope scope = scope();
        MDCPosition pos2 = caret.getLocalInsertPosition();
        MDCPosition pos1 = pos2.getPreviousPosition(2);
        List<TopItem> items = scope.getTopItemsBetween(pos1,
                pos2);
        if (items.size() == 2) {
            // Only grouping is done.
            List<TopItem> newElements = groupBy(items.get(0),
                    items.subList(1, items.size()), currentSeparator);
            scope.replaceElement(pos1, pos2, newElements);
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

    /**
     * Group the two groups before the insert mark according to this separator
     * All parameters should be copies of the original elements.
     *
     * @param head the item just before the group which should be inserted (may
     *             be null)
     * @param tail the 'new' items (usually, one, but glossary entry might be
     *             whole words).
     * @param sep  one of ' ' ; '*' , ':' or '&'.
     * @return the list of items which should replace head (or head and tail, it
     *         depends).
     */

    private List<TopItem> groupBy(TopItem head, List<TopItem> tail, char sep) {
        // No need for grouping when separator is '-'
        if (sep == ' ') {
            ArrayList<TopItem> result = new ArrayList<>();
            if (head != null) {
                result.add(head);
            }
            result.addAll(tail);
            return result;
        } else {
            // A) try to group tail as one quadrat.
            //
            if (head == null) {
                return tail;
            }
            if (tail.isEmpty()) {
                return Collections.singletonList(head);
            }
            TopItem secondElement;
            if (tail.size() == 1) {
                secondElement = tail.get(0);
            } else {
                HorizontalGrouper grouper = new HorizontalGrouper();
                ArrayList<ModelElement> tmpList = new ArrayList<>();
                // tmpList.add(head);
                tmpList.addAll(tail);
                secondElement = grouper.buildCadrat(tmpList);
            }
            // we now have two elements.
            switch (sep) {
                case '*':
                    return buildCombinedQuadrat(head, secondElement);
                case ':':
                    return buildVerticalStack(head, secondElement);
                case '&': {
                    ArrayList<TopItem> list = new ArrayList<>();
                    list.add(head);
                    list.addAll(tail);
                    return GroupingHelper.buildLigature(list);
                }
                default: // Should not happen.
                    throw new RuntimeException("bad separator " + sep);
            }
        }
    }

    /**
     * stack the last two cadrats.
     */

    private List<TopItem> buildVerticalStack(TopItem head, TopItem secondElement) {
        ArrayList<TopItem> result = new ArrayList<>();
        VerticalGrouper f = new VerticalGrouper();
        List<TopItem> elts = new ArrayList<>();
        elts.add(head);
        elts.add(secondElement);
        if (elts.size() == 2) {
            Cadrat c = f.buildCadrat(elts);
            if (c != null) {
                result.add(c);
            }
        }
        if (result.isEmpty()) {
            result.add(head);
            result.add(secondElement);
        }
        return result;
    }

    private Hieroglyph buildHieroglyphFromCode(String code) {
        Hieroglyph hiero;
        if ("o".equals(code)) {
            hiero = new Hieroglyph(SymbolCodes.REDPOINT);
        } else {
            hiero = new Hieroglyph(code);
        }
        return hiero;
    }

    /**
     * group two quadrats, inserting the second in the <em>lower</em> row of
     * the first.
     */
    private List<TopItem> buildCombinedQuadrat(TopItem head,
            TopItem secondElement) {
        ArrayList<TopItem> result = new ArrayList<>();
        CadratStarInserter f = new CadratStarInserter();
        Cadrat c = f.buildCadrat(head, secondElement);
        if (c != null) {
            result.add(c);
        } else {
            result.add(head);
            result.add(secondElement);
        }
        return result;
    }

    /// The view of this workflow given to the editing commands of each domain.
    private final class Session implements EditingSession {

        @Override
        public HieroglyphicTextModel getModel() {
            return hieroglyphicTextModel;
        }

        @Override
        public MDCCaret getCaret() {
            return caret;
        }

        @Override
        public void interruptTyping() {
            possibilitiesHandler.clear();
            clearSeparator();
        }

        @Override
        public void forgetPossibilities() {
            possibilitiesHandler.clear();
        }

        @Override
        public void commitTyping() {
            possibilitiesHandler.clear();
            acceptSeparator(' ');
        }

        @Override
        public void clearMark() {
            JMDCEditorWorkflow.this.clearMark();
        }

        @Override
        public void followCaret() {
            JMDCEditorWorkflow.this.followCaret();
        }
    }
}
