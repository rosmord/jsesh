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
 *
 * The TODO of 2004 ("find a better inner representation, perhaps a
 * state-oriented one, to manage data like the currentSeparator [...]
 * Basically: we always clear the states, except in some particular
 * transitions") was dealt with in December 2026: the typing state lives in
 * Typing, which ends the typing by itself on any change of the text or of the
 * caret it didn't make; a command only has to say so when it needs a
 * different behaviour (see EditingSession).
 */
package jsesh.ui.editor;

import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;

import org.qenherkhopeshef.observable.ObservableEventListener;

import jsesh.document.EditingScope;
import jsesh.document.HieroglyphicTextModel;
import jsesh.document.caret.MDCCaret;
import jsesh.document.caret.MDCCaretChangeListener;
import jsesh.document.events.NewTextEvent;
import jsesh.document.events.TextEvent;
import jsesh.document.events.TextOperationEvent;
import jsesh.glyphs.possibilities.PossibilityRepository;
import jsesh.io.mdc.MdCModelWriter;
import jsesh.model.AlphabeticCharacter;
import jsesh.model.Hieroglyph;
import jsesh.model.HieroglyphicText;
import jsesh.model.LineBreak;
import jsesh.model.MDCPosition;
import jsesh.model.ModelElement;
import jsesh.model.TopItem;
import jsesh.model.constants.ScriptCode;
import jsesh.model.constants.SymbolCodes;
import jsesh.model.operations.ModelOperation;
import jsesh.parser.MDCSyntaxError;
import jsesh.ui.editor.workflow.CaretMoves;
import jsesh.ui.editor.workflow.CartoucheEditing;
import jsesh.ui.editor.workflow.EditingSession;
import jsesh.ui.editor.workflow.GroupEditing;
import jsesh.ui.editor.workflow.InsertionEditing;
import jsesh.ui.editor.workflow.LineEditing;
import jsesh.ui.editor.workflow.PhilologyEditing;
import jsesh.ui.editor.workflow.PictureEditing;
import jsesh.ui.editor.workflow.SignEditing;
import jsesh.ui.editor.workflow.ZoneEditing;

/// The editing process of a hieroglyphic text, without the Swing component:
/// the text model, the caret, the listeners, undo and redo.
///
/// The work itself is done by objects obtained from this one:
///
/// - [#typing()]: the typing in progress (code being typed, separator,
///   possibilities, input mode);
/// - [#moves()], [#signs()], [#groups()], [#insertions()], [#lines()],
///   [#zones()], [#cartouches()], [#pictures()], [#philology()]: the editing
///   commands, grouped by domain (package `jsesh.ui.editor.workflow`).
///
/// They share a private [EditingSession]. Every change of the text and of the
/// caret is passed to [Typing], which decides whether it ends the typing in
/// progress: the commands don't have to.
///
/// TODO: the editor should be able to work on MDCDocuments, in order to
/// capture the text orientation IN the model (or move the orientation in the
/// HieroglyphicTextModel ?? (LOGICAL THING TO DO!!!)
///
/// @author rosmord
public class JMDCEditorWorkflow implements MDCCaretChangeListener {

    /// Cursor position and selection.
    private MDCCaret caret;

    /// The current hieroglyphic text.
    private HieroglyphicTextModel hieroglyphicTextModel;

    /// Internal event listener.
    private final ObservableEventListener<TextEvent> textChangeListener = e -> textChanged(e);

    /// Listeners to the text and the caret.
    private final List<MDCModelEditionListener> listeners = new ArrayList<>();

    /// What the editing commands of each domain share with this workflow.
    private final EditingSession session = new Session();

    /// The typing in progress.
    private final Typing typing;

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
        // The typing must be ready before the text is set: setting the text
        // puts the caret at the start, and the mode follows what is there.
        typing = new Typing(session, possibilityRepository);
        setHieroglyphicTextModel(data);
    }

    // ---- listeners ----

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

    public void deleteCursorChangeListener(MDCCaretChangeListener l) {
        caret.removeCaretChangeListener(l);
    }

    @Override
    public void caretChanged(MDCCaret caret) {
        typing.externalChange();
        for (MDCModelEditionListener l : new ArrayList<>(listeners)) {
            l.caretChanged(caret);
        }
    }

    /// Processes a notification of text change from the text model: the
    /// typing is told first, then our own listeners.
    private void textChanged(TextEvent e) {
        typing.externalChange();
        switch (e) {
            case NewTextEvent _tmp_ -> {
                // A new Text has been loaded.
                // We set up the caret, but this should be placed in the caret
                // itself !
                caret.changeModel(hieroglyphicTextModel.getHieroglyphicText());
                for (MDCModelEditionListener l : new ArrayList<>(listeners)) {
                    l.textChanged();
                }
            }
            case TextOperationEvent(ModelOperation operation) -> {
                for (MDCModelEditionListener l : new ArrayList<>(listeners)) {
                    l.textEdited(operation);
                }
            }
        }
    }

    // ---- the parts of the workflow ----

    /// The typing in progress: the code being typed, the separator, the
    /// possibilities for the last sign, the input mode, and the typed keys.
    public Typing typing() {
        return typing;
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

    // ---- text and caret ----

    public MDCCaret getCaret() {
        return caret;
    }

    public HieroglyphicTextModel getHieroglyphicTextModel() {
        return hieroglyphicTextModel;
    }

    public final void setHieroglyphicTextModel(HieroglyphicTextModel newHieroglyphicTextModel) {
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
        textChanged(new NewTextEvent()); // We have changed the whole text.
    }

    /// Returns the Manuel de Codage text for the current model.
    ///
    /// @return the manuel de codage text for the current model.
    public String getMDCCode() {
        StringWriter sw = new StringWriter();
        new MdCModelWriter().write(sw, hieroglyphicTextModel.getHieroglyphicText(),
                hieroglyphicTextModel.buildFirstPosition(), hieroglyphicTextModel.getLastPosition());
        return sw.toString();
    }

    /// Replaces the whole text by a Manuel de Codage text.
    ///
    /// @param txt the text.
    /// @throws MDCSyntaxError if the text can't be parsed.
    public void setMDCCode(String txt) throws MDCSyntaxError {
        hieroglyphicTextModel.setMDCCode(txt);
    }

    /// Clears the text in the current model, and the typing in progress
    /// (including the code being typed).
    public void clear() {
        hieroglyphicTextModel.clear();
        typing.reset();
    }

    /// Returns a *copy* of the selection, as a new HieroglyphicText.
    ///
    /// @return the selected items, possibly none.
    public HieroglyphicText getSelectionAsHieroglyphicText() {
        HieroglyphicText topItemList = new HieroglyphicText();
        topItemList.addAll(session.selectedItems());
        return topItemList;
    }

    // ---- insertions and deletions ----

    /// Deletes the current selection.
    public void removeSelectedText() {
        scope().removeElements(caret.getLocalMinPosition(), caret.getLocalMaxPosition());
    }

    /// Removes the element in front of the cursor.
    public void removeTopItem() {
        MDCPosition position = caret.getLocalInsertPosition();
        scope().removeElements(position.getPreviousPosition(1), position);
    }

    /// Inserts a list of TopItems in the text.
    ///
    /// @param elements the items.
    /// @return true if they could be inserted.
    @SuppressWarnings("unchecked")
    public boolean insertElements(List elements) {
        return scope().insertElementsAt(caret.getLocalInsertPosition(), (List<TopItem>) elements);
    }

    /// Adds an element specified by an external layer.
    ///
    /// @param element the element.
    public void insertElement(ModelElement element) {
        scope().insertElementAt(caret.getLocalInsertPosition(), element.buildTopItem());
    }

    /// Inserts a half space.
    public void insertHalfSpace() {
        scope().insertElementAt(caret.getLocalInsertPosition(),
                new Hieroglyph(SymbolCodes.HALFSPACE).buildTopItem());
    }

    /// Inserts a full space.
    public void insertSpace() {
        scope().insertElementAt(caret.getLocalInsertPosition(),
                new Hieroglyph(SymbolCodes.FULLSPACE).buildTopItem());
    }

    /// Inserts a Manuel de Codage text at the cursor.
    ///
    /// @param mdcText the text.
    public void insertMDC(String mdcText) {
        try {
            scope().insertMDCText(caret.getLocalInsertPosition(), mdcText);
        } catch (MDCSyntaxError e) {
            throw new RuntimeException(e);
        }
    }

    /// Inserts plain text (e.g. pasted from another application) at the
    /// caret, as alphabetic characters in the script of the current mode
    /// (latin in hieroglyphic mode). Line breaks in the text become line
    /// breaks in the document.
    ///
    /// @param text the text.
    public void insertPlainText(String text) {
        char scriptCode = typing.getMode().getScript().orElse(ScriptCode.LATIN).getMdcCode();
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

    // ---- undo ----

    public void undo() {
        hieroglyphicTextModel.undo();
    }

    public void redo() {
        hieroglyphicTextModel.redo();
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

    // ---- private ----

    /// The scope where the editing commands work: the text itself, or the
    /// content of the cartouche where the cursor stands (see
    /// [MDCCaret#getScope()]). Positions in it are the caret's *local*
    /// positions ([MDCCaret#getLocalInsertPosition()]...).
    private EditingScope scope() {
        return session.scope();
    }

    /// The view of this workflow given to the typing and to the editing
    /// commands of each domain.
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
        public void commitTyping() {
            typing.commit();
        }

        @Override
        public void keepingSeparator(Runnable command) {
            typing.keepingSeparator(command);
        }

        @Override
        public void followCaret() {
            typing.followCaret();
        }
    }
}
