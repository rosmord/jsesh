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
package jsesh.appli;

import java.awt.GridLayout;
import java.awt.event.KeyEvent;
import java.util.List;

import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.DefaultMenuBuilder;
import jhd.applicationframework.app.action.edit.CopyAction;
import jhd.applicationframework.app.action.edit.CutAction;
import jhd.applicationframework.app.action.edit.DeleteAction;
import jhd.applicationframework.app.action.edit.DuplicateAction;
import jhd.applicationframework.app.action.edit.PasteAction;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.actions.JSeshApplicationActionsID;
import jsesh.appli.actions.edit.AddToGlossaryAction;
import jsesh.appli.actions.edit.FindCommandAction;
import jsesh.appli.actions.edit.FindInFolderAction;
import jsesh.appli.actions.edit.InsertNextLineNumberAction;
import jsesh.appli.actions.edit.InsertShortTextAction;
import jsesh.appli.actions.edit.ReplaceSignAction;
import jsesh.appli.actions.edit.SelectCopyPasteConfigurationAction;
import jsesh.appli.actions.file.DocumentResourcesAction;
import jsesh.appli.actions.file.DocumentSettingsAction;
import jsesh.appli.actions.file.ExportAgainAction;
import jsesh.appli.actions.file.ExportDialogAction;
import jsesh.appli.actions.file.ExportTextLibraryAction;
import jsesh.appli.actions.file.ImportNewSignAction;
import jsesh.appli.actions.file.ImportPDFAction;
import jsesh.appli.actions.file.ImportRTFAction;
import jsesh.appli.actions.file.NewFromTemplateAction;
import jsesh.appli.actions.file.QuickPDFExportAction;
import jsesh.appli.actions.file.TextLibraryAction;
import jsesh.appli.actions.help.JSeshHelpAction;
import jsesh.appli.actions.help.JSeshTutorialsAction;
import jsesh.appli.actions.help.MenuChangesAction;
import jsesh.appli.actions.text.EditGroupAction;
import jsesh.appli.actions.text.EditMarginNoteAction;
import jsesh.appli.actions.text.EditPictureAction;
import jsesh.appli.actions.text.EditZoneAction;
import jsesh.appli.actions.text.InsertMarginNoteAction;
import jsesh.appli.actions.text.InsertPictureAction;
import jsesh.appli.actions.text.InsertRunningAnnotationAction;
import jsesh.appli.actions.text.InsertZoneWithOptionsAction;
import jsesh.appli.actions.text.ToggleCartoucheFillAction;
import jsesh.appli.actions.text.SetCartoucheHwtSquareAction;
import jsesh.appli.actions.text.ToggleCartoucheKernAction;
import jsesh.appli.actions.view.ToggleKerningMarksAction;
import jsesh.appli.actions.view.ToggleLineBreakMarksAction;
import jsesh.appli.actions.view.TogglePageLimitsAction;
import jsesh.appli.actions.view.ToggleTabsAction;
import jsesh.appli.actions.view.ToggleFreeZoneToolbarAction;
import jsesh.appli.actions.view.ToggleToolbarAction;
import jsesh.appli.actions.view.ToggleWrapLinesAction;
import jsesh.appli.actions.view.ToggleZoneLimitsAction;
import jsesh.appli.actions.view.ZoomAction;
import jsesh.appli.actions.windows.ToggleGlossaryEditorAction;
import jsesh.appli.actions.windows.ToggleGlyphPaletteAction;
import jsesh.appli.constants.AdditionalSymbols;
import jsesh.appli.documentview.JSeshView;
import jsesh.ui.editor.ActionsID;
import jsesh.ui.editor.actions.group.CenterGroupAction;
import jsesh.ui.editor.actions.sign.EditorSignRotationAction;
import jsesh.ui.editor.actions.sign.EditorSignSizeAction;
import jsesh.ui.editor.actions.text.AddPhilologicalMarkupAction;
import jsesh.ui.editor.actions.text.EditorCartoucheAction;
import jsesh.ui.editor.actions.text.EditorShadeAction;
import jsesh.ui.editor.actions.text.EditorSignShadeAction;

