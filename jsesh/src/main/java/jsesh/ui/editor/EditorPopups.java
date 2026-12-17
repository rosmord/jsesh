/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor;

import java.awt.Color;
import java.awt.Rectangle;
import java.util.List;

import javax.swing.Action;
import javax.swing.Icon;
import javax.swing.JPopupMenu;
import javax.swing.UIManager;

import jsesh.glyphs.possibilities.Possibility;
import jsesh.io.mdc.MdcTextHelper;
import jsesh.model.HieroglyphicText;
import jsesh.render.layout.insert.InsertionRanker;
import jsesh.sharedvocabulary.InsertionDirection;
import jsesh.ui.editor.actions.text.EditorShadeAction;
import jsesh.ui.editor.workflow.InsertionChoice;
import jsesh.ui.editor.workflow.InsertionEditing;
import jsesh.ui.widgets.shadingMenuBuilder.ShadingMenuBuilder;

/// The popups the editor opens at the cursor: shading, choice of a sign
/// among the possibilities, and choice of the way of inserting a group.
///
/// Obtained from the editor ([JMDCEditor#popups()]).
public final class EditorPopups {

    private final JMDCEditor editor;

    EditorPopups(JMDCEditor editor) {
        this.editor = editor;
    }

    private InsertionEditing insertions() {
        return editor.getWorkflow().insertions();
    }

    /// Opens the menu of the shadings (of quadrat parts), with the commands
    /// which shade or unshade the selection.
    public void showShading() {
        ShadingMenuBuilder menuBuilder = new ShadingMenuBuilder() {
            protected Action buildAction(int shadingCode, String mdcLabel) {
                return new EditorShadeAction(editor, shadingCode,
                        mdcLabel, editor.getIconFactory());
            }
        };
        JPopupMenu shadingPopup = menuBuilder.buildPopup();

        // Create specific actions for this popup ?????
        // (the labels for these one is too long).
        // P.S. Only shade zone seems necessary. Unshade is not as useful.
        shadingPopup.add(editor.getActionMap().get(ActionsID.SHADE_ZONE));
        shadingPopup.add(editor.getActionMap().get(ActionsID.UNSHADE_ZONE));

        Rectangle r = editor.getCursorRectangle();
        shadingPopup.show(editor, (int) r.getCenterX(), (int) r.getCenterY());
    }

    /// Opens a list of the possible signs for the code just typed.
    ///
    /// This is an alternative to cycling through the possibilities with the space
    /// key. If a code has been typed but not yet accepted, it is accepted first,
    /// as the space key would do. Beeps if there is nothing to choose from.
    public void showPossibilities() {
        if (!editor.isEditable() || !editor.isShowing()) {
            return;
        }
        JMDCEditorWorkflow workflow = editor.getWorkflow();
        if (workflow.typing().prepareChoiceOfPossibility()) {
            new ChoicePopup<>(editor, new ChoicePopup.Choices<Possibility>() {
                @Override
                public List<Possibility> items() {
                    return workflow.typing().getPossibilityChoices();
                }

                @Override
                public int selectedIndex() {
                    return workflow.typing().getSelectedPossibilityIndex();
                }

                @Override
                public void select(int index) {
                    workflow.typing().selectPossibility(index);
                }

                @Override
                public String label(Possibility possibility) {
                    return possibility.asMdC();
                }

                @Override
                public Icon icon(Possibility possibility) {
                    try {
                        return editor.getIconFactory().buildImage(possibility.asMdC());
                    } catch (RuntimeException e) {
                        // A glossary entry which can't be drawn is still listed by its code.
                        return null;
                    }
                }
            }).show(editor.getCursorRectangle());
        } else {
            editor.getToolkit().beep();
        }
    }

    /// Groups two items into an insertion (`%insert`), or changes an existing insertion.
    ///
    /// - If the item before the cursor is an insertion (and nothing is selected),
    ///   opens a list of the other ways of inserting, best first;
    /// - otherwise, groups the two selected items, or the two items before the
    ///   cursor, choosing the best way automatically. Using the command again then
    ///   opens the list.
    ///
    /// Beeps if there is nothing to group.
    ///
    /// @see InsertionEditing#group(InsertionRanker)
    public void groupAsInsertion() {
        if (!editor.isEditable()) {
            return;
        }
        InsertionRanker ranker = new InsertionRanker(editor.getRenderContext(), editor.buildTechRenderContext());
        if (insertions().hasInsertionBeforeCaret()) {
            if (editor.isShowing() && insertions().prepareChoice(ranker)) {
                showInsertionChoices();
            } else {
                editor.getToolkit().beep();
            }
        } else if (!insertions().group(ranker)) {
            editor.getToolkit().beep();
        }
    }

