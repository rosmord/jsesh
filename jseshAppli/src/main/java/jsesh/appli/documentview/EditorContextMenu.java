/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.documentview;

import java.util.ArrayList;
import java.util.List;

import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComponent;
import javax.swing.JMenu;
import javax.swing.JPopupMenu;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.action.edit.CopyAction;
import jhd.applicationframework.app.action.edit.CutAction;
import jhd.applicationframework.app.action.edit.PasteAction;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.actions.text.EditGroupAction;
import jsesh.appli.actions.text.EditMarginNoteAction;
import jsesh.appli.actions.text.EditPictureAction;
import jsesh.appli.actions.text.EditZoneAction;
import jsesh.appli.actions.text.ReplacePictureAction;
import jsesh.appli.actions.text.ToggleCartoucheFillAction;
import jsesh.appli.actions.text.SetCartoucheHwtSquareAction;
import jsesh.appli.actions.text.ToggleCartoucheKernAction;
import jsesh.ui.editor.workflow.CartoucheEditing;
import jsesh.ui.editor.ActionsID;
import jsesh.ui.editor.ContextMenuProvider;
import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.editor.JMDCEditorWorkflow;
import jsesh.ui.editor.workflow.CartoucheFlagState;
import jsesh.ui.editor.actions.sign.EditorSignRotationAction;
import jsesh.ui.editor.actions.sign.EditorSignSizeAction;

/// The context menu of the document editor (right-click, Ctrl-click on a Mac,
/// Shift-F10 or the context menu key).
///
/// Its entries depend on what the commands would act on (the selection, or
/// the item before the cursor):
///
/// - on a sign: Size ▸, Rotation ▸, Reverse Sign, Choose Sign from List…;
/// - on a group: Paint in Red, Group Horizontally / Vertically (with a
///   selection), Explode, Edit Group…;
/// - on a picture: Edit Picture…, Replace SVG…;
/// - in a cartouche (or circular enclosure): Fill the Tab Cell, Fit Signs into
///   the Loops (check boxes);
/// - in a zone: Edit Zone Settings…, Select Zone, Unwrap Zone;
/// - always: Cut, Copy, Copy as ▸, Paste.
///
/// All of them are actions of the view's action map, those of the menu bar
/// when they are in it: nothing is only here (*Replace SVG* is also in the
/// *Pictures* tab of the *Document Resources* window).
public final class EditorContextMenu implements ContextMenuProvider {

    private final Application<JSeshView> app;
    private final JSeshView view;

    public EditorContextMenu(Application<JSeshView> app, JSeshView view) {
        this.app = app;
        this.view = view;
    }