/// Builds the menus of JSesh's document windows.
///
/// The menu bar is File, Edit, View, Insert, Format, Group, Window, Help (the
/// framework puts File, Edit and View first, and Window and Help last). The
/// organisation follows `00_Documents/documentation/ui-design.md`:
///
/// - **Insert**: what creates a new element (spaces, marks, tabs, cartouches,
///   zones, pictures, lone philological markers...), plus the input modes. Free
///   zones are made by the *Free placement* box of the zone dialog;
/// - **Format**: what changes the look of the selection (size, rotation,
///   colour, shading, philological markup around the selection, sign flags);
/// - **Group**: the structure of quadrats and zones, and the settings of a
///   group, a zone or a picture.
///
/// In File, the formats of export, the settings of the document and its
/// resources are each one entry, which opens a dialog: *Export…*, *Document
/// Settings…*, *Document Resources…*.
///
/// View has the zoom, the toolbar, then what
/// is shown of the text (*Show Marks ▸*, wrapping, the inner cursor).
///
/// Menus have at most one level of submenus, except the cartouche variants
/// and the lone philological markers.
public class JSeshMenuBuilder extends DefaultMenuBuilder<JSeshView> {

        @Override
        public void addOtherMenus(List<JMenu> menus, Application<JSeshView> app, JSeshView v) {
                if (v != null) {
                        menus.add(createInsertMenu(app, v));
                        menus.add(createFormatMenu(app, v));
                        menus.add(createGroupMenu(app, v));
                }
        }

        /// The standard "View" menu of the framework (placed after the Edit menu).
        @Override
        public void addOtherViewItems(JMenu m, Application<JSeshView> app, JSeshView v) {
                if (v instanceof JSeshView view) {
                        ActionMap map = app.getActionMap(view);
                        // Zoom.
                        addToMenu(m, app, view, ZoomAction.ZOOM_IN_ID);
                        addToMenu(m, app, view, ZoomAction.ZOOM_OUT_ID);
                        addToMenu(m, app, view, ZoomAction.ACTUAL_SIZE_ID);
                        m.addSeparator();
                        // The parts of the window.
                        Action toolBar = map.get(ToggleToolbarAction.ID);
                        if (toolBar != null) {
                                m.add(new JCheckBoxMenuItem(toolBar));
                        }
                        Action freeZoneToolBar = map.get(ToggleFreeZoneToolbarAction.ID);
                        if (freeZoneToolBar != null) {
                                m.add(new JCheckBoxMenuItem(freeZoneToolBar));
                        }
                        m.addSeparator();
                        // What is shown of the text.
                        JMenu marks = BundleHelper.getInstance().configure(new JMenu(), "view.marksMenu");
                        marks.add(new JCheckBoxMenuItem(new ToggleKerningMarksAction(app, view)));
                        marks.add(new JCheckBoxMenuItem(new ToggleLineBreakMarksAction(app, view)));
                        marks.add(new JCheckBoxMenuItem(new ToggleZoneLimitsAction(app, view)));
                        marks.add(new JCheckBoxMenuItem(new ToggleTabsAction(app, view)));
                        marks.add(new JCheckBoxMenuItem(new TogglePageLimitsAction(app, view)));
                        m.add(marks);
                        m.add(new JCheckBoxMenuItem(new ToggleWrapLinesAction(app, view)));
                        Action innerCursor = app.getActionMap(view).get(ActionsID.TOGGLE_INNER_CURSOR);
                        if (innerCursor != null) {
                                m.addSeparator();
                                m.add(new JCheckBoxMenuItem(innerCursor));
                        }
                }
        }

