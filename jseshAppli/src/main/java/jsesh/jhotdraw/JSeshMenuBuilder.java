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
import jsesh.jhotdraw.actions.text.InsertFreeZoneAction;
import jsesh.jhotdraw.actions.text.InsertPictureAction;
import jsesh.jhotdraw.actions.text.EditPictureAction;
import jsesh.jhotdraw.actions.text.PicturesAction;
import jsesh.jhotdraw.actions.file.ExportPicturesAction;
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

public class JSeshMenuBuilder extends DefaultMenuBuilder {

        @Override
        public void addOtherMenus(List<JMenu> menus, Application app, View v) {
                if (v != null) {
                        menus.add(createInsertMenu(app, (JSeshView) v));
                        menus.add(createTextMenu(app, (JSeshView) v));
                        menus.add(createSignMenu(app, (JSeshView) v));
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
                }
        }

        private JMenu createInsertMenu(Application app, JSeshView view) {
                JMenu insertMenu = new JMenu();
                ActionMap map = app.getActionMap(view);

                BundleHelper.getInstance().configure(insertMenu, "insert");
                insertMenu.addSeparator();
                addToMenu(insertMenu, app, view, ActionsID.INSERT_SPACE);
                addToMenu(insertMenu, app, view, ActionsID.INSERT_HALF_SPACE);
                addToMenu(insertMenu, app, view, ActionsID.NEW_PAGE);
                addToMenu(insertMenu, app, view, ActionsID.INSERT_RED_POINT);
                addToMenu(insertMenu, app, view, ActionsID.INSERT_BLACK_POINT);
                insertMenu.addSeparator();

                // I am not sure it is interesting to give names to those actions...
                // addAll the import and export as menus...
                // JMenu shadingSymbolsMenu = BundleHelper.getInstance().configure(
                // new JMenu(), "text.shadingSymbols");
                addToMenu(insertMenu, app, view,
                                JSeshApplicationActionsID.INSERT_FULL_SHADING);
                addToMenu(insertMenu, app, view,
                                JSeshApplicationActionsID.INSERT_HORIZONTAL_SHADING);
                addToMenu(insertMenu, app, view,
                                JSeshApplicationActionsID.INSERT_VERTICAL_SHADING);
                addToMenu(insertMenu, app, view,
                                JSeshApplicationActionsID.INSERT_QUARTER_SHADING);

                // insertMenu.add(shadingSymbolsMenu);
                insertMenu.addSeparator();

                addToMenu(insertMenu, app, view,
                                JSeshApplicationActionsID.INSERT_HORIZONTAL_KERNING);
                addToMenu(insertMenu, app, view,
                                JSeshApplicationActionsID.INSERT_VERTICAL_KERNING);
                insertMenu.addSeparator();
                insertMenu.add(buildTabMenu(app, view));
                insertMenu.addSeparator();

                addToMenu(insertMenu, app, view, InsertRunningAnnotationAction.HAPLOGRAPHY_ID);
                addToMenu(insertMenu, app, view, InsertRunningAnnotationAction.LACUNA_ID);
                insertMenu.addSeparator();

                insertMenu.add(map.get(InsertNextLineNumberAction.ID));
                insertMenu.add(map.get(InsertShortTextAction.ID));
                return insertMenu;
        }

        private JMenu createTextMenu(Application app, JSeshView view) {
                ActionMap map = app.getActionMap(view);
                JMenu textMenu = new JMenu();
                BundleHelper.getInstance().configure(textMenu, "text");
                addToMenu(textMenu, app, view, ActionsID.GROUP_HORIZONTAL);
                addToMenu(textMenu, app, view, ActionsID.GROUP_VERTICAL);
                addToMenu(textMenu, app, view, ActionsID.GROUP_AS_INSERTION);
                addToMenu(textMenu, app, view, ActionsID.GROUP_AS_STACK);
                textMenu.add(buildLegacyLigatureMenu(app, view));
                addToMenu(textMenu, app, view, ActionsID.EXPLODE_GROUP);
                addToMenu(textMenu, app, view, CenterGroupAction.ID);
                textMenu.addSeparator();
                textMenu.add(buildZoneMenu(app, view));
                textMenu.add(buildPictureMenu(app, view));
                addToMenu(textMenu, app, view, EditGroupAction.ID);
                textMenu.addSeparator();
                addToMenu(textMenu, app, view, ActionsID.SHADE_ZONE);
                addToMenu(textMenu, app, view, ActionsID.UNSHADE_ZONE);
                addToMenu(textMenu, app, view, ActionsID.RED_ZONE);
                addToMenu(textMenu, app, view, ActionsID.BLACK_ZONE);
                textMenu.addSeparator();
                textMenu.add(buildShadingMenu(app, view));
                textMenu.add(buildCartoucheMenu(app, view));
                textMenu.add(buildEcdoticMenu(app, view));
                textMenu.add(map.get(AddToGlossaryAction.ID));
                return textMenu;
        }

