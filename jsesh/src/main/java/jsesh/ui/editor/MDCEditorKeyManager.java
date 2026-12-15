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
* Created on 1 oct. 2004 by rosmord
*/
package jsesh.ui.editor;

import java.awt.datatransfer.DataFlavor;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Map.Entry;

import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.ImageIcon;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

import jsesh.ui.clipboard.JSeshPasteFlavors;
import jsesh.sharedvocabulary.LineAlignment;
import jsesh.ui.editor.actions.AppDefaultFactory;
import jsesh.ui.editor.actions.text.SetTabAlignmentAction;
import jsesh.ui.editor.actions.edit.CopyAction;
import jsesh.ui.editor.actions.edit.CopyAsAction;
import jsesh.ui.editor.actions.edit.CopyAsUnicodeAction;
import jsesh.ui.editor.actions.edit.CopyAsUnicodeWithFormatControls;
import jsesh.ui.editor.actions.edit.CutAction;
import jsesh.ui.editor.actions.edit.ExpandSelectionAction;
import jsesh.ui.editor.actions.edit.PasteAction;
import jsesh.ui.editor.actions.edit.RedoAction;
import jsesh.ui.editor.actions.edit.SetModeAction;
import jsesh.ui.editor.actions.edit.UndoAction;
import jsesh.ui.editor.actions.group.CenterGroupAction;
import jsesh.ui.editor.actions.move.GoDownAction;
import jsesh.ui.editor.actions.move.GoLeftAction;
import jsesh.ui.editor.actions.move.MoveByWordAction;
import jsesh.ui.editor.actions.move.ToggleInnerCursorAction;
import jsesh.ui.editor.actions.move.GoRightAction;
import jsesh.ui.editor.actions.move.GoUpAction;
import jsesh.ui.editor.actions.sign.EditorSignRotationAction;
import jsesh.ui.editor.actions.sign.EditorSignSizeAction;
import jsesh.ui.editor.actions.text.AddPhilologicalMarkupAction;
import jsesh.ui.editor.actions.text.ChoosePossibilityAction;
import jsesh.ui.editor.actions.text.GroupAsInsertionAction;
import jsesh.ui.editor.actions.text.EditorCartoucheAction;
import jsesh.ui.editor.actions.text.EditorShadeAction;
import jsesh.ui.editor.actions.text.EditorSignShadeAction;
import jsesh.ui.editor.actions.text.InsertElementIconAction;
import jsesh.ui.editor.actions.view.SelectOrientationAction;
import jsesh.ui.editor.actions.view.SelectTextDirectionAction;
import jsesh.ui.editor.actionsUtils.DelegatingAction;
import jsesh.ui.editor.actionsUtils.Enabler;
import jsesh.model.constants.SymbolCodes;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.render.draw.MDCIconFactory;

import org.qenherkhopeshef.guiFramework.AppDefaults;
import org.qenherkhopeshef.guiFramework.BundledActionFiller;
import org.qenherkhopeshef.utils.PlatformDetection;

/**
 * Manages input for an MDC Editor.
 *
 * TODO : make two classes, simpler and more readable.
 * @author rosmord
 */
class MDCEditorKeyManager {
    
    private MDCIconFactory mdcIconFactory;
    
    public MDCEditorKeyManager(MDCIconFactory mdcIconFactory) {
        this.mdcIconFactory = mdcIconFactory;
    }

    public void addActionsTo(JMDCEditor jmdcEditor) {
        new ActionMapper().mapEditor(jmdcEditor);
        jmdcEditor.addKeyListener(new MDCEditorKeyAdapter());
    }

    private static class MDCEditorKeyAdapter extends KeyAdapter {

