/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.documentview;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.net.URL;
import java.util.EnumMap;
import java.util.Map;

import javax.swing.AbstractButton;
import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.KeyStroke;

import com.formdev.flatlaf.extras.FlatSVGIcon;

import jsesh.utils.swing.ThemeColors;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.actions.edit.InsertNextLineNumberAction;
import jsesh.appli.actions.text.NewZoneAction;
import jsesh.appli.actions.text.InsertPictureAction;
import jsesh.appli.actions.text.RotateZoneAction;
import jsesh.appli.actions.view.ToggleFreeMoveModeAction;
import jsesh.appli.actions.view.ToggleZoneLimitsAction;
import jsesh.appli.actions.view.ZoomAction;
import jsesh.appli.actions.windows.ToggleGlyphPaletteAction;
import jsesh.appli.commands.FindCommandDialog;
import jsesh.ui.editor.ActionsID;
import jsesh.ui.editor.InputMode;
import jsesh.ui.editor.Typing;
import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.editor.TypingListener;

/// The commands of the document toolbar (`ui-design.md`, §5): input mode,
/// grouping, line numbers, zoom and the hieroglyphic palette.
///
/// The toolbar is deliberately short: the other commands are in the menus.
///
/// It has two parts (see [JSeshViewComponent]), on one row or, in a narrow
/// window, one under the other:
///
/// - the editing part: input mode (line numbers included) and grouping;
/// - the layout part, which already holds the line alignment and arrow key
///   controls: the display (zoom, palette) is added on the right.
///
/// All the buttons are actions of the view's action map (the ones of the
/// menus), and don't take the focus.
public final class DocumentToolBar {

    /// The scale of the SVG icons: the tallest drawing (1800 units) gets the
    /// height of the MdC icons (30 pixels). All of them share it, so that a sign
    /// has the same size from one icon to the other.
    private static final float SVG_SCALE = 30f / 1800f;

    /// The size, in pixels, of the icons drawn on a 24-unit grid (Material
    /// icons, dark grey), which can't use [#SVG_SCALE].
    private static final int MATERIAL_ICON_SIZE = 24;

    /// The grey of the Material icons.
    private static final Color MATERIAL_INK = new Color(0x1f1f1f);

    private final ActionMap map;
    private final BundleHelper bundle = BundleHelper.getInstance();

    private DocumentToolBar(ActionMap map) {
        this.map = map;
    }

    /// Adds the commands to the toolbar of a view.
    ///
    /// @param editingToolBar the first part of the toolbar, empty.
    /// @param layoutToolBar  the second part, which already holds the line
    ///                       alignment and arrow key controls, followed by a
    ///                       glue.
    /// @param map            the action map of the view.
    /// @param editor         the editor (for the input mode).
    public static void install(JToolBar editingToolBar, JToolBar layoutToolBar, ActionMap map, JMDCEditor editor) {
        new DocumentToolBar(map).fill(editingToolBar, layoutToolBar, editor);
    }

    /// Adds the commands for free placement zones to their part of the toolbar:
    /// the free move mode, the rotation of the current zone, and the creation
    /// of a free zone or a picture.
    ///
    /// @param freeZoneToolBar the part of the toolbar, empty.
    /// @param map             the action map of the view.
    public static void installFreeZoneTools(JToolBar freeZoneToolBar, ActionMap map) {
        DocumentToolBar bar = new DocumentToolBar(map);
        add(freeZoneToolBar, bar.shortToggle(ToggleFreeMoveModeAction.ID, "freemove", "toolbar.short.freeMove"));
        AbstractButton visibility = bar.shortToggle(ToggleZoneLimitsAction.ID, "visibility_off", MATERIAL_ICON_SIZE,
                "toolbar.short.zoneLimits");
        if (visibility != null) {
            // Selected: the zones are shown ("eye"); otherwise, crossed-out eye.
            Icon on = svgIcon("visibility", MATERIAL_ICON_SIZE);
            if (on != null) {
                visibility.setSelectedIcon(on);
            }
        }
        freeZoneToolBar.addSeparator();
        add(freeZoneToolBar, bar.svgButton(RotateZoneAction.LEFT_ID, "rotateleft", MATERIAL_ICON_SIZE,
                "toolbar.short.rotateLeft"));
        add(freeZoneToolBar, bar.svgButton(RotateZoneAction.RIGHT_ID, "rotateright", MATERIAL_ICON_SIZE,
                "toolbar.short.rotateRight"));
        freeZoneToolBar.addSeparator();
        add(freeZoneToolBar, bar.svgButton(NewZoneAction.ID, "newzone", "toolbar.short.newFreeZone"));
        add(freeZoneToolBar, bar.iconButton(InsertPictureAction.ID, "toolbar.short.picture"));
        freeZoneToolBar.addSeparator();
        add(freeZoneToolBar, visibility);
    }