        private JMenu createSignMenu(Application a, JSeshView v) {
                JMenu menu = new JMenu();
                BundleHelper.getInstance().configure(menu, "sign");
                addToMenu(menu, a, v, ActionsID.REVERSE_SIGN);
                // Size...
                JMenu sizeMenu = new JMenu();
                BundleHelper.getInstance().configure(sizeMenu, "sign.size");
                for (String sizeActionName : EditorSignSizeAction.actionNames) {
                        sizeMenu.add(a.getActionMap(v).get(sizeActionName));
                }
                menu.add(sizeMenu);
                // Rotation...
                JMenu rotationMenu = new JMenu();
                BundleHelper.getInstance().configure(rotationMenu, "sign.rotate");
                for (String actionName : EditorSignRotationAction.getActionNames()) {
                        rotationMenu.add(a.getActionMap(v).get(actionName));
                }
                menu.add(rotationMenu);
                // Shading...
                JMenu shadingMenu = BundleHelper.getInstance().configure(new JMenu(),
                                "sign.shadingMenu");
                shadingMenu.setMnemonic(KeyEvent.VK_H);
                JPopupMenu pm = shadingMenu.getPopupMenu();
                pm.setLayout(new GridLayout(0, 4));
                for (String s : EditorSignShadeAction.getActionNames()) {
                        shadingMenu.add(a.getActionMap(v).get(s));
                }
                // Others...
                menu.add(shadingMenu);
                menu.addSeparator();
                addToMenu(menu, a, v, ActionsID.TOGGLE_SIGN_IS_RED);
                addToMenu(menu, a, v, ActionsID.TOGGLE_SIGN_IS_WIDE);
                addToMenu(menu, a, v, ActionsID.TOGGLE_IGNORED_SIGN);
                menu.addSeparator();
                addToMenu(menu, a, v, ActionsID.SIGN_IS_INSIDE_WORD);
                addToMenu(menu, a, v, ActionsID.SIGN_IS_WORD_END);
                addToMenu(menu, a, v, ActionsID.SIGN_IS_SENTENCE_END);
                addToMenu(menu, a, v, ActionsID.TOGGLE_GRAMMAR);

                return menu;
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

                // addAll the import and export as menus...
                JMenu importMenu = BundleHelper.getInstance().configure(new JMenu(),
                                "file.import");
                importMenu.add(map.get(ImportPDFAction.ID));
                importMenu.add(map.get(ImportRTFAction.ID));

                JMenu exportMenu = BundleHelper.getInstance().configure(new JMenu(),
                                "file.export");
                addToMenu(exportMenu, app, jSeshView, ExportAsBitmapAction.ID);
                addToMenu(exportMenu, app, jSeshView,
                                JSeshApplicationActionsID.EXPORT_WMF);
                addToMenu(exportMenu, app, jSeshView,
                                JSeshApplicationActionsID.EXPORT_EMF);
                addToMenu(exportMenu, app, jSeshView,
                                JSeshApplicationActionsID.EXPORT_MACPICT);
                addToMenu(exportMenu, app, jSeshView,
                                JSeshApplicationActionsID.EXPORT_EPS);
                addToMenu(exportMenu, app, jSeshView,
                                JSeshApplicationActionsID.EXPORT_SVG);
                addToMenu(exportMenu, app, jSeshView, ExportAsPDFAction.ID);
                addToMenu(exportMenu, app, jSeshView, ExportAsRTFAction.ID);
                addToMenu(exportMenu, app, jSeshView, ExportAsHTMLAction.ID);
                addToMenu(exportMenu, app, jSeshView, ExportEmbeddedSignsAction.ID);
                addToMenu(exportMenu, app, jSeshView, ExportPicturesAction.ID);
                addToMenu(exportMenu, app, jSeshView, QuickPDFExportAction.ID);
                addToMenu(exportMenu, app, jSeshView,
                                QuickPDFSelectExportFolderAction.ID);

                fileMenu.add(importMenu);
                fileMenu.add(exportMenu);
                fileMenu.addSeparator();
                addToMenu(fileMenu, app, jSeshView, UpdateNewDocumentStyleAction.ID);
                addToMenu(fileMenu, app, jSeshView, ApplySavedStyleAction.ID);
                fileMenu.addSeparator();
                addToMenu(fileMenu, app, jSeshView, EditDocumentPreferencesAction.ID);
                addToMenu(fileMenu, app, jSeshView, EditPaginationAction.ID);

                if (view != null) {
                        JMenu documentFormat;
                        documentFormat = buildFormatMenu(app, jSeshView);
                        fileMenu.add(documentFormat);
                }
                addToMenu(fileMenu, app, jSeshView, NumberSignsAction.ID);
                addToMenu(fileMenu, app, jSeshView, RemoveSignIdsAction.ID);
                fileMenu.addSeparator();
                addToMenu(fileMenu, app, jSeshView, ImportNewSignAction.ID);
                addToMenu(fileMenu, app, jSeshView, AddEmbeddedSignAction.ID);
                addToMenu(fileMenu, app, jSeshView, EmbeddedSignsAction.ID);
                fileMenu.addSeparator(); // maybe not.
                addToMenu(fileMenu, app, jSeshView, TextLibraryAction.ID);
                addToMenu(fileMenu, app, jSeshView, ExportTextLibraryAction.ID);

        }