        /*
         * Control direct key typing (not shortcuts).
         * 
         * @see java.awt.event.KeyAdapter#keyTyped(java.awt.event.KeyEvent)
         */
        public void keyTyped(KeyEvent e) {
            // On the mac, the "Alt" key is used to generate a number of characters
            // (e.g. square []).
            // On other architectures, it is used as a shortcut for menus. So we
            // behave differently.

            if (PlatformDetection.getPlatform() == PlatformDetection.MACOSX) {
                if (e.isActionKey() || e.isControlDown() || e.isMetaDown()) {
                    return;
                }
            } else if (e.isActionKey() || e.isControlDown() || e.isMetaDown()
                    || e.isAltDown()) {
                return;
            }

            // Codes handled by actions.
            if (e.getKeyChar() == '\n') {
                return;
            }
            if (e.getSource() instanceof JMDCEditor) {
                JMDCEditor editor = (JMDCEditor) e.getSource();
                if (!editor.isEditable()) {
                    return;
                }
                if (editor.getWorkflow().getMode() == InputMode.HIEROGLYPHS && e.getKeyChar() == '#') {
                    editor.showShadingPopup();
                    return;
                }
                // Shift+Space: choose among the possible signs, instead of
                // cycling through them with the plain space key.
                if (editor.getWorkflow().getMode() == InputMode.HIEROGLYPHS && e.getKeyChar() == ' '
                        && e.isShiftDown()) {
                    editor.showPossibilitiesPopup();
                    return;
                }
                editor.getWorkflow().keyTyped(e.getKeyChar());
            }
        }
    }

    /**
     * Build action and input map.
     */
    private  class ActionMapper {


        private ActionMap actionMap;

        private InputMap inputMap;

        private JMDCEditor editor;

        private AppDefaults appDefaults;

        

        /**
         * @param mdcIconFactory
         */
        public ActionMapper() {
        }

        void mapEditor(JMDCEditor editor) {
            this.editor = editor;
            appDefaults = AppDefaultFactory.getAppDefaults();
            inputMap = new InputMap();
            actionMap = new ActionMap();
            addInputs();
            addActions();
            control(editor);
        }

