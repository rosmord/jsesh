/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.commands;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import javax.swing.ActionMap;
import javax.swing.JMenuBar;

import jsesh.appli.JSeshApplicationModel;
import jsesh.appli.actions.JSeshApplicationActionsID;
import jsesh.appli.actions.edit.AddToGlossaryAction;
import jsesh.appli.actions.edit.NumberSignsAction;
import jsesh.appli.actions.edit.RemoveSignIdsAction;
import jsesh.appli.actions.edit.SelectCopyPasteConfigurationAction;
import jsesh.appli.actions.file.DocumentResourcesAction;
import jsesh.appli.actions.file.DocumentSettingsAction;
import jsesh.appli.actions.file.ExportAsBitmapAction;
import jsesh.appli.actions.file.ExportAsHTMLAction;
import jsesh.appli.actions.file.ExportAsPDFAction;
import jsesh.appli.actions.file.ExportAsRTFAction;
import jsesh.appli.actions.file.ExportDialogAction;
import jsesh.appli.actions.file.ExportEmbeddedSignsAction;
import jsesh.appli.actions.file.ExportPicturesAction;
import jsesh.appli.actions.file.ImportNewSignAction;
import jsesh.appli.actions.file.QuickPDFExportAction;
import jsesh.appli.actions.file.QuickPDFSelectExportFolderAction;
import jsesh.appli.actions.text.AddEmbeddedSignAction;
import jsesh.appli.actions.text.EditGroupAction;
import jsesh.appli.actions.text.EditMarginNoteAction;
import jsesh.appli.actions.text.EditZoneAction;
import jsesh.appli.actions.text.InsertMarginNoteAction;
import jsesh.appli.actions.text.InsertZoneWithOptionsAction;
import jsesh.appli.actions.text.ToggleCartoucheFillAction;
import jsesh.appli.actions.text.SetCartoucheHwtSquareAction;
import jsesh.appli.actions.text.ToggleCartoucheKernAction;
import jsesh.appli.actions.view.ToggleKerningMarksAction;
import jsesh.appli.actions.view.ToggleLineBreakMarksAction;
import jsesh.appli.actions.view.TogglePageLimitsAction;
import jsesh.appli.actions.view.ToggleTabsAction;
import jsesh.appli.actions.view.ToggleZoneLimitsAction;
import jsesh.appli.constants.AdditionalSymbols;
import jsesh.resources.JSeshMessages;
import jsesh.ui.editor.ActionsID;
import jsesh.ui.editor.actions.group.CenterGroupAction;
import jsesh.ui.editor.actions.sign.EditorSignRotationAction;
import jsesh.ui.editor.actions.sign.EditorSignSizeAction;
import jsesh.ui.editor.actions.text.AddPhilologicalMarkupAction;
import jsesh.ui.editor.actions.text.EditorCartoucheAction;
import jsesh.ui.editor.actions.text.EditorShadeAction;
import jsesh.ui.editor.actions.text.EditorSignShadeAction;

/// Where the commands were in the menus of JSesh 7, before the reorganisation
/// of 2026 (`00_Documents/documentation/ui-design.md`, §9).
///
/// It is used twice:
///
/// - *Find Command…* also searches the former paths, so that a long-time
///   user who types "sign rotation" finds *Format ▸ Rotation*;
/// - *Help ▸ Where Did My Menu Go?* lists the former paths with the current
///   ones ([MenuChangesPage]).
///
/// Only the former paths are written in the labels (`menuHistory.*` keys).
/// The current places are read from the menu bar, so they can't get out of
/// date.
public final class MenuHistory {

    /// One line of the table: a former menu entry (or a group of entries),
    /// and the commands it has become.
    ///
    /// @param key      the label of the former path is `menuHistory.<key>`.
    /// @param ids      the actions concerned.
    /// @param perItem  if true, the label only holds the former menus, and
    ///                 each action is a line of its own, with its label
    ///                 added ("Group Manipulation ▸ Group Horizontally").
    /// @param targetId for a command which is now in a dialog, the id of the
    ///                 menu command which opens it; null otherwise.
    /// @param tabKey   the label of the tab of this dialog, or null.
    public record Move(String key, List<String> ids, boolean perItem, String targetId, String tabKey) {

        /// The former path, as written in the labels.
        public String formerPath() {
            return JSeshMessages.getString("menuHistory." + key);
        }
    }