        /// The Insert menu: input modes, then everything which creates a new
        /// element in the text.
        private JMenu createInsertMenu(Application<JSeshView> app, JSeshView view) {
                JMenu insertMenu = new JMenu();
                ActionMap map = app.getActionMap(view);

                BundleHelper.getInstance().configure(insertMenu, "insert");
                insertMenu.add(buildInputModeMenu(app, view));
                addToMenu(insertMenu, app, view, ActionsID.CHOOSE_POSSIBILITY);
                insertMenu.addSeparator();

                addToMenu(insertMenu, app, view, ActionsID.INSERT_SPACE);
                addToMenu(insertMenu, app, view, ActionsID.INSERT_HALF_SPACE);
                addToMenu(insertMenu, app, view, ActionsID.NEW_PAGE);
                addToMenu(insertMenu, app, view, ActionsID.INSERT_RED_POINT);
                addToMenu(insertMenu, app, view, ActionsID.INSERT_BLACK_POINT);

                JMenu shadingSymbolsMenu = BundleHelper.getInstance().configure(new JMenu(),
                                "text.shadingSymbols");
                addToMenu(shadingSymbolsMenu, app, view, JSeshApplicationActionsID.INSERT_FULL_SHADING);
                addToMenu(shadingSymbolsMenu, app, view, JSeshApplicationActionsID.INSERT_HORIZONTAL_SHADING);
                addToMenu(shadingSymbolsMenu, app, view, JSeshApplicationActionsID.INSERT_VERTICAL_SHADING);
                addToMenu(shadingSymbolsMenu, app, view, JSeshApplicationActionsID.INSERT_QUARTER_SHADING);
                insertMenu.add(shadingSymbolsMenu);

                JMenu kerningMenu = BundleHelper.getInstance().configure(new JMenu(), "insert.kerningMenu");
                addToMenu(kerningMenu, app, view, JSeshApplicationActionsID.INSERT_HORIZONTAL_KERNING);
                addToMenu(kerningMenu, app, view, JSeshApplicationActionsID.INSERT_VERTICAL_KERNING);
                insertMenu.add(kerningMenu);

                insertMenu.add(buildTabMenu(app, view));
                insertMenu.addSeparator();

                insertMenu.add(buildCartoucheMenu(app, view));
                addToMenu(insertMenu, app, view, InsertZoneWithOptionsAction.ID);
                addToMenu(insertMenu, app, view, InsertMarginNoteAction.ID);
                addToMenu(insertMenu, app, view, InsertPictureAction.ID);
                insertMenu.add(buildPhilologicalMarkersMenu(app, view));
                insertMenu.addSeparator();

                addToMenu(insertMenu, app, view, InsertRunningAnnotationAction.HAPLOGRAPHY_ID);
                addToMenu(insertMenu, app, view, InsertRunningAnnotationAction.LACUNA_ID);
                insertMenu.addSeparator();

                insertMenu.add(map.get(InsertNextLineNumberAction.ID));
                insertMenu.add(map.get(InsertShortTextAction.ID));
                return insertMenu;
        }

        /// The input modes (hieroglyphs, latin, italic...). They decide what the
        /// keyboard inserts, hence their place in the Insert menu.
        private JMenu buildInputModeMenu(Application<JSeshView> app, JSeshView view) {
                JMenu modeMenu = BundleHelper.getInstance().configure(new JMenu(), "edit.modeMenu");
                addToMenu(modeMenu, app, view, ActionsID.SET_MODE_HIEROGLYPHS);
                addToMenu(modeMenu, app, view, ActionsID.SET_MODE_LATIN);
                addToMenu(modeMenu, app, view, ActionsID.SET_MODE_ITALIC);
                addToMenu(modeMenu, app, view, ActionsID.SET_MODE_BOLD);
                addToMenu(modeMenu, app, view, ActionsID.SET_MODE_TRANSLIT);
                addToMenu(modeMenu, app, view, ActionsID.SET_MODE_UPPERCASE_TRANSLIT);
                addToMenu(modeMenu, app, view, ActionsID.SET_MODE_LINENUMBER);
                return modeMenu;
        }