        /**
         * Build the Menu for document format.
         * <p>
         * This is a rather complex menu, with specific types of buttons (and a
         * button group in one case).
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
                return documentFormat;
        }

        @Override
        public void addFindItems(JMenu m, Application app, View v) {
                super.addFindItems(m, app, v);
                m.add(app.getActionMap(null).get(FindInFolderAction.ID));
        }

        @Override
        public void addOtherEditItems(JMenu editMenu, Application app, View view) {
                // On all windows with a proper menu
                // editMenu.addSeparator(); (no need/too much space)
                // Only on view windows...
                if (view != null) {
                        editMenu.addSeparator();
                        JMenu copyAsMenu = BundleHelper.getInstance().configure(new JMenu(),
                                        "edit.copyAs");
                        ActionMap map = app.getActionMap(view);
                        copyAsMenu.add(map.get(ActionsID.COPY_AS_PDF));
                        copyAsMenu.add(map.get(ActionsID.COPY_AS_RTF));
                        copyAsMenu.add(map.get(ActionsID.COPY_AS_BITMAP));
                        copyAsMenu.add(map.get(ActionsID.COPY_AS_MDC));
                        copyAsMenu.add(map.get(ActionsID.COPY_AS_UNICODE));
                        copyAsMenu.add(map.get(ActionsID.COPY_AS_UNICODE_WITH_FORMAT_CONTROLS));

                        editMenu.add(copyAsMenu);
                        editMenu.addSeparator();
                        JMenu modeMenu = BundleHelper.getInstance().configure(new JMenu(), "edit.modeMenu");

                        modeMenu.add(map.get(ActionsID.SET_MODE_HIEROGLYPHS));
                        modeMenu.add(map.get(ActionsID.SET_MODE_LATIN));
                        modeMenu.add(map.get(ActionsID.SET_MODE_ITALIC));
                        modeMenu.add(map.get(ActionsID.SET_MODE_BOLD));
                        modeMenu.add(map.get(ActionsID.SET_MODE_TRANSLIT));
                        modeMenu.add(map.get(ActionsID.SET_MODE_UPPERCASE_TRANSLIT));
                        modeMenu.add(map.get(ActionsID.SET_MODE_LINENUMBER));

                        editMenu.add(modeMenu);
                        editMenu.add(map.get(ActionsID.CHOOSE_POSSIBILITY));
                        editMenu.addSeparator();
                        editMenu.add(new JCheckBoxMenuItem(map.get(ActionsID.TOGGLE_INNER_CURSOR)));
                        editMenu.addSeparator();
                        ButtonGroup group = new ButtonGroup();
                        boolean isFirst = true;
                        for (String s : SelectCopyPasteConfigurationAction
                                        .getSelectCopyPasteConfigurationActionNames()) {
                                JRadioButtonMenuItem selectConfigButton = new JRadioButtonMenuItem(
                                                map.get(s));
                                group.add(selectConfigButton);
                                editMenu.add(selectConfigButton);
                                selectConfigButton.setSelected(isFirst);
                                isFirst = false;
                        }
                }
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

        /// Builds the submenu for the pictures (`%picture`): inserting one,
        /// editing the one at the cursor, listing those of the document.
        private JMenu buildPictureMenu(Application a, JSeshView v) {
                JMenu pictureMenu = BundleHelper.getInstance().configure(new JMenu(),
                                "text.pictureMenu");
                addToMenu(pictureMenu, a, v, InsertPictureAction.ID);
                addToMenu(pictureMenu, a, v, EditPictureAction.ID);
                addToMenu(pictureMenu, a, v, PicturesAction.ID);
                return pictureMenu;
        }

        /// Builds the submenu for creating zones and changing their settings.
        private JMenu buildZoneMenu(Application a, JSeshView v) {
                JMenu zoneMenu = BundleHelper.getInstance().configure(new JMenu(),
                                "text.zoneMenu");
                addToMenu(zoneMenu, a, v, InsertZoneWithOptionsAction.ID);
                addToMenu(zoneMenu, a, v, InsertFreeZoneAction.ID);
                //addToMenu(zoneMenu, a, v, ActionsID.INSERT_ZONE); the full zone is better.
                addToMenu(zoneMenu, a, v, ActionsID.UNWRAP_ZONE);
                addToMenu(zoneMenu, a, v, EditZoneAction.ID);
                zoneMenu.addSeparator();
                addToMenu(zoneMenu, a, v, ActionsID.SELECT_CURRENT_ZONE);
                addToMenu(zoneMenu, a, v, ActionsID.MOVE_TO_PARENT_ZONE);
                return zoneMenu;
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
                // Stretching the cartouches to the width of their tab cell.
                cartoucheMenu.addSeparator();
                ToggleCartoucheFillAction fillAction = (ToggleCartoucheFillAction) actionMap
                                .get(ToggleCartoucheFillAction.ID);
                cartoucheMenu.add(new JCheckBoxMenuItem(fillAction));
                // Its state depends on the cursor.
                cartoucheMenu.addMenuListener(new MenuListener() {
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

        /// Builds the menu for Ecdotic/Philological marks.
        ///
        /// One submenu per kind of markup, titled with its meaning, holding the
        /// balanced markup (placed around the selection) and the separate start
        /// and end symbols; plus an "arrows" submenu.
        ///
        /// As for [#buildCartoucheMenu(Application, JSeshView)], a grid layout
        /// wouldn't help on macOS, hence the submenus.
        private JMenu buildEcdoticMenu(Application a, JSeshView v) {
                BundleHelper bundle = BundleHelper.getInstance();
                JMenu ecdoticMenu = bundle.configure(new JMenu(), "text.ecdoticMenu");
                ActionMap actionMap = a.getActionMap(v);

                String[] names = AddPhilologicalMarkupAction.philologyActionNames;
                int[] codes = AddPhilologicalMarkupAction.philologyCodes;
                for (int i = 0; i < names.length; i++) {
                        JMenu markupMenu = new JMenu(bundle.getLabel(names[i] + ".ShortDescription"));
                        // Start and end symbols are code * 2 and code * 2 + 1 (see SymbolCodes).
                        addLabelledItem(markupMenu, actionMap.get(names[i]),
                                        "text.ecdoticMenu.enclose.text");
                        addLabelledItem(markupMenu,
                                        actionMap.get(JSeshApplicationModel.INSERT_CODE + (codes[i] * 2)),
                                        "text.ecdoticMenu.start.text");
                        addLabelledItem(markupMenu,
                                        actionMap.get(JSeshApplicationModel.INSERT_CODE + (codes[i] * 2 + 1)),
                                        "text.ecdoticMenu.end.text");
                        ecdoticMenu.add(markupMenu);
                }

                JMenu arrowsMenu = bundle.configure(new JMenu(), "text.ecdoticMenu.arrows");
                for (String s : AdditionalSymbols.ARROWS) {
                        arrowsMenu.add(actionMap.get(JSeshApplicationModel.INSERT_CODE + s));
                }
                ecdoticMenu.addSeparator();
                ecdoticMenu.add(arrowsMenu);
                return ecdoticMenu;
        }

        /// Adds a menu item for an (icon-only) action, with an explicit label.
        private void addLabelledItem(JMenu menu, Action action, String labelKey) {
                JMenuItem item = new JMenuItem(action);
                item.setText(BundleHelper.getInstance().getLabel(labelKey));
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