    @Override
    public JPopupMenu createContextMenu(JMDCEditor editor) {
        ActionMap map = app.getActionMap(view);
        BundleHelper bundle = BundleHelper.getInstance();
        JMDCEditorWorkflow workflow = editor.getWorkflow();
        boolean selection = editor.hasSelection();
        boolean sign = workflow.signs().hasSignAtCaret();

        List<List<JComponent>> sections = new ArrayList<>();

        if (sign) {
            List<JComponent> signSection = new ArrayList<>();
            signSection.add(submenu(bundle.configure(new JMenu(), "sign.size"), map,
                    List.of(EditorSignSizeAction.actionNames)));
            signSection.add(submenu(bundle.configure(new JMenu(), "sign.rotate"), map,
                    EditorSignRotationAction.getActionNames()));
            add(signSection, map, ActionsID.REVERSE_SIGN);
            if (!selection) {
                add(signSection, map, ActionsID.CHOOSE_POSSIBILITY);
            }
            sections.add(signSection);

            List<JComponent> groupSection = new ArrayList<>();
            add(groupSection, map, ActionsID.RED_ZONE);
            if (selection) {
                add(groupSection, map, ActionsID.GROUP_HORIZONTAL);
                add(groupSection, map, ActionsID.GROUP_VERTICAL);
            }
            add(groupSection, map, ActionsID.EXPLODE_GROUP);
            add(groupSection, map, EditGroupAction.ID);
            sections.add(groupSection);
        }

        if (workflow.pictures().getParametersAtCaret().isPresent()) {
            List<JComponent> pictureSection = new ArrayList<>();
            add(pictureSection, map, EditPictureAction.ID);
            add(pictureSection, map, ReplacePictureAction.ID);
            sections.add(pictureSection);
        }

        if (workflow.cartouches().getFillAtCaret() != CartoucheFlagState.NONE) {
            List<JComponent> cartoucheSection = new ArrayList<>();
            addCheck(cartoucheSection, map, ToggleCartoucheFillAction.ID);
            addCheck(cartoucheSection, map, ToggleCartoucheKernAction.ID);
            if (workflow.cartouches().getHwtSquareAtCaret() != CartoucheEditing.HWT_SQUARE_NONE) {
                cartoucheSection.add(SetCartoucheHwtSquareAction.buildMenu(map));
            }
            sections.add(cartoucheSection);
        }

        if (workflow.zones().getCurrent().isPresent()) {
            List<JComponent> zoneSection = new ArrayList<>();
            add(zoneSection, map, EditZoneAction.ID);
            add(zoneSection, map, ActionsID.SELECT_CURRENT_ZONE);
            add(zoneSection, map, ActionsID.UNWRAP_ZONE);
            sections.add(zoneSection);
        }

        if (workflow.zones().getMarginNoteParametersAtCaret().isPresent()) {
            List<JComponent> noteSection = new ArrayList<>();
            add(noteSection, map, EditMarginNoteAction.ID);
            sections.add(noteSection);
        }

        List<JComponent> clipboard = new ArrayList<>();
        add(clipboard, map, CutAction.ID);
        add(clipboard, map, CopyAction.ID);
        clipboard.add(submenu(bundle.configure(new JMenu(), "edit.copyAs"), map,
                List.of(ActionsID.COPY_AS_PDF, ActionsID.COPY_AS_RTF, ActionsID.COPY_AS_BITMAP,
                        ActionsID.COPY_AS_HTML,
                        ActionsID.COPY_AS_MDC, ActionsID.COPY_AS_SIMPLE_MDC, ActionsID.COPY_AS_UNICODE,
                        ActionsID.COPY_AS_UNICODE_WITH_FORMAT_CONTROLS)));
        add(clipboard, map, PasteAction.ID);
        sections.add(clipboard);

        JPopupMenu menu = new JPopupMenu();
        for (List<JComponent> section : sections) {
            section.removeIf(c -> c instanceof JMenu m && m.getItemCount() == 0);
            if (section.isEmpty()) {
                continue;
            }
            if (menu.getComponentCount() > 0) {
                menu.addSeparator();
            }
            section.forEach(menu::add);
        }
        return menu;
    }

    private static void add(List<JComponent> section, ActionMap map, String id) {
        Action action = map.get(id);
        if (action != null) {
            section.add(new javax.swing.JMenuItem(action));
        }
    }

    /// Adds a check box item for a cartouche toggle. The menu is built anew each
    /// time it is shown, so the state is refreshed here, not by a menu listener.
    private static void addCheck(List<JComponent> section, ActionMap map, String id) {
        Action action = map.get(id);
        if (action == null) {
            return;
        }
        if (action instanceof ToggleCartoucheFillAction fill) {
            fill.refresh();
        } else if (action instanceof ToggleCartoucheKernAction kern) {
            kern.refresh();
        }
        section.add(new JCheckBoxMenuItem(action));
    }

    private static JMenu submenu(JMenu menu, ActionMap map, List<String> ids) {
        for (String id : ids) {
            Action action = map.get(id);
            if (action != null) {
                menu.add(action);
            }
        }
        return menu;
    }
}