        /// The Format menu: changes the look of the selection (signs, then
        /// groups), the philological markup around the selection, and the sign
        /// flags.
        private JMenu createFormatMenu(Application<JSeshView> a, JSeshView v) {
                BundleHelper bundle = BundleHelper.getInstance();
                ActionMap actionMap = a.getActionMap(v);
                JMenu menu = bundle.configure(new JMenu(), "formatMenu");

                // Signs.
                addToMenu(menu, a, v, ActionsID.REVERSE_SIGN);
                JMenu sizeMenu = bundle.configure(new JMenu(), "sign.size");
                for (String sizeActionName : EditorSignSizeAction.actionNames) {
                        sizeMenu.add(actionMap.get(sizeActionName));
                }
                menu.add(sizeMenu);
                JMenu rotationMenu = bundle.configure(new JMenu(), "sign.rotate");
                for (String actionName : EditorSignRotationAction.getActionNames()) {
                        rotationMenu.add(actionMap.get(actionName));
                }
                menu.add(rotationMenu);
                JMenu signShadingMenu = bundle.configure(new JMenu(), "sign.shadingMenu");
                signShadingMenu.getPopupMenu().setLayout(new GridLayout(0, 4));
                for (String s : EditorSignShadeAction.getActionNames()) {
                        signShadingMenu.add(actionMap.get(s));
                }
                menu.add(signShadingMenu);
                menu.addSeparator();

                // The selection as a whole.
                addToMenu(menu, a, v, ActionsID.RED_ZONE);
                addToMenu(menu, a, v, ActionsID.BLACK_ZONE);
                addToMenu(menu, a, v, ActionsID.SHADE_ZONE);
                addToMenu(menu, a, v, ActionsID.UNSHADE_ZONE);
                menu.add(buildShadingMenu(a, v));
                menu.addSeparator();

                menu.add(buildPhilologicalMarkupMenu(a, v));
                menu.addSeparator();

                // Sign flags.
                JMenu flagsMenu = bundle.configure(new JMenu(), "formatMenu.signFlags");
                addToMenu(flagsMenu, a, v, ActionsID.TOGGLE_SIGN_IS_RED);
                addToMenu(flagsMenu, a, v, ActionsID.TOGGLE_SIGN_IS_WIDE);
                addToMenu(flagsMenu, a, v, ActionsID.TOGGLE_DETERMINATIVE_SIGN);
                addToMenu(flagsMenu, a, v, ActionsID.TOGGLE_IGNORED_SIGN);
                menu.add(flagsMenu);
                JMenu grammarMenu = bundle.configure(new JMenu(), "formatMenu.wordAndGrammar");
                addToMenu(grammarMenu, a, v, ActionsID.SIGN_IS_INSIDE_WORD);
                addToMenu(grammarMenu, a, v, ActionsID.SIGN_IS_WORD_END);
                addToMenu(grammarMenu, a, v, ActionsID.SIGN_IS_SENTENCE_END);
                addToMenu(grammarMenu, a, v, ActionsID.TOGGLE_GRAMMAR);
                menu.add(grammarMenu);
                menu.addSeparator();

                // Stretching the cartouches to the width of their tab cell.
                ToggleCartoucheFillAction fillAction = (ToggleCartoucheFillAction) actionMap
                                .get(ToggleCartoucheFillAction.ID);
                menu.add(new JCheckBoxMenuItem(fillAction));
                // Letting the signs slip into the loops of the cartouches.
                ToggleCartoucheKernAction kernAction = (ToggleCartoucheKernAction) actionMap
                                .get(ToggleCartoucheKernAction.ID);
                menu.add(new JCheckBoxMenuItem(kernAction));
                // The size of the squares of the hwt enclosures.
                menu.add(SetCartoucheHwtSquareAction.buildMenu(actionMap));
                // Its state depends on the cursor.
                menu.addMenuListener(new MenuListener() {
                        @Override
                        public void menuSelected(MenuEvent e) {
                                fillAction.refresh();
                                kernAction.refresh();
                                SetCartoucheHwtSquareAction.refreshAll(actionMap);
                        }

                        @Override
                        public void menuDeselected(MenuEvent e) {
                        }

                        @Override
                        public void menuCanceled(MenuEvent e) {
                        }
                });
                return menu;
        }

        /// The Group menu: the structure of quadrats and zones.
        private JMenu createGroupMenu(Application<JSeshView> app, JSeshView view) {
                ActionMap map = app.getActionMap(view);
                JMenu groupMenu = BundleHelper.getInstance().configure(new JMenu(), "groupMenu");
                addToMenu(groupMenu, app, view, ActionsID.GROUP_HORIZONTAL);
                addToMenu(groupMenu, app, view, ActionsID.GROUP_VERTICAL);
                addToMenu(groupMenu, app, view, ActionsID.GROUP_AS_INSERTION);
                addToMenu(groupMenu, app, view, ActionsID.GROUP_AS_STACK);
                groupMenu.add(buildLegacyLigatureMenu(app, view));
                addToMenu(groupMenu, app, view, ActionsID.EXPLODE_GROUP);
                addToMenu(groupMenu, app, view, CenterGroupAction.ID);
                groupMenu.addSeparator();
                addToMenu(groupMenu, app, view, EditGroupAction.ID);
                groupMenu.addSeparator();
                // addToMenu(groupMenu, app, view, ActionsID.INSERT_ZONE); the full zone (Insert menu) is better.
                addToMenu(groupMenu, app, view, EditZoneAction.ID);
                addToMenu(groupMenu, app, view, ActionsID.UNWRAP_ZONE);
                addToMenu(groupMenu, app, view, ActionsID.SELECT_CURRENT_ZONE);
                addToMenu(groupMenu, app, view, ActionsID.MOVE_TO_PARENT_ZONE);
                addToMenu(groupMenu, app, view, EditPictureAction.ID);
                groupMenu.addSeparator();
                addToMenu(groupMenu, app, view, EditMarginNoteAction.ID);
                groupMenu.addSeparator();groupMenu.addSeparator();
                groupMenu.add(map.get(AddToGlossaryAction.ID));
                return groupMenu;
        }