        private void addActions() {
            // For actions which modify their edited object...
            Enabler editorEnabler = editor::isEditable;

            // MOVE
            addAction(ActionsID.GO_RIGHT, new GoRightAction(editor));
            addAction(ActionsID.GO_LEFT, new GoLeftAction(editor));
            addAction(ActionsID.GO_DOWN, new GoDownAction(editor));
            addAction(ActionsID.GO_UP, new GoUpAction(editor));
            addAction(ActionsID.TOGGLE_INNER_CURSOR, new ToggleInnerCursorAction(editor));
            addDelegateAction(ActionsID.DELETE_FORWARD, editor, "doDelete", editorEnabler);
            addAction(ActionsID.GO_WORD_LEFT, new MoveByWordAction(editor, true, false));
            addAction(ActionsID.GO_WORD_RIGHT, new MoveByWordAction(editor, false, false));
            addAction(ActionsID.EXPAND_SELECTION_WORD_LEFT, new MoveByWordAction(editor, true, true));
            addAction(ActionsID.EXPAND_SELECTION_WORD_RIGHT, new MoveByWordAction(editor, false, true));
            // COPY/PASTE
            addAction(ActionsID.COPY, new CopyAction(editor));
            addAction(ActionsID.CUT, new CutAction(editor));
            addAction(ActionsID.PASTE, new PasteAction(editor));

            addAction(ActionsID.COPY_AS_PDF, new CopyAsAction(editor,
                    JSeshPasteFlavors.PDFFlavor));
            addAction(ActionsID.COPY_AS_RTF, new CopyAsAction(editor,
                    JSeshPasteFlavors.RTFFlavor));
            addAction(ActionsID.COPY_AS_BITMAP, new CopyAsAction(editor,
                    DataFlavor.imageFlavor));
            addAction(ActionsID.COPY_AS_MDC, new CopyAsAction(editor,
                    DataFlavor.stringFlavor));
            addAction(ActionsID.COPY_AS_HTML, new CopyAsAction(editor,
                    JSeshPasteFlavors.HTMLFlavor));
            addAction(ActionsID.COPY_AS_UNICODE, new CopyAsUnicodeAction(editor));
            addAction(ActionsID.COPY_AS_UNICODE_WITH_FORMAT_CONTROLS,
                    new CopyAsUnicodeWithFormatControls(editor));

            // DELEGATE ACTIONS...
            addDelegateAction(ActionsID.BEGINNING_OF_LINE, editor,
                    "cursorToBeginningOfLine", null);
            addDelegateAction(ActionsID.END_OF_LINE, editor,
                    "cursorToEndOfLine", null);

            // actions which modify the text content need to work on editable
            // objects.
            addDelegateAction(ActionsID.NEW_LINE, editor, "insertNewLine",
                    editorEnabler);

            addDelegateAction(ActionsID.NEW_PAGE, editor, "insertPageBreak",
                    editorEnabler);

            addDelegateAction(ActionsID.SELECT_ALL, editor, "selectAll", null);

            addDelegateAction(ActionsID.CLEAR_SELECTION, editor,
                    "clearSelection", null);

            addDelegateAction(ActionsID.GROUP_HORIZONTAL, editor,
                    "groupHorizontally", editorEnabler);

            addDelegateAction(ActionsID.GROUP_VERTICAL, editor,
                    "groupVertically", editorEnabler);

            addDelegateAction(ActionsID.LIGATURE_ELEMENTS, editor,
                    "ligatureElements", editorEnabler);

            addDelegateAction(ActionsID.LIGATURE_GLYPH_WITH_GROUP, editor,
                    "ligatureHieroglyphWithGroup", editorEnabler);

            addDelegateAction(ActionsID.LIGATURE_GROUP_WITH_GLYPH, editor,
                    "ligatureGroupWithHieroglyph", editorEnabler);

            addDelegateAction(ActionsID.EXPLODE_GROUP, editor,
                    "explodeGroup", editorEnabler);

            addAction(CenterGroupAction.ID, new CenterGroupAction(editor));

            addAction(ActionsID.CHOOSE_POSSIBILITY, new ChoosePossibilityAction(editor));
            addAction(ActionsID.GROUP_AS_INSERTION, new GroupAsInsertionAction(editor));
            addDelegateAction(ActionsID.GROUP_AS_STACK, editor, "groupAsStack", editorEnabler);
            addDelegateAction(ActionsID.INSERT_ZONE, editor, "addZone", editorEnabler);
            addDelegateAction(ActionsID.UNWRAP_ZONE, editor, "unwrapZone", editorEnabler);
            addDelegateAction(ActionsID.SELECT_CURRENT_ZONE, editor, "selectCurrentZone", editorEnabler);
            addDelegateAction(ActionsID.MOVE_TO_PARENT_ZONE, editor, "moveToParentZone", editorEnabler);
            addDelegateAction(ActionsID.INSERT_TAB, editor, "insertTab", editorEnabler);
            addDelegateAction(ActionsID.TAB_TO_NEXT_STOP, editor, "moveTabToNextStop", editorEnabler);
            addDelegateAction(ActionsID.TAB_TO_PREVIOUS_STOP, editor, "moveTabToPreviousStop", editorEnabler);
            addAction(ActionsID.TAB_ALIGN_START, new SetTabAlignmentAction(editor, LineAlignment.START));
            addAction(ActionsID.TAB_ALIGN_CENTER, new SetTabAlignmentAction(editor, LineAlignment.CENTER));
            addAction(ActionsID.TAB_ALIGN_END, new SetTabAlignmentAction(editor, LineAlignment.END));
            addAction(ActionsID.TAB_ALIGN_JUSTIFY, new SetTabAlignmentAction(editor, LineAlignment.JUSTIFY));
            addDelegateAction(ActionsID.INSERT_SPACE, editor, "insertSpace", editorEnabler);
            addDelegateAction(ActionsID.INSERT_HALF_SPACE, editor, "insertHalfSpace", editorEnabler);

            addInsertAction(ActionsID.INSERT_BLACK_POINT, editor, SymbolCodes.BLACKPOINT, editorEnabler);
            addInsertAction(ActionsID.INSERT_RED_POINT, editor, SymbolCodes.REDPOINT, editorEnabler);

            addDelegateAction(ActionsID.SHADE_ZONE, editor, "shadeZone", editorEnabler);
            addDelegateAction(ActionsID.UNSHADE_ZONE, editor, "unshadeZone", editorEnabler);
            addDelegateAction(ActionsID.RED_ZONE, editor, "paintZoneInRed", editorEnabler);
            addDelegateAction(ActionsID.BLACK_ZONE, editor, "paintZoneInBlack", editorEnabler);

            addAction(ActionsID.EXPAND_SELECTION_LEFT,
                    new ExpandSelectionAction(editor, -1));
            addAction(ActionsID.EXPAND_SELECTION_RIGHT,
                    new ExpandSelectionAction(editor, 1));
            addAction(ActionsID.EXPAND_SELECTION_UP, new ExpandSelectionAction(
                    editor, -2));
            addAction(ActionsID.EXPAND_SELECTION_DOWN,
                    new ExpandSelectionAction(editor, 2));
            addAction(ActionsID.SELECT_HORIZONTAL_ORIENTATION,
                    new SelectOrientationAction(editor,
                            TextOrientation.HORIZONTAL));
            addAction(ActionsID.SELECT_VERTICAL_ORIENTATION,
                    new SelectOrientationAction(editor,
                            TextOrientation.VERTICAL));
            addAction(ActionsID.SELECT_L2R_DIRECTION,
                    new SelectTextDirectionAction(editor,
                            TextDirection.LEFT_TO_RIGHT));
            addAction(ActionsID.SELECT_R2L_DIRECTION,
                    new SelectTextDirectionAction(editor,
                            TextDirection.RIGHT_TO_LEFT));
            addAction(ActionsID.UNDO, new UndoAction(editor));
            addAction(ActionsID.REDO, new RedoAction(editor));
            // editing modes...
            addEditingModeAction(ActionsID.SET_MODE_LATIN, InputMode.LATIN);
            addEditingModeAction(ActionsID.SET_MODE_HIEROGLYPHS, InputMode.HIEROGLYPHS);
            addEditingModeAction(ActionsID.SET_MODE_ITALIC, InputMode.ITALIC);
            addEditingModeAction(ActionsID.SET_MODE_BOLD, InputMode.BOLD);
            addEditingModeAction(ActionsID.SET_MODE_LINENUMBER, InputMode.LINE_NUMBER);
            addEditingModeAction(ActionsID.SET_MODE_TRANSLIT, InputMode.TRANSLITERATION);
            addEditingModeAction(ActionsID.SET_MODE_UPPERCASE_TRANSLIT, InputMode.UPPERCASE_TRANSLITERATION);

            // Quadrat Shading
            for (Entry<String, Action> e : EditorShadeAction.generateActionMap(editor, mdcIconFactory).entrySet()) {
                actionMap.put(e.getKey(), e.getValue());
            }
            // Cartouches
            for (Entry<String, Action> e : EditorCartoucheAction.generateActionMap(editor, mdcIconFactory).entrySet()) {
                actionMap.put(e.getKey(), e.getValue());
            }
            // Philological markup
            for (Entry<String, Action> e : AddPhilologicalMarkupAction.generateActionMap(editor, appDefaults, mdcIconFactory)
                    .entrySet()) {
                actionMap.put(e.getKey(), e.getValue());
            }

            // Sign-oriented actions
            addDelegateAction(ActionsID.REVERSE_SIGN, editor, "reverseSign", editorEnabler);
            addDelegateAction(ActionsID.TOGGLE_SIGN_IS_RED, editor, "toggleRedSign", editorEnabler);
            addDelegateAction(ActionsID.TOGGLE_SIGN_IS_WIDE, editor, "toggleWideSign", editorEnabler);
            addDelegateAction(ActionsID.TOGGLE_DETERMINATIVE_SIGN, editor, "toggleDeterminativeSign", editorEnabler);
            addDelegateAction(ActionsID.TOGGLE_IGNORED_SIGN, editor, "toggleIgnoredSign", editorEnabler);
            addDelegateAction(ActionsID.TOGGLE_GRAMMAR, editor, "toggleGrammar", editorEnabler);

            addDelegateAction(ActionsID.SIGN_IS_SENTENCE_END, editor, "setSignIsAtSentenceEnd", editorEnabler);
            addDelegateAction(ActionsID.SIGN_IS_WORD_END, editor, "setSignIsAtWordEnd", editorEnabler);
            addDelegateAction(ActionsID.SIGN_IS_INSIDE_WORD, editor, "setSignIsInsideWord", editorEnabler);

            for (Entry<String, Action> e : EditorSignSizeAction.generateActionMap(editor).entrySet()) {
                actionMap.put(e.getKey(), e.getValue());
            }
            for (Entry<String, Action> e : EditorSignRotationAction.generateActionMap(editor, mdcIconFactory).entrySet()) {
                actionMap.put(e.getKey(), e.getValue());
            }
            // Sign Shading
            for (Entry<String, Action> e : EditorSignShadeAction.generateActionMap(editor, mdcIconFactory).entrySet()) {
                actionMap.put(e.getKey(), e.getValue());
            }
        }