    /// Opens the list of the ways of inserting, with the compass beside it.
    ///
    /// The choices must have been prepared in the workflow.
    @SuppressWarnings("unchecked")
    private void showInsertionChoices() {
        InsertionChoices choices = new InsertionChoices();
        Color background = UIManager.getColor("PopupMenu.background");
        ChoicePopup<InsertionChoice>[] popup = new ChoicePopup[1];
        InsertionCompass compass = new InsertionCompass(
                background != null ? background : editor.getBackground(), new InsertionCompass.Listener() {
                    @Override
                    public void directionChosen(InsertionDirection direction) {
                        insertions().selectDirection(direction);
                        popup[0].refresh();
                        choices.updateCompass();
                    }

                    @Override
                    public void enlargementChanged(int deltaDw, int deltaDh) {
                        insertions().changeEnlargement(deltaDw, deltaDh);
                        popup[0].refresh();
                        choices.updateCompass();
                    }
                });
        choices.compass = compass;
        choices.updateCompass();
        popup[0] = new ChoicePopup<>(editor, choices, compass);
        // The keypad layout: 7 8 9 / 4 5 6 / 1 2 3.
        for (int digit = 1; digit <= 9; digit++) {
            InsertionDirection direction = compass.directionAt(2 - (digit - 1) / 3, (digit - 1) % 3);
            Runnable choose = () -> {
                insertions().selectDirection(direction);
                popup[0].refresh();
                choices.updateCompass();
            };
            // On some keyboards (e.g. French), digits are typed with shift.
            popup[0].addKey("typed " + digit, "direction" + digit, choose);
            popup[0].addKey("shift typed " + digit, "shiftDirection" + digit, choose);
            popup[0].addKey("NUMPAD" + digit, "numpadDirection" + digit, choose);
        }
        int step = InsertionCompass.STEP;
        addEnlargementKey(popup[0], choices, "alt RIGHT", step, 0);
        addEnlargementKey(popup[0], choices, "alt LEFT", -step, 0);
        addEnlargementKey(popup[0], choices, "alt UP", 0, step);
        addEnlargementKey(popup[0], choices, "alt DOWN", 0, -step);
        popup[0].show(editor.getCursorRectangle());
    }

    private void addEnlargementKey(ChoicePopup<InsertionChoice> popup, InsertionChoices choices, String key,
            int deltaDw, int deltaDh) {
        popup.addKey(key, "enlarge " + key, () -> {
            InsertionChoice current = insertions().getSelected();
            // As the steppers: no change when the enlargement has no effect.
            if (current == null || (deltaDw != 0 && !current.insert().getDirection().usesDw())
                    || (deltaDh != 0 && !current.insert().getDirection().usesDh())) {
                return;
            }
            insertions().changeEnlargement(deltaDw, deltaDh);
            popup.refresh();
            choices.updateCompass();
        });
    }

    /// The ways of inserting a group, as shown in the popup list.
    private class InsertionChoices implements ChoicePopup.Choices<InsertionChoice> {
        /// The compass beside the list, kept in sync with the selection.
        private InsertionCompass compass;

        void updateCompass() {
            InsertionChoice current = insertions().getSelected();
            if (compass != null && current != null) {
                compass.update(current.insert().getDirection(), insertions()::getChoice,
                        insertions().getDw(), insertions().getDh());
            }
        }

        @Override
        public List<InsertionChoice> items() {
            return insertions().getChoices();
        }

        @Override
        public int selectedIndex() {
            return insertions().getSelectedIndex();
        }

        @Override
        public void select(int index) {
            insertions().select(index);
            updateCompass();
        }

        @Override
        public void cancel(int originalIndex) {
            insertions().cancelChoice();
        }

        @Override
        public String label(InsertionChoice choice) {
            return choice.insert().getDirection().getCode() + " " + Math.round(choice.scale() * 100) + "%";
        }

        @Override
        public Icon icon(InsertionChoice choice) {
            HieroglyphicText text = new HieroglyphicText();
            text.addTopItem(choice.insert().deepCopy().buildTopItem());
            try {
                return editor.getIconFactory().buildImage(MdcTextHelper.toMdc(text));
            } catch (RuntimeException e) {
                return null;
            }
        }

        @Override
        public boolean isDimmed(InsertionChoice choice) {
            return !choice.fits();
        }
    }
}