        /**
         * Optional action addition. Only addAll an action to the corresponding menu
         * if the action exists.
         *
         * @param menu
         * @param a
         * @param v
         * @param actionID
         */
        private void addToMenu(JMenu menu, Application<JSeshView> a, JSeshView v,
                        String actionID) {
                Action action = a.getActionMap(v).get(actionID);
                if (action != null) {
                        menu.add(action);
                }
        }

        /// Adds a submenu to a menu, unless it is empty (which happens in the
        /// menu bar of a window with no document).
        private static void addIfNotEmpty(JMenu menu, JMenu submenu) {
                if (submenu.getItemCount() > 0) {
                        menu.add(submenu);
                }
        }

        /// "New", followed by "New from Template".
        @Override
        public void addNewFileItems(JMenu fileMenu, Application<JSeshView> app, JSeshView view) {
                super.addNewFileItems(fileMenu, app, view);
                Action newFromTemplate = app.getActionMap(view).get(NewFromTemplateAction.ID);
                if (newFromTemplate != null) {
                        fileMenu.add(newFromTemplate);
                }
        }

        @Override
        public void addOtherFileItems(JMenu fileMenu, Application<JSeshView> app, JSeshView view) {
                ActionMap map = app.getActionMap(view);
                JSeshView jSeshView = view;
                BundleHelper bundle = BundleHelper.getInstance();

                // Import and export.
                fileMenu.addSeparator();
                JMenu importMenu = bundle.configure(new JMenu(), "file.import");
                importMenu.add(map.get(ImportPDFAction.ID));
                importMenu.add(map.get(ImportRTFAction.ID));
                fileMenu.add(importMenu);

                // One entry for all the export formats; Quick PDF Export keeps its own
                // entry, for its shortcut. Export as JPEG or PNG keeps its shortcut
                // through the window (see JSeshApplicationModel#initView).
                addToMenu(fileMenu, app, jSeshView, ExportDialogAction.ID);
                addToMenu(fileMenu, app, jSeshView, ExportAgainAction.ID);
                addToMenu(fileMenu, app, jSeshView, QuickPDFExportAction.ID);

                // The document's settings, and what it stores besides its text.
                if (view != null) {
                        fileMenu.addSeparator();
                        addToMenu(fileMenu, app, jSeshView, DocumentSettingsAction.ID);
                        addToMenu(fileMenu, app, jSeshView, DocumentResourcesAction.ID);
                }

                JMenu libraryMenu = bundle.configure(new JMenu(), "file.textLibraryMenu");
                addToMenu(libraryMenu, app, jSeshView, TextLibraryAction.ID);
                addToMenu(libraryMenu, app, jSeshView, ExportTextLibraryAction.ID);
                if (libraryMenu.getItemCount() > 0) {
                        fileMenu.addSeparator();
                        fileMenu.add(libraryMenu);
                }

                // The user's own sign folder: nothing to do with the document.
                JMenu signLibraryMenu = bundle.configure(new JMenu(), "file.signLibraryMenu");
                addToMenu(signLibraryMenu, app, jSeshView, ImportNewSignAction.ID);
                if (signLibraryMenu.getItemCount() > 0) {
                        fileMenu.addSeparator();
                        fileMenu.add(signLibraryMenu);
                }
        }