    /// A toggle button for an action, with an SVG icon (or a short text if the
    /// picture is missing).
    private AbstractButton shortToggle(String id, String svg, String shortKey) {
        return shortToggle(id, svg, 0, shortKey);
    }

    /// As [#shortToggle(String, String, String)], for an icon with its own size.
    private AbstractButton shortToggle(String id, String svg, int size, String shortKey) {
        Action action = map.get(id);
        if (action == null) {
            return null;
        }
        JToggleButton b = new JToggleButton(action);
        dress(b, action, shortKey);
        Icon icon = svgIcon(svg, size);
        if (icon != null) {
            b.setText(null);
            b.setIcon(icon);
        }
        return b;
    }

    private void fill(JToolBar editingToolBar, JToolBar layoutToolBar, JMDCEditor editor) {
        // First part: what is used while typing.
        for (JToggleButton b : inputModeButtons(editor).values()) {
            editingToolBar.add(b);
        }
        editingToolBar.addSeparator();
        add(editingToolBar, svgButton(ActionsID.GROUP_HORIZONTAL, "grouph", "toolbar.short.groupHorizontally"));
        add(editingToolBar, svgButton(ActionsID.GROUP_VERTICAL, "groupv", "toolbar.short.groupVertically"));
        add(editingToolBar, svgButton(ActionsID.GROUP_AS_INSERTION, "lig", "toolbar.short.ligature"));
        add(editingToolBar, svgButton(ActionsID.EXPLODE_GROUP, "ungroup", "toolbar.short.explode"));

        // Second part: the line alignment and the arrow keys (already there),
        // then, on the right, after the glue: the display.
        add(layoutToolBar, iconButton(ZoomAction.ZOOM_OUT_ID, "toolbar.short.zoomOut"));
        add(layoutToolBar, iconButton(ZoomAction.ZOOM_IN_ID, "toolbar.short.zoomIn"));
        layoutToolBar.addSeparator();
        add(layoutToolBar, toggle(ToggleGlyphPaletteAction.ID));
        layoutToolBar.add(Box.createRigidArea(new Dimension(4, 0)));
    }

    private static void add(JToolBar toolBar, AbstractButton button) {
        add(toolBar, toolBar.getComponentCount(), button);
    }

    private static int add(JToolBar toolBar, int index, AbstractButton button) {
        if (button == null) {
            return index;
        }
        toolBar.add(button, index);
        return index + 1;
    }

