/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.text;

import java.awt.event.ActionEvent;
import java.util.List;

import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JOptionPane;
import javax.swing.JRadioButtonMenuItem;

import jhd.applicationframework.app.Application;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;
import jsesh.ui.editor.workflow.CartoucheEditing;
import jsesh.ui.editor.JMDCEditorWorkflow;

/// Sets the size of the small squares of the hwt enclosures of the selection (or of the
/// enclosure around the cursor), as a percentage of the dimension across the text:
/// `<h2-i-h3>[square=30]`.
///
/// One instance per preset value (0 is the default size of the style), plus a "custom"
/// instance which asks for the value. Meant for a `JRadioButtonMenuItem`: the menu has to
/// call [#refresh()] when it is about to be shown, as the state depends on the cursor.
@SuppressWarnings("serial")
public class SetCartoucheHwtSquareAction extends AbstractCoreViewAction {

    public static final String ID_PREFIX = "text.cartoucheHwtSquare.";
    public static final String CUSTOM_ID = ID_PREFIX + "custom";
    /// The preset sizes (0: default).
    public static final List<Integer> PRESETS = List.of(0, 10, 15, 20, 25, 33, 50);

    /// The id of the action for a preset.
    public static String idFor(int percent) {
        return ID_PREFIX + percent;
    }

    /// All the ids, the custom one last.
    public static List<String> allIds() {
        return java.util.stream.Stream
                .concat(PRESETS.stream().map(SetCartoucheHwtSquareAction::idFor), java.util.stream.Stream.of(CUSTOM_ID))
                .toList();
    }

    /// The size to set, or -1 for the custom action.
    private final int percent;

    public SetCartoucheHwtSquareAction(Application<JSeshView> app, JSeshView view, int percent) {
        super(app, view);
        this.percent = percent;
        BundleHelper.getInstance().configureActionWithID(this, percent < 0 ? CUSTOM_ID : idFor(percent));
        putValue(Action.SELECTED_KEY, false);
        setEnabled(false);
    }

    private JMDCEditorWorkflow workflow() {
        JSeshView view = (JSeshView) getActiveView();
        return view == null ? null : view.getEditor().getWorkflow();
    }

    /// Updates the state of the menu item: disabled if there is no hwt enclosure
    /// concerned; selected if the size is the current one of all of them (the custom
    /// action is selected when the current size is none of the presets).
    public void refresh() {
        JMDCEditorWorkflow workflow = workflow();
        int current = workflow == null ? CartoucheEditing.HWT_SQUARE_NONE : workflow.cartouches().getHwtSquareAtCaret();
        setEnabled(current != CartoucheEditing.HWT_SQUARE_NONE);
        boolean selected = percent < 0 ? current >= 0 && !PRESETS.contains(current) : current == percent;
        putValue(Action.SELECTED_KEY, selected);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        JMDCEditorWorkflow workflow = workflow();
        if (workflow == null) {
            return;
        }
        int size = percent;
        if (percent < 0) {
            int current = Math.max(workflow.cartouches().getHwtSquareAtCaret(), 0);
            String answer = JOptionPane.showInputDialog(getActiveView().getComponent(),
                    BundleHelper.getInstance().getLabel("text.cartoucheHwtSquare.prompt"),
                    current == 0 ? "" : Integer.toString(current));
            if (answer == null) {
                refresh();
                return;
            }
            try {
                size = Integer.parseInt(answer.trim().replace("%", "").trim());
            } catch (NumberFormatException ex) {
                refresh();
                return;
            }
            if (size < 1 || size > 100) {
                refresh();
                return;
            }
        }
        workflow.cartouches().setHwtSquareAtCaret(size);
        refresh();
    }

    /// Refreshes all the actions of the size menu.
    public static void refreshAll(ActionMap map) {
        for (String id : allIds()) {
            if (map.get(id) instanceof SetCartoucheHwtSquareAction a) {
                a.refresh();
            }
        }
    }

    /// Builds the submenu for the size of the squares of hwt enclosures. The state of its items
    /// is refreshed at once, and has to be again by the caller (see [#refreshAll(ActionMap)]) if
    /// the menu stays around.
    public static JMenu buildMenu(ActionMap map) {
        JMenu menu = BundleHelper.getInstance().configure(new JMenu(), "text.cartoucheHwtSquareMenu");
        ButtonGroup group = new ButtonGroup();
        for (String id : allIds()) {
            Action action = map.get(id);
            if (action != null) {
                JRadioButtonMenuItem item = new JRadioButtonMenuItem(action);
                group.add(item);
                menu.add(item);
            }
        }
        refreshAll(map);
        return menu;
    }
}
