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
package jsesh.jhotdraw;

import jsesh.ui.editor.actions.group.CenterGroupAction;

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

import jsesh.ui.editor.ActionsID;
import jsesh.ui.editor.actions.sign.EditorSignRotationAction;
import jsesh.ui.editor.actions.sign.EditorSignSizeAction;
import jsesh.ui.editor.actions.text.AddPhilologicalMarkupAction;
import jsesh.ui.editor.actions.text.EditorCartoucheAction;
import jsesh.ui.editor.actions.text.EditorShadeAction;
import jsesh.ui.editor.actions.text.EditorSignShadeAction;
import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.actions.JSeshApplicationActionsID;
import jsesh.jhotdraw.actions.edit.AddToGlossaryAction;
import jsesh.jhotdraw.actions.edit.NumberSignsAction;
import jsesh.jhotdraw.actions.edit.RemoveSignIdsAction;
import jsesh.jhotdraw.actions.edit.FindInFolderAction;
import jsesh.jhotdraw.actions.edit.InsertNextLineNumberAction;
import jsesh.jhotdraw.actions.edit.InsertShortTextAction;
import jsesh.jhotdraw.actions.edit.SelectCopyPasteConfigurationAction;
import jsesh.jhotdraw.actions.file.ApplySavedStyleAction;
import jsesh.jhotdraw.actions.file.EditDocumentPreferencesAction;
import jsesh.jhotdraw.actions.file.EditPaginationAction;
import jsesh.jhotdraw.actions.file.ExportAsBitmapAction;
import jsesh.jhotdraw.actions.file.ExportAsHTMLAction;
import jsesh.jhotdraw.actions.file.ExportAsPDFAction;
import jsesh.jhotdraw.actions.file.ExportAsRTFAction;
import jsesh.jhotdraw.actions.file.ExportTextLibraryAction;
import jsesh.jhotdraw.actions.file.TextLibraryAction;
import jsesh.jhotdraw.actions.file.NewFromTemplateAction;
import jsesh.jhotdraw.actions.file.ImportNewSignAction;
import jsesh.jhotdraw.actions.file.ImportPDFAction;
import jsesh.jhotdraw.actions.file.ImportRTFAction;
import jsesh.jhotdraw.actions.file.QuickPDFExportAction;
import jsesh.jhotdraw.actions.file.QuickPDFSelectExportFolderAction;
import jsesh.jhotdraw.actions.file.UpdateNewDocumentStyleAction;
import jsesh.jhotdraw.actions.format.*;
import jsesh.jhotdraw.actions.help.JSeshHelpAction;
import jsesh.jhotdraw.actions.help.JSeshTutorialsAction;
import jsesh.jhotdraw.actions.text.AddEmbeddedSignAction;
import jsesh.jhotdraw.actions.text.EditGroupAction;
import jsesh.jhotdraw.actions.text.EmbeddedSignsAction;
import jsesh.jhotdraw.actions.file.ExportEmbeddedSignsAction;
import jsesh.jhotdraw.actions.text.EditZoneAction;
import jsesh.jhotdraw.actions.text.ToggleCartoucheFillAction;
import jsesh.jhotdraw.actions.text.InsertRunningAnnotationAction;
import jsesh.jhotdraw.actions.text.InsertZoneWithOptionsAction;
import jsesh.jhotdraw.actions.view.ToggleKerningMarksAction;
import jsesh.jhotdraw.actions.view.ToggleLineBreakMarksAction;
import jsesh.jhotdraw.actions.view.TogglePageLimitsAction;
import jsesh.jhotdraw.actions.view.ToggleTabsAction;
import jsesh.jhotdraw.actions.view.ToggleZoneLimitsAction;
import jsesh.jhotdraw.actions.view.ToggleWrapLinesAction;
import jsesh.jhotdraw.actions.windows.ToggleGlossaryEditorAction;
import jsesh.jhotdraw.actions.windows.ToggleGlyphPaletteAction;
import jsesh.jhotdraw.constants.AdditionalSymbols;
import jsesh.jhotdraw.documentview.JSeshView;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;

import org.jhotdraw_7_6.app.Application;
import org.jhotdraw_7_6.app.DefaultMenuBuilder;
import org.jhotdraw_7_6.app.View;
import org.jhotdraw_7_6.app.action.edit.CopyAction;
import org.jhotdraw_7_6.app.action.edit.CutAction;
import org.jhotdraw_7_6.app.action.edit.DeleteAction;
import org.jhotdraw_7_6.app.action.edit.DuplicateAction;
import org.jhotdraw_7_6.app.action.edit.PasteAction;