    /// The input modes, as a group of toggle buttons which follows the editor
    /// (line numbers included).
    ///
    /// A second click on the line number button, when this mode is already
    /// selected, inserts the next line number ([InsertNextLineNumberAction]).
    /// A second click on the latin, italic or bold button, when this mode is
    /// already selected, gives its style to the alphabetic text in the selection
    /// ([Typing#restyleSelection(InputMode)]).
    private Map<InputMode, JToggleButton> inputModeButtons(JMDCEditor editor) {
        Map<InputMode, JToggleButton> buttons = new EnumMap<>(InputMode.class);
        ButtonGroup group = new ButtonGroup();
        Object[][] modes = {
                { InputMode.HIEROGLYPHS, ActionsID.SET_MODE_HIEROGLYPHS, "toolbar.short.hieroglyphs", Font.PLAIN },
                { InputMode.LATIN, ActionsID.SET_MODE_LATIN, "toolbar.short.latin", Font.PLAIN },
                { InputMode.ITALIC, ActionsID.SET_MODE_ITALIC, "toolbar.short.italic", Font.ITALIC },
                { InputMode.BOLD, ActionsID.SET_MODE_BOLD, "toolbar.short.bold", Font.BOLD },
                { InputMode.TRANSLITERATION, ActionsID.SET_MODE_TRANSLIT, "toolbar.short.translit", Font.PLAIN },
                { InputMode.LINE_NUMBER, ActionsID.SET_MODE_LINENUMBER, "toolbar.short.lineNumbers", Font.PLAIN },
        };
        for (Object[] m : modes) {
            Action action = map.get((String) m[1]);
            if (action == null) {
                continue;
            }
            JToggleButton b = new JToggleButton();
            b.setText(bundle.getLabel((String) m[2]));
            b.setFont(b.getFont().deriveFont((Integer) m[3]));
            if (m[0] == InputMode.ITALIC) {
                // Without serifs, an italic capital I looks like a slash. The
                // serif font is also a bit smaller, hence the extra points.
                b.setFont(new Font(Font.SERIF, Font.ITALIC, b.getFont().getSize() + 2));
            }
            String svg = switch ((InputMode) m[0]) {
                case HIEROGLYPHS -> "hiero";
                case LINE_NUMBER -> "linenumber";
                default -> null;
            };
            if (svg != null) {
                Icon icon = svgIcon(svg);
                if (icon != null) {
                    b.setText(null);
                    b.setIcon(icon);
                }
            }
            Action next = m[0] == InputMode.LINE_NUMBER ? map.get(InsertNextLineNumberAction.ID) : null;
            boolean textStyle = m[0] == InputMode.LATIN || m[0] == InputMode.ITALIC || m[0] == InputMode.BOLD;
            if (textStyle) {
                b.setToolTipText("<html>" + toolTip(action) + "<br>"
                        + bundle.getLabel("toolbar.textStyle.secondClick") + "</html>");
            } else if (next == null) {
                b.setToolTipText(toolTip(action));
            } else {
                b.setToolTipText("<html>" + toolTip(action) + "<br>"
                        + bundle.getLabel("toolbar.lineNumbers.secondClick") + " " + toolTip(next) + "</html>");
            }
            b.setFocusable(false);
            InputMode buttonMode = (InputMode) m[0];
            b.addActionListener(e -> {
                Typing typing = editor.getWorkflow().typing();
                if (typing.getMode() == buttonMode && typing.canRestyleSelection(buttonMode)) {
                    typing.restyleSelection(buttonMode);
                } else if (next != null && typing.getMode() == InputMode.LINE_NUMBER) {
                    next.actionPerformed(new ActionEvent(editor, ActionEvent.ACTION_PERFORMED, InsertNextLineNumberAction.ID));
                } else {
                    action.actionPerformed(new ActionEvent(editor, ActionEvent.ACTION_PERFORMED, (String) m[1]));
                }
                select(buttons, group, editor.getWorkflow().typing().getMode());
            });
            group.add(b);
            buttons.put((InputMode) m[0], b);
        }
        editor.getWorkflow().typing().addTypingListener(new TypingListener() {
            @Override
            public void inputModeChanged(InputMode mode) {
                select(buttons, group, mode);
            }
        });
        select(buttons, group, editor.getWorkflow().typing().getMode());
        return buttons;
    }