        @Override
        public void addFindItems(JMenu m, Application<JSeshView> app, JSeshView v) {
                super.addFindItems(m, app, v);
                m.add(app.getActionMap(null).get(FindInFolderAction.ID));
                Action replaceSign = app.getActionMap(v).get(ReplaceSignAction.ID);
                if (replaceSign != null) {
                    m.add(replaceSign);
                }
                Action findCommand = app.getActionMap(v).get(FindCommandAction.ID);
                if (findCommand != null) {
                        m.addSeparator();
                        m.add(findCommand);
                }
        }

        /// Cut, Copy, *Copy as* (with the copy size), Paste, Delete.
        ///
        /// Same items as the framework's version, with the *Copy as* submenu
        /// right after Copy.
        @Override
        public void addClipboardItems(JMenu m, Application<JSeshView> app, JSeshView v) {
                ActionMap am = app.getActionMap(v);
                Action a;
                if (null != (a = am.get(CutAction.ID))) {
                        m.add(a);
                }
                if (null != (a = am.get(CopyAction.ID))) {
                        m.add(a);
                }
                if (v != null) {
                        m.add(buildCopyAsMenu(am));
                }
                if (null != (a = am.get(PasteAction.ID))) {
                        m.add(a);
                }
                if (null != (a = am.get(DuplicateAction.ID))) {
                        m.add(a);
                }
                if (null != (a = am.get(DeleteAction.ID))) {
                        m.add(a);
                }
        }

        /// The *Copy as* submenu: the formats, then the size used for copies.
        private JMenu buildCopyAsMenu(ActionMap map) {
                JMenu copyAsMenu = BundleHelper.getInstance().configure(new JMenu(), "edit.copyAs");
                copyAsMenu.add(map.get(ActionsID.COPY_AS_PDF));
                copyAsMenu.add(map.get(ActionsID.COPY_AS_RTF));
                copyAsMenu.add(map.get(ActionsID.COPY_AS_BITMAP));
                copyAsMenu.add(map.get(ActionsID.COPY_AS_HTML));
                copyAsMenu.add(map.get(ActionsID.COPY_AS_MDC));
                copyAsMenu.add(map.get(ActionsID.COPY_AS_SIMPLE_MDC));
                copyAsMenu.add(map.get(ActionsID.COPY_AS_UNICODE));
                copyAsMenu.add(map.get(ActionsID.COPY_AS_UNICODE_WITH_FORMAT_CONTROLS));
                copyAsMenu.addSeparator();
                ButtonGroup group = new ButtonGroup();
                boolean isFirst = true;
                for (String s : SelectCopyPasteConfigurationAction
                                .getSelectCopyPasteConfigurationActionNames()) {
                        JRadioButtonMenuItem selectConfigButton = new JRadioButtonMenuItem(
                                        map.get(s));
                        group.add(selectConfigButton);
                        copyAsMenu.add(selectConfigButton);
                        selectConfigButton.setSelected(isFirst);
                        isFirst = false;
                }
                return copyAsMenu;
        }

        /**
         * Build a menu for shading quadrats.
         *
         * @param v
         * @param a
         * @param menubar
         */
        private JMenu buildShadingMenu(Application<JSeshView> a, JSeshView v) {
                JMenu shadingMenu = BundleHelper.getInstance().configure(new JMenu(),
                                "text.shadingMenu");
                shadingMenu.setMnemonic(KeyEvent.VK_H);
                JPopupMenu pm = shadingMenu.getPopupMenu();
                pm.setLayout(new GridLayout(0, 4));
                for (String s : EditorShadeAction.getActionNames()) {
                        shadingMenu.add(a.getActionMap(v).get(s));
                }
                return shadingMenu;
        }

        /// Builds the submenu for the old ligature operators, superseded by the
        /// insertion command ([ActionsID#GROUP_AS_INSERTION]).
        private JMenu buildLegacyLigatureMenu(Application<JSeshView> a, JSeshView v) {
                JMenu ligatureMenu = BundleHelper.getInstance().configure(new JMenu(),
                                "text.legacyLigaturesMenu");
                addToMenu(ligatureMenu, a, v, ActionsID.LIGATURE_ELEMENTS);
                addToMenu(ligatureMenu, a, v, ActionsID.LIGATURE_GROUP_WITH_GLYPH);
                addToMenu(ligatureMenu, a, v, ActionsID.LIGATURE_GLYPH_WITH_GROUP);
                return ligatureMenu;
        }