/// Builds the menus of JSesh's document windows.
///
/// The menu bar is File, Edit, View, Insert, Format, Group, Window, Help (the
/// framework puts File, Edit and View first, and Window and Help last). The
/// organisation follows `00_Documents/documentation/ui-design.md`:
///
/// - **Insert**: what creates a new element (spaces, marks, tabs, cartouches,
///   zones, lone philological markers...), plus the input modes;
/// - **Format**: what changes the look of the selection (size, rotation,
///   colour, shading, philological markup around the selection, sign flags);
/// - **Group**: the structure of quadrats and zones.
///
/// Menus have at most one level of submenus, except the cartouche variants
/// (until the inspector exists).
public class JSeshMenuBuilder extends DefaultMenuBuilder {

        @Override
        public void addOtherMenus(List<JMenu> menus, Application app, View v) {
                if (v != null) {
                        menus.add(createInsertMenu(app, (JSeshView) v));
                        menus.add(createFormatMenu(app, (JSeshView) v));
                        menus.add(createGroupMenu(app, (JSeshView) v));
                }
        }

        /// The standard "View" menu of the framework (placed after the Edit menu).
        @Override
        public void addOtherViewItems(JMenu m, Application app, View v) {
                if (v instanceof JSeshView view) {
                        m.add(new JCheckBoxMenuItem(new ToggleKerningMarksAction(app, view)));
                        m.add(new JCheckBoxMenuItem(new ToggleLineBreakMarksAction(app, view)));
                        m.add(new JCheckBoxMenuItem(new ToggleZoneLimitsAction(app, view)));
                        m.add(new JCheckBoxMenuItem(new ToggleTabsAction(app, view)));
                        m.add(new JCheckBoxMenuItem(new TogglePageLimitsAction(app, view)));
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
        private JMenu createInsertMenu(Application app, JSeshView view) {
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
        private JMenu buildInputModeMenu(Application app, JSeshView view) {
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
        private JMenu createFormatMenu(Application a, JSeshView v) {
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
                // Its state depends on the cursor.
                menu.addMenuListener(new MenuListener() {
                        @Override
                        public void menuSelected(MenuEvent e) {
                                fillAction.refresh();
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
        private JMenu createGroupMenu(Application app, JSeshView view) {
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
                groupMenu.addSeparator();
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
        private void addToMenu(JMenu menu, Application a, JSeshView v,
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
        public void addNewFileItems(JMenu fileMenu, Application app, View view) {
                super.addNewFileItems(fileMenu, app, view);
                Action newFromTemplate = app.getActionMap(view).get(NewFromTemplateAction.ID);
                if (newFromTemplate != null) {
                        fileMenu.add(newFromTemplate);
                }
        }

        @Override
        public void addOtherFileItems(JMenu fileMenu, Application app, View view) {
                ActionMap map = app.getActionMap(view);
                JSeshView jSeshView = (JSeshView) view;
                BundleHelper bundle = BundleHelper.getInstance();

                // Import and export.
                fileMenu.addSeparator();
                JMenu importMenu = bundle.configure(new JMenu(), "file.import");
                importMenu.add(map.get(ImportPDFAction.ID));
                importMenu.add(map.get(ImportRTFAction.ID));
                fileMenu.add(importMenu);

                JMenu exportMenu = bundle.configure(new JMenu(), "file.export");
                addToMenu(exportMenu, app, jSeshView, ExportAsBitmapAction.ID);
                addToMenu(exportMenu, app, jSeshView, JSeshApplicationActionsID.EXPORT_WMF);
                addToMenu(exportMenu, app, jSeshView, JSeshApplicationActionsID.EXPORT_EMF);
                addToMenu(exportMenu, app, jSeshView, JSeshApplicationActionsID.EXPORT_MACPICT);
                addToMenu(exportMenu, app, jSeshView, JSeshApplicationActionsID.EXPORT_EPS);
                addToMenu(exportMenu, app, jSeshView, JSeshApplicationActionsID.EXPORT_SVG);
                addToMenu(exportMenu, app, jSeshView, ExportAsPDFAction.ID);
                addToMenu(exportMenu, app, jSeshView, ExportAsRTFAction.ID);
                addToMenu(exportMenu, app, jSeshView, ExportAsHTMLAction.ID);
                if (exportMenu.getItemCount() > 0) {
                        exportMenu.addSeparator();
                }
                addToMenu(exportMenu, app, jSeshView, QuickPDFExportAction.ID);
                addToMenu(exportMenu, app, jSeshView, QuickPDFSelectExportFolderAction.ID);
                addIfNotEmpty(fileMenu, exportMenu);

                // The document's settings.
                if (view != null) {
                        fileMenu.addSeparator();
                        addToMenu(fileMenu, app, jSeshView, EditDocumentPreferencesAction.ID);
                        addToMenu(fileMenu, app, jSeshView, EditPaginationAction.ID);
                        fileMenu.add(buildFormatMenu(app, jSeshView));
                }

                // What the document stores besides its text: text-specific signs, sign ids.
                JMenu resourcesMenu = bundle.configure(new JMenu(), "file.documentResources");
                addToMenu(resourcesMenu, app, jSeshView, EmbeddedSignsAction.ID);
                addToMenu(resourcesMenu, app, jSeshView, AddEmbeddedSignAction.ID);
                addToMenu(resourcesMenu, app, jSeshView, ImportNewSignAction.ID);
                addToMenu(resourcesMenu, app, jSeshView, ExportEmbeddedSignsAction.ID);
                if (view != null) {
                        resourcesMenu.addSeparator();
                        addToMenu(resourcesMenu, app, jSeshView, NumberSignsAction.ID);
                        addToMenu(resourcesMenu, app, jSeshView, RemoveSignIdsAction.ID);
                }
                addIfNotEmpty(fileMenu, resourcesMenu);

                JMenu libraryMenu = bundle.configure(new JMenu(), "file.textLibraryMenu");
                addToMenu(libraryMenu, app, jSeshView, TextLibraryAction.ID);
                addToMenu(libraryMenu, app, jSeshView, ExportTextLibraryAction.ID);
                if (libraryMenu.getItemCount() > 0) {
                        fileMenu.addSeparator();
                        fileMenu.add(libraryMenu);
                }
        }

        /**
         * Build the Menu for document format.
         * <p>
         * This is a rather complex menu, with specific types of buttons (and a
         * button group in one case). It ends with the "model" document settings
         * (the settings used for new documents).
         *
         * @param app
         * @param jSeshView
         * @return
         */
        private JMenu buildFormatMenu(Application app, JSeshView jSeshView) {
                JMenu documentFormat;
                documentFormat = BundleHelper.getInstance().configure(new JMenu(),
                                "format");

                /**
                 * Add the actions to the map...
                 */
                ButtonGroup orientationGroup = new ButtonGroup();

                JRadioButtonMenuItem horizontalButton = new JRadioButtonMenuItem(
                                new SetDocumentOrientationAction(app, jSeshView,
                                                TextOrientation.HORIZONTAL));
                JRadioButtonMenuItem verticalButton = new JRadioButtonMenuItem(
                                new SetDocumentOrientationAction(app, jSeshView,
                                                TextOrientation.VERTICAL));
                orientationGroup.add(horizontalButton);
                orientationGroup.add(verticalButton);
                documentFormat.add(horizontalButton);
                documentFormat.add(verticalButton);

                documentFormat.addSeparator();
                ButtonGroup directionGroup = new ButtonGroup();

                JRadioButtonMenuItem leftToRightButton = new JRadioButtonMenuItem(
                                new SetDocumentDirectionAction(app, jSeshView,
                                                TextDirection.LEFT_TO_RIGHT));
                JRadioButtonMenuItem rightToLeftButton = new JRadioButtonMenuItem(
                                new SetDocumentDirectionAction(app, jSeshView,
                                                TextDirection.RIGHT_TO_LEFT));
                directionGroup.add(leftToRightButton);
                directionGroup.add(rightToLeftButton);
                documentFormat.add(leftToRightButton);
                documentFormat.add(rightToLeftButton);
                documentFormat.addSeparator();

                JCheckBoxMenuItem centeredMenuItem = new JCheckBoxMenuItem(
                                new CenterSmallSignsAction(app, jSeshView));
                documentFormat.add(centeredMenuItem);

                documentFormat.addSeparator();
                Action setAsModel = app.getActionMap(jSeshView).get(UpdateNewDocumentStyleAction.ID);
                if (setAsModel != null) {
                        documentFormat.add(setAsModel);
                }
                Action applyModel = app.getActionMap(jSeshView).get(ApplySavedStyleAction.ID);
                if (applyModel != null) {
                        documentFormat.add(applyModel);
                }
                return documentFormat;
        }

        @Override
        public void addFindItems(JMenu m, Application app, View v) {
                super.addFindItems(m, app, v);
                m.add(app.getActionMap(null).get(FindInFolderAction.ID));
        }

        /// Cut, Copy, *Copy as* (with the copy size), Paste, Delete.
        ///
        /// Same items as the framework's version, with the *Copy as* submenu
        /// right after Copy.
        @Override
        public void addClipboardItems(JMenu m, Application app, View v) {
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
                copyAsMenu.add(map.get(ActionsID.COPY_AS_MDC));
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
        private JMenu buildShadingMenu(Application a, JSeshView v) {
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
        private JMenu buildLegacyLigatureMenu(Application a, JSeshView v) {
                JMenu ligatureMenu = BundleHelper.getInstance().configure(new JMenu(),
                                "text.legacyLigaturesMenu");
                addToMenu(ligatureMenu, a, v, ActionsID.LIGATURE_ELEMENTS);
                addToMenu(ligatureMenu, a, v, ActionsID.LIGATURE_GROUP_WITH_GLYPH);
                addToMenu(ligatureMenu, a, v, ActionsID.LIGATURE_GLYPH_WITH_GROUP);
                return ligatureMenu;
        }

        /// The dynamic tabs (`%tab`): insertion, moves to another tab stop, and
        /// alignment of the cell before the tab.
        private JMenu buildTabMenu(Application a, JSeshView v) {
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
         * The variants submenus are the only second level of submenus left in
         * the menu bar; they should move to the inspector (see `ui-design.md`).
         * The "fill the tab cell" option is in the Format menu.
         *
         * @param menubar
         * @return
         */
        private JMenu buildCartoucheMenu(Application a, JSeshView v) {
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
        private JMenu buildPhilologicalMarkupMenu(Application a, JSeshView v) {
                BundleHelper bundle = BundleHelper.getInstance();
                JMenu ecdoticMenu = bundle.configure(new JMenu(), "text.ecdoticMenu");
                ActionMap actionMap = a.getActionMap(v);
                for (String name : AddPhilologicalMarkupAction.philologyActionNames) {
                        addLabelledItem(ecdoticMenu, actionMap.get(name),
                                        bundle.getLabel(name + ".ShortDescription"));
                }
                return ecdoticMenu;
        }

        /// Builds the Insert submenu for the lone philological symbols: the start
        /// symbols, the end symbols, and the arrows.
        ///
        /// As for [#buildCartoucheMenu(Application, JSeshView)], a grid layout
        /// wouldn't help on macOS, hence a single column.
        private JMenu buildPhilologicalMarkersMenu(Application a, JSeshView v) {
                BundleHelper bundle = BundleHelper.getInstance();
                JMenu markersMenu = bundle.configure(new JMenu(), "insert.philologicalMarkers");
                ActionMap actionMap = a.getActionMap(v);

                String[] names = AddPhilologicalMarkupAction.philologyActionNames;
                int[] codes = AddPhilologicalMarkupAction.philologyCodes;
                // Start and end symbols are code * 2 and code * 2 + 1 (see SymbolCodes).
                for (int i = 0; i < names.length; i++) {
                        addLabelledItem(markersMenu,
                                        actionMap.get(JSeshApplicationModel.INSERT_CODE + (codes[i] * 2)),
                                        bundle.getFormatedLabel("insert.philologicalMarkers.start.text",
                                                        bundle.getLabel(names[i] + ".ShortDescription")));
                }
                markersMenu.addSeparator();
                for (int i = 0; i < names.length; i++) {
                        addLabelledItem(markersMenu,
                                        actionMap.get(JSeshApplicationModel.INSERT_CODE + (codes[i] * 2 + 1)),
                                        bundle.getFormatedLabel("insert.philologicalMarkers.end.text",
                                                        bundle.getLabel(names[i] + ".ShortDescription")));
                }
                markersMenu.addSeparator();
                for (String s : AdditionalSymbols.ARROWS) {
                        markersMenu.add(actionMap.get(JSeshApplicationModel.INSERT_CODE + s));
                }
                return markersMenu;
        }

        /// Adds a menu item for an (icon-only) action, with an explicit label.
        private void addLabelledItem(JMenu menu, Action action, String label) {
                JMenuItem item = new JMenuItem(action);
                item.setText(label);
                menu.add(item);
        }

        @Override
        public void addHelpItems(JMenu m, Application app, View v) {
                m.add(app.getActionMap(v).get(JSeshHelpAction.ID));
                m.add(app.getActionMap(v).get(JSeshTutorialsAction.ID));
        }

        /*
         * (non-Javadoc)
         *
         * @see
         * org.jhotdraw_7_6.app.DefaultMenuBuilder#addOtherWindowItems(javax.swing
         * .JMenu, org.jhotdraw_7_6.app.Application, org.jhotdraw_7_6.app.View)
         */
        @Override
        public void addOtherWindowItems(JMenu m, Application app, View v) {
                m.addSeparator();
                m.add(new JCheckBoxMenuItem(app.getActionMap(v).get(
                                ToggleGlossaryEditorAction.ID)));
                m.add(new JCheckBoxMenuItem(app.getActionMap(v).get(
                                ToggleGlyphPaletteAction.ID)));
        }

}