    private static void select(Map<InputMode, JToggleButton> buttons, ButtonGroup group, InputMode mode) {
        InputMode shown = mode == InputMode.UPPERCASE_TRANSLITERATION ? InputMode.TRANSLITERATION : mode;
        JToggleButton b = buttons.get(shown);
        if (b == null) {
            group.clearSelection();
        } else {
            b.setSelected(true);
        }
    }

    /// A button for an action: the action's own icon, or a short text. The
    /// full name and the shortcut are in the tooltip.
    ///
    /// @return null if the action doesn't exist.
    private AbstractButton iconButton(String id, String shortKey) {
        Action action = map.get(id);
        if (action == null) {
            return null;
        }
        return dress(new JButton(action), action, shortKey);
    }

    /// A button for an action, with an SVG icon of the application (or a short
    /// text if the picture is missing).
    ///
    /// @param svg the name of the icon, as for [#svgIcon(String)].
    /// @return null if the action doesn't exist.
    private AbstractButton svgButton(String id, String svg, String shortKey) {
        return svgButton(id, svg, 0, shortKey);
    }

    /// As [#svgButton(String, String, String)], for an icon with its own size.
    ///
    /// @param size the width and height of the icon in pixels, or 0 to scale it
    ///             as the other icons ([#SVG_SCALE]).
    private AbstractButton svgButton(String id, String svg, int size, String shortKey) {
        AbstractButton b = iconButton(id, shortKey);
        Icon icon = svgIcon(svg, size);
        if (b != null && icon != null) {
            b.setText(null);
            b.setIcon(icon);
        }
        return b;
    }

    /// An SVG icon of the application, adapted to the theme.
    ///
    /// @param svg the name of the file in `/jsesh/appli/icons`, without
    ///            extension.
    /// @return null if the picture is missing.
    private static Icon svgIcon(String svg) {
        return svgIcon(svg, 0);
    }

    /// As [#svgIcon(String)], with a given size.
    ///
    /// @param size the width and height in pixels, or 0 to scale the icon as the
    ///             other icons ([#SVG_SCALE]).
    private static Icon svgIcon(String svg, int size) {
        URL url = DocumentToolBar.class.getResource("/jsesh/appli/icons/" + svg + ".svg");
        if (url == null) {
            return null;
        }
        // FlatLaf greys the icon by itself when the button is disabled.
        FlatSVGIcon icon = size > 0 ? new FlatSVGIcon(url).derive(size, size) : new FlatSVGIcon(url).derive(SVG_SCALE);
        if (ThemeColors.isDarkTheme()) {
            // Only the black parts need to change. FlatLaf adapts the
            // colors of its own icon palette (grey, green...) by itself.
            icon.setColorFilter(new FlatSVGIcon.ColorFilter(
                    color -> Color.BLACK.equals(color) || MATERIAL_INK.equals(color) ? ThemeColors.inkColor() : color));
        }
        return icon;
    }

    /// A toggle button for an action with a selected state, with the action's
    /// icon or name.
    ///
    /// @return null if the action doesn't exist.
    private AbstractButton toggle(String id) {
        Action action = map.get(id);
        if (action == null) {
            return null;
        }
        return dress(new JToggleButton(action), action, null);
    }

    private AbstractButton dress(AbstractButton b, Action action, String shortKey) {
        b.setFocusable(false);
        b.setToolTipText(toolTip(action));
        Icon icon = (Icon) action.getValue(Action.SMALL_ICON);
        if (icon != null) {
            b.setHideActionText(true);
            b.setIcon(icon);
        } else if (shortKey != null) {
            b.setHideActionText(true);
            b.setText(bundle.getLabel(shortKey));
        }
        return b;
    }

    /// The name of the action, and its shortcut if any.
    private static String toolTip(Action action) {
        String name = action.getValue(Action.NAME) instanceof String s ? s : "";
        if (action.getValue(Action.ACCELERATOR_KEY) instanceof KeyStroke k) {
            return name + "  (" + FindCommandDialog.shortcutText(k) + ")";
        }
        return name;
    }
}