        /// The dynamic tabs (`%tab`): insertion, moves to another tab stop, and
        /// alignment of the cell before the tab.
        private JMenu buildTabMenu(Application<JSeshView> a, JSeshView v) {
                JMenu tabMenu = BundleHelper.getInstance().configure(new JMenu(),
                                "text.tabMenu");
                addToMenu(tabMenu, a, v, ActionsID.INSERT_TAB);
                addToMenu(tabMenu, a, v, ActionsID.TAB_TO_NEXT_STOP);
                addToMenu(tabMenu, a, v, ActionsID.TAB_TO_PREVIOUS_STOP);
                tabMenu.addSeparator();
                addToMenu(tabMenu, a, v, ActionsID.TAB_ALIGN_START);
                addToMenu(tabMenu, a, v, ActionsID.TAB_ALIGN_CENTER);
                addToMenu(tabMenu, a, v, ActionsID.TAB_ALIGN_END);
                addToMenu(tabMenu, a, v, ActionsID.TAB_ALIGN_JUSTIFY);
                return tabMenu;
        }

        /**
         * Builds the Cartouche menu: one entry per construct type (cartouche,
         * serekh, hwt...) for its default (start=1, end=2) form, plus - for
         * types with more than one start/end combination - a "variants"
         * submenu listing all of them.
         * <p>
         * This flat-vs-nested split avoids a very long single-column menu:
         * on macOS, menus attached to the application menu bar are bridged
         * to native NSMenus, which don't honor a {@link GridLayout} set on
         * the popup (see {@code HieroglyphicMenu} for the same limitation),
         * so the grid trick used elsewhere in this class doesn't help here.
         * <p>
         * The variants submenus are, with the lone philological markers, the
         * only second level of submenus in the menu bar (see `ui-design.md`).
         * The "fill the tab cell" option is in the Format menu.
         *
         * @param menubar
         * @return
         */
        private JMenu buildCartoucheMenu(Application<JSeshView> a, JSeshView v) {
                JMenu cartoucheMenu = BundleHelper.getInstance().configure(new JMenu(),
                                "text.cartoucheMenu");

                cartoucheMenu.setMnemonic(KeyEvent.VK_C);
                ActionMap actionMap = a.getActionMap(v);
                for (char type : EditorCartoucheAction.getTypes()) {
                        JMenuItem simpleItem = new JMenuItem(
                                        actionMap.get(EditorCartoucheAction.getSimpleActionName(type)));
                        simpleItem.setText(BundleHelper.getInstance().getLabel(cartoucheTypeLabelKey(type) + ".text"));
                        cartoucheMenu.add(simpleItem);

                        List<String> variantNames = EditorCartoucheAction.getVariantActionNames(type);
                        if (variantNames.size() > 1) {
                                JMenu variantsMenu = BundleHelper.getInstance().configure(new JMenu(),
                                                cartoucheVariantsLabelKey(type));
                                for (String s : variantNames) {
                                        variantsMenu.add(actionMap.get(s));
                                }
                                cartoucheMenu.add(variantsMenu);
                        }
                }
                return cartoucheMenu;
        }

        /**
         * @return the resource key (without the ".text" suffix) for a cartouche
         *         construct type's menu label.
         */
        private static String cartoucheTypeLabelKey(char type) {
                switch (type) {
                        case 'c':
                                return "text.cartoucheMenu.type.cartouche";
                        case 's':
                                return "text.cartoucheMenu.type.serekh";
                        case 'h':
                                return "text.cartoucheMenu.type.hwt";
                        case 'F':
                                return "text.cartoucheMenu.type.enclosure";
                        case 'g':
                                return "text.cartoucheMenu.type.circularEnclosure";
                        default:
                                throw new IllegalArgumentException("Unknown cartouche type " + type);
                }
        }

        /**
         * @return the resource key for a cartouche construct type's "variants"
         *         submenu label.
         */
        private static String cartoucheVariantsLabelKey(char type) {
                switch (type) {
                        case 'c':
                                return "text.cartoucheMenu.variants.cartouche";
                        case 's':
                                return "text.cartoucheMenu.variants.serekh";
                        case 'h':
                                return "text.cartoucheMenu.variants.hwt";
                        default:
                                throw new IllegalArgumentException("No variants submenu for cartouche type " + type);
                }
        }