    /// A line of the *Where Did My Menu Go?* table.
    ///
    /// @param formerPath where the command was.
    /// @param now        where it is now, or null if it isn't in this window.
    public record Line(String formerPath, String now) {
    }

    private static final String SETTINGS = DocumentSettingsAction.ID;
    private static final String RESOURCES = DocumentResourcesAction.ID;
    private static final String EXPORT = ExportDialogAction.ID;

    private static final List<Move> MOVES = buildMoves();

    private MenuHistory() {
    }

    public static List<Move> moves() {
        return MOVES;
    }

    /// The actions which are no longer in the menus, but which Find Command
    /// still lists, each with the menu command which gives access to it.
    ///
    /// The other commands which left the menus (Document Properties,
    /// Pagination, Set as Model...) no longer exist: their dialog has become a
    /// tab of a larger one, which Find Command finds through the former paths.
    static final String[][] OUT_OF_MENUS = {
            { ExportAsPDFAction.ID, EXPORT },
            { ExportAsRTFAction.ID, EXPORT },
            { ExportAsHTMLAction.ID, EXPORT },
            { ExportAsBitmapAction.ID, EXPORT },
            { JSeshApplicationActionsID.EXPORT_SVG, EXPORT },
            { JSeshApplicationActionsID.EXPORT_EPS, EXPORT },
            { JSeshApplicationActionsID.EXPORT_EMF, EXPORT },
            { JSeshApplicationActionsID.EXPORT_WMF, EXPORT },
            { JSeshApplicationActionsID.EXPORT_MACPICT, EXPORT },
            { QuickPDFSelectExportFolderAction.ID, EXPORT },
            { AddEmbeddedSignAction.ID, RESOURCES },
            { ExportEmbeddedSignsAction.ID, RESOURCES },
            { ExportPicturesAction.ID, RESOURCES },
            { ImportNewSignAction.ID, RESOURCES },
            { NumberSignsAction.ID, RESOURCES },
            { RemoveSignIdsAction.ID, RESOURCES },
    };