        /**
         * Bind keystrokes to actions
         */
        private void addInputs() {
        }

        private void control(JMDCEditor editor) {
            editor.setActionMap(actionMap);
            editor.setInputMap(JComponent.WHEN_FOCUSED, inputMap);
            // editor.setInputMap(JComponent.WHEN_FOCUSED, new InputMap());
        }

        public ActionMap getActionMap() {
            return actionMap;
        }

        public InputMap getInputMap() {
            return inputMap;
        }

        /**
         * Add an action linked to a method of JMDCEditor.
         *
         * @param ID          the ID used to identify the action in both map and
         *                    property
         *                    files.
         * @param editor      the editor which will receive the action.
         * @param methodName  the method of the action (called on the editor's
         *                    workflow).
         * @param appDefaults the application default for action properties
         *                    (shortcut, names, icons...)
         * @param enabler     an optional enabler (may be null).
         */
        private void addDelegateAction(String ID, JMDCEditor editor,
                String methodName, Enabler enabler) {
            addAction(ID,
                    new DelegatingAction(editor.getWorkflow(), methodName));
        }

        /**
         * Add a action for inserting a given element.
         *
         * @param id
         * @param editor
         * @param symbolCode    see {@link SymbolCodes}
         * @param editorEnabler
         */
        private void addInsertAction(String id,
                JMDCEditor editor, int symbolCode,
                Enabler editorEnabler) {
            Action action = new InsertElementIconAction(editor, symbolCode);
            addAction(id, action);
        }

        private void addEditingModeAction(String actionID, InputMode mode) {
            SetModeAction action = new SetModeAction(editor, mode);
            addAction(actionID, action);
        }

        /**
         * Add and configure an action, knowing its unique string ID, and the action
         * itself.
         * 
         * Post-condition: all action properties (such as label, accelerator keys, etc.)
         * will be set.
         * 
         * @param actionID
         * @param action
         */
        private void addAction(String actionID, Action action) {
            actionMap.put(actionID, action);
            BundledActionFiller.initActionProperties(action, actionID,
                    appDefaults);
            getActionMap().put(actionID, action);
            // Bind the action keystrokes according to the action properties.
            Object accelerator = action.getValue(Action.ACCELERATOR_KEY);
            if (accelerator != null) {
                getInputMap().put((KeyStroke) accelerator, actionID);
            }
            // Bind the Icon according to the IconMdC property
            String iconMdcCode = appDefaults.getString(actionID + "." + "IconMdC");
            if (iconMdcCode != null) {
                ImageIcon icon = mdcIconFactory.buildImage((String) iconMdcCode);
                action.putValue(Action.SMALL_ICON, icon);
            }
        }

    }

}