        /// Builds the Format submenu for philological markup placed around the
        /// selection: one entry per kind of markup, labelled with its meaning.
        ///
        /// The lone start and end symbols are in the Insert menu
        /// ([#buildPhilologicalMarkersMenu(Application, JSeshView)]).
        private JMenu buildPhilologicalMarkupMenu(Application<JSeshView> a, JSeshView v) {
                BundleHelper bundle = BundleHelper.getInstance();
                JMenu ecdoticMenu = bundle.configure(new JMenu(), "text.ecdoticMenu");
                ActionMap actionMap = a.getActionMap(v);
                for (String name : AddPhilologicalMarkupAction.philologyActionNames) {
                        addLabelledItem(ecdoticMenu, actionMap.get(name),
                                        bundle.getLabel(name + ".ShortDescription"));
                }
                return ecdoticMenu;
        }

        /// Builds the Insert submenu for the lone philological symbols: one
        /// submenu per kind of markup, with its start and end symbols, then the
        /// arrows.
        ///
        /// A flat list (7 starts, 7 ends, 5 arrows) was too long. This is the
        /// organisation of JSesh 7 (*Philological Markup ▸ kind ▸ Start / End*),
        /// which long-time users know. Like the cartouche variants, it goes one
        /// level deeper than the other menus. As for
        /// [#buildCartoucheMenu(Application, JSeshView)], a grid layout wouldn't
        /// help on macOS.
        private JMenu buildPhilologicalMarkersMenu(Application<JSeshView> a, JSeshView v) {
                BundleHelper bundle = BundleHelper.getInstance();
                JMenu markersMenu = bundle.configure(new JMenu(), "insert.philologicalMarkers");
                ActionMap actionMap = a.getActionMap(v);
                String startLabel = bundle.getLabel("text.ecdoticMenu.start.text");
                String endLabel = bundle.getLabel("text.ecdoticMenu.end.text");

                String[] names = AddPhilologicalMarkupAction.philologyActionNames;
                int[] codes = AddPhilologicalMarkupAction.philologyCodes;
                // Start and end symbols are code * 2 and code * 2 + 1 (see SymbolCodes).
                for (int i = 0; i < names.length; i++) {
                        JMenu kindMenu = new JMenu(bundle.getLabel(names[i] + ".ShortDescription"));
                        addLabelledItem(kindMenu,
                                        actionMap.get(JSeshApplicationModel.INSERT_CODE + (codes[i] * 2)), startLabel);
                        addLabelledItem(kindMenu,
                                        actionMap.get(JSeshApplicationModel.INSERT_CODE + (codes[i] * 2 + 1)), endLabel);
                        markersMenu.add(kindMenu);
                }
                markersMenu.addSeparator();
                JMenu arrowsMenu = bundle.configure(new JMenu(), "text.ecdoticMenu.arrows");
                for (String s : AdditionalSymbols.ARROWS) {
                        arrowsMenu.add(actionMap.get(JSeshApplicationModel.INSERT_CODE + s));
                }
                markersMenu.add(arrowsMenu);
                return markersMenu;
        }

        /// Adds a menu item for an (icon-only) action, with an explicit label.
        private void addLabelledItem(JMenu menu, Action action, String label) {
                JMenuItem item = new JMenuItem(action);
                item.setText(label);
                menu.add(item);
        }

        @Override
        public void addHelpItems(JMenu m, Application<JSeshView> app, JSeshView v) {
                m.add(app.getActionMap(v).get(JSeshHelpAction.ID));
                m.add(app.getActionMap(v).get(JSeshTutorialsAction.ID));
                m.add(app.getActionMap(v).get(MenuChangesAction.ID));
        }

        /*
         * (non-Javadoc)
         *
         * @see
         * jhd.applicationframework.app.DefaultMenuBuilder#addOtherWindowItems(javax.swing
         * .JMenu, jhd.applicationframework.app.Application, jhd.applicationframework.app.View)
         */
        @Override
        public void addOtherWindowItems(JMenu m, Application<JSeshView> app, JSeshView v) {
                m.addSeparator();
                m.add(new JCheckBoxMenuItem(app.getActionMap(v).get(
                                ToggleGlossaryEditorAction.ID)));
                m.add(new JCheckBoxMenuItem(app.getActionMap(v).get(
                                ToggleGlyphPaletteAction.ID)));
        }

}