    private static List<Move> buildMoves() {
        List<Move> m = new ArrayList<>();
        // File.
        m.add(target("exportBitmap", EXPORT, null, ExportAsBitmapAction.ID));
        m.add(target("exportFormats", EXPORT, null, ExportAsPDFAction.ID, ExportAsRTFAction.ID,
                ExportAsHTMLAction.ID, JSeshApplicationActionsID.EXPORT_SVG, JSeshApplicationActionsID.EXPORT_EPS,
                JSeshApplicationActionsID.EXPORT_EMF, JSeshApplicationActionsID.EXPORT_WMF,
                JSeshApplicationActionsID.EXPORT_MACPICT));
        m.add(group("quickPdfExport", QuickPDFExportAction.ID));
        m.add(target("quickPdfFolder", EXPORT, null, QuickPDFSelectExportFolderAction.ID));
        m.add(target("exportEmbeddedSigns", RESOURCES, "documentResources.tab.signs", ExportEmbeddedSignsAction.ID));
        m.add(target("documentProperties", SETTINGS, "documentSettings.tab.layout"));
        m.add(target("formatOrientation", SETTINGS, "documentSettings.tab.layout"));
        m.add(target("formatDirection", SETTINGS, "documentSettings.tab.layout"));
        m.add(target("centerSmallSigns", SETTINGS, "documentSettings.tab.layout"));
        m.add(target("pagination", SETTINGS, "documentSettings.tab.pages"));
        m.add(target("setAsModel", SETTINGS, "documentSettings.tab.model"));
        m.add(target("applyModel", SETTINGS, "documentSettings.tab.model"));
        m.add(target("embeddedSigns", RESOURCES, "documentResources.tab.signs"));
        m.add(target("addEmbeddedSign", RESOURCES, "documentResources.tab.signs", AddEmbeddedSignAction.ID));
        m.add(target("importNewSign", RESOURCES, "documentResources.tab.signs", ImportNewSignAction.ID));
        m.add(target("signIds", RESOURCES, "documentResources.tab.signIds", NumberSignsAction.ID,
                RemoveSignIdsAction.ID));
        // Edit.
        m.add(group("editMode", ActionsID.SET_MODE_HIEROGLYPHS, ActionsID.SET_MODE_LATIN, ActionsID.SET_MODE_ITALIC,
                ActionsID.SET_MODE_BOLD, ActionsID.SET_MODE_TRANSLIT, ActionsID.SET_MODE_UPPERCASE_TRANSLIT,
                ActionsID.SET_MODE_LINENUMBER));
        m.add(perItem("edit", ActionsID.CHOOSE_POSSIBILITY, ActionsID.TOGGLE_INNER_CURSOR));
        m.add(group("copySize", SelectCopyPasteConfigurationAction.getSelectCopyPasteConfigurationActionNames()));
        // View.
        m.add(group("viewMarks", ToggleKerningMarksAction.ID, ToggleLineBreakMarksAction.ID,
                ToggleZoneLimitsAction.ID, ToggleTabsAction.ID, TogglePageLimitsAction.ID));
        // Insert.
        m.add(group("shadingSymbols", JSeshApplicationActionsID.INSERT_FULL_SHADING,
                JSeshApplicationActionsID.INSERT_HORIZONTAL_SHADING, JSeshApplicationActionsID.INSERT_VERTICAL_SHADING,
                JSeshApplicationActionsID.INSERT_QUARTER_SHADING));
        m.add(group("kerning", JSeshApplicationActionsID.INSERT_HORIZONTAL_KERNING,
                JSeshApplicationActionsID.INSERT_VERTICAL_KERNING));
        // Group Manipulation (the former "Text" menu).
        m.add(perItem("text", ActionsID.GROUP_HORIZONTAL, ActionsID.GROUP_VERTICAL, ActionsID.GROUP_AS_INSERTION,
                ActionsID.GROUP_AS_STACK, ActionsID.EXPLODE_GROUP, CenterGroupAction.ID, EditGroupAction.ID));
        m.add(group("legacyLigatures", ActionsID.LIGATURE_ELEMENTS, ActionsID.LIGATURE_GROUP_WITH_GLYPH,
                ActionsID.LIGATURE_GLYPH_WITH_GROUP));
        m.add(perItem("textZone", InsertZoneWithOptionsAction.ID, InsertMarginNoteAction.ID,
                EditZoneAction.ID, EditMarginNoteAction.ID, ActionsID.UNWRAP_ZONE,
                ActionsID.SELECT_CURRENT_ZONE, ActionsID.MOVE_TO_PARENT_ZONE));
        m.add(perItem("text", ActionsID.SHADE_ZONE, ActionsID.UNSHADE_ZONE, ActionsID.RED_ZONE, ActionsID.BLACK_ZONE));
        m.add(group("groupShading", EditorShadeAction.getActionNames().toArray(String[]::new)));
        m.add(group("cartouches", cartoucheIds()));
        m.add(perItem("textCartouches", ToggleCartoucheFillAction.ID, ToggleCartoucheKernAction.ID));
        m.add(group("cartoucheHwtSquare", SetCartoucheHwtSquareAction.allIds().toArray(String[]::new)));
        m.add(group("philologyAround", AddPhilologicalMarkupAction.philologyActionNames));
        m.add(group("philologyMarkers", philologyMarkerIds()));
        m.add(perItem("text", AddToGlossaryAction.ID));
        // Sign.
        m.add(perItem("sign", ActionsID.REVERSE_SIGN));
        m.add(group("signSize", EditorSignSizeAction.actionNames));
        m.add(group("signRotation", EditorSignRotationAction.getActionNames().toArray(String[]::new)));
        m.add(group("signShading", EditorSignShadeAction.getActionNames().toArray(String[]::new)));
        m.add(perItem("sign", ActionsID.TOGGLE_SIGN_IS_RED, ActionsID.TOGGLE_SIGN_IS_WIDE,
                ActionsID.TOGGLE_DETERMINATIVE_SIGN, ActionsID.TOGGLE_IGNORED_SIGN, ActionsID.SIGN_IS_INSIDE_WORD, ActionsID.SIGN_IS_WORD_END,
                ActionsID.SIGN_IS_SENTENCE_END, ActionsID.TOGGLE_GRAMMAR));
        return List.copyOf(m);
    }

    private static Move group(String key, String... ids) {
        return new Move(key, List.of(ids), false, null, null);
    }

    private static Move perItem(String key, String... ids) {
        return new Move(key, List.of(ids), true, null, null);
    }

    private static Move target(String key, String targetId, String tabKey, String... ids) {
        return new Move(key, List.of(ids), false, targetId, tabKey);
    }

    private static String[] cartoucheIds() {
        List<String> ids = new ArrayList<>();
        for (char type : EditorCartoucheAction.getTypes()) {
            ids.add(EditorCartoucheAction.getSimpleActionName(type));
            ids.addAll(EditorCartoucheAction.getVariantActionNames(type));
        }
        return ids.toArray(String[]::new);
    }

    private static String[] philologyMarkerIds() {
        Stream<String> codes = Arrays.stream(AddPhilologicalMarkupAction.philologyCodes)
                .flatMap(c -> IntStream.of(c * 2, c * 2 + 1))
                .mapToObj(c -> JSeshApplicationModel.INSERT_CODE + c);
        Stream<String> arrows = Arrays.stream(AdditionalSymbols.ARROWS)
                .map(s -> JSeshApplicationModel.INSERT_CODE + s);
        return Stream.concat(codes, arrows).toArray(String[]::new);
    }

    /// All the commands of a document window: its menu items, then the
    /// actions of [#OUT_OF_MENUS], with their former paths and keywords.
    ///
    /// @param menuBar the menu bar of the window (may be null).
    /// @param map     the action map of its view.
    public static CommandCollector collect(JMenuBar menuBar, ActionMap map) {
        CommandCollector commands = new CommandCollector(CommandCollector.idsOf(map)).addMenuBar(menuBar);
        for (String[] entry : OUT_OF_MENUS) {
            commands.addOutOfMenus(map, entry[0], entry[1]);
        }
        annotate(commands);
        return commands;
    }

    /// Adds to the commands their former paths, and their keywords
    /// (`<id>.keywords` labels).
    public static void annotate(CommandCollector commands) {
        for (Move move : MOVES) {
            for (String id : move.ids()) {
                for (Command c : commands.findAll(id)) {
                    c.addFormerPath(formerPath(move, c));
                }
            }
            if (move.targetId() != null) {
                for (Command c : commands.findAll(move.targetId())) {
                    c.addFormerPath(move.formerPath());
                }
            }
        }
        ResourceBundle labels = ResourceBundle.getBundle(JSeshMessages.getBundleName());
        for (Command c : commands.commands()) {
            if (c.id() != null && labels.containsKey(c.id() + ".keywords")) {
                c.setKeywords(labels.getString(c.id() + ".keywords"));
            }
        }
    }

    private static String formerPath(Move move, Command c) {
        return move.perItem() ? move.formerPath() + Command.PATH_SEPARATOR + c.label() : move.formerPath();
    }

    /// The lines of the *Where Did My Menu Go?* table, in the order of the
    /// former menus.
    ///
    /// @param commands the commands of the current window, annotated or not.
    public static List<Line> lines(CommandCollector commands) {
        List<Line> lines = new ArrayList<>();
        for (Move move : MOVES) {
            if (move.perItem()) {
                for (String id : move.ids()) {
                    commands.find(id).ifPresent(c -> lines.add(new Line(formerPath(move, c), c.fullPath())));
                }
            } else {
                lines.add(new Line(move.formerPath(), currentPlace(move, commands).orElse(null)));
            }
        }
        return lines;
    }

    /// Where the commands of a line are now: the dialog and tab which hold
    /// them, or the menu item, or the menu which holds all of them.
    static Optional<String> currentPlace(Move move, CommandCollector commands) {
        if (move.targetId() != null) {
            return commands.find(move.targetId()).map(c -> move.tabKey() == null ? c.fullPath()
                    : c.fullPath() + Command.PATH_SEPARATOR + JSeshMessages.getString(move.tabKey()));
        }
        List<Command> found = move.ids().stream()
                .flatMap(id -> commands.find(id).stream())
                .filter(Command::isInMenus)
                .toList();
        if (found.isEmpty()) {
            return Optional.empty();
        }
        if (found.size() == 1) {
            return Optional.of(found.get(0).fullPath());
        }
        Set<List<String>> paths = new LinkedHashSet<>();
        found.forEach(c -> paths.add(c.path()));
        List<String> common = commonPrefix(paths);
        return Optional.of(String.join(Command.PATH_SEPARATOR, common));
    }

    private static List<String> commonPrefix(Set<List<String>> paths) {
        List<String> first = paths.iterator().next();
        int n = first.size();
        for (List<String> p : paths) {
            int i = 0;
            while (i < n && i < p.size() && p.get(i).equals(first.get(i))) {
                i++;
            }
            n = i;
        }
        return first.subList(0, n);
    }
}
