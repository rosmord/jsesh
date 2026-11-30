/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.documentview;

import java.awt.Color;
import java.awt.Component;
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

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.actions.text.InsertZoneWithOptionsAction;
import jsesh.jhotdraw.actions.view.ToggleDocumentLayoutAction;
import jsesh.jhotdraw.actions.view.ToggleInspectorAction;
import jsesh.jhotdraw.actions.view.ZoomAction;
import jsesh.jhotdraw.actions.windows.ToggleGlyphPaletteAction;
import jsesh.jhotdraw.commands.FindCommandDialog;
import jsesh.render.draw.MDCIconFactory;
import jsesh.ui.editor.ActionsID;
import jsesh.ui.editor.InputMode;
import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.editor.MDCModelEditionAdapter;
import jsesh.ui.editor.actions.text.EditorCartoucheAction;

/// The commands of the document toolbar (`ui-design.md`, §5): input mode,
/// grouping, colour and shading, cartouche and zone, the layout of the
/// document, zoom, and the inspector and palette.
///
/// They go around the line alignment and arrow key controls already in the
/// toolbar of [JSeshViewComponent]. All the buttons are actions of the view's
/// action map (the ones of the menus), and don't take the focus.
public final class DocumentToolBar {

    /// The scale of the SVG icons: the tallest drawing (1800 units) gets the
    /// height of the MdC icons (30 pixels). All of them share it, so that a sign
    /// has the same size from one icon to the other.
    private static final float SVG_SCALE = 30f / 1800f;

    private final ActionMap map;
    private final MDCIconFactory icons;
    private final BundleHelper bundle = BundleHelper.getInstance();

    private DocumentToolBar(ActionMap map, MDCIconFactory icons) {
        this.map = map;
        this.icons = icons;
    }

    /// Adds the commands to the toolbar of a view.
    ///
    /// @param toolBar the toolbar, which already holds the line alignment and
    ///                arrow key controls, followed by a glue.
    /// @param map     the action map of the view.
    /// @param icons   to draw the MdC icons.
    /// @param editor  the editor (for the input mode).
    public static void install(JToolBar toolBar, ActionMap map, MDCIconFactory icons, JMDCEditor editor) {
        new DocumentToolBar(map, icons).fill(toolBar, editor);
    }

    private void fill(JToolBar toolBar, JMDCEditor editor) {
        int index = 0;
        // On the left: what is used while typing.
        for (Component c : inputModeButtons(editor)) {
            toolBar.add(c, index++);
        }
        toolBar.add(new JToolBar.Separator(), index++);
        index = add(toolBar, index, svgButton(ActionsID.GROUP_HORIZONTAL, "grouph", "toolbar.short.groupHorizontally"));
        index = add(toolBar, index, svgButton(ActionsID.GROUP_VERTICAL, "groupv", "toolbar.short.groupVertically"));
        index = add(toolBar, index, svgButton(ActionsID.GROUP_AS_INSERTION, "lig", "toolbar.short.ligature"));
        index = add(toolBar, index, svgButton(ActionsID.EXPLODE_GROUP, "ungroup", "toolbar.short.explode"));
        toolBar.add(new JToolBar.Separator(), index++);
        index = add(toolBar, index, iconButton(ActionsID.RED_ZONE, null, "toolbar.short.red"));
        index = add(toolBar, index, iconButton(ActionsID.SHADE_ZONE, "A1#1234", "toolbar.short.shade"));
        toolBar.add(new JToolBar.Separator(), index++);
        index = add(toolBar, index, iconButton(EditorCartoucheAction.getSimpleActionName('c'), null,
                "toolbar.short.cartouche"));
        index = add(toolBar, index, iconButton(InsertZoneWithOptionsAction.ID, null, "toolbar.short.zone"));
        toolBar.add(new JToolBar.Separator(), index++);
        // Then the line alignment and the arrow keys (already there).

        // Before the glue: the layout of the whole document.
        int glue = toolBar.getComponentCount() - 1;
        toolBar.add(new JToolBar.Separator(), glue++);
        glue = add(toolBar, glue, toggle(ToggleDocumentLayoutAction.DIRECTION_ID, "toolbar.short.direction"));
        add(toolBar, glue, toggle(ToggleDocumentLayoutAction.ORIENTATION_ID, "toolbar.short.orientation"));

        // On the right: the display.
        add(toolBar, toolBar.getComponentCount(), iconButton(ZoomAction.ZOOM_OUT_ID, null, "toolbar.short.zoomOut"));
        add(toolBar, toolBar.getComponentCount(), iconButton(ZoomAction.ZOOM_IN_ID, null, "toolbar.short.zoomIn"));
        toolBar.addSeparator();
        add(toolBar, toolBar.getComponentCount(), toggle(ToggleInspectorAction.ID, "toolbar.short.inspector"));
        add(toolBar, toolBar.getComponentCount(), toggle(ToggleGlyphPaletteAction.ID, null));
        toolBar.add(Box.createRigidArea(new Dimension(4, 0)));
    }

    private static int add(JToolBar toolBar, int index, AbstractButton button) {
        if (button == null) {
            return index;
        }
        toolBar.add(button, index);
        return index + 1;
    }

    /// The input modes, as a group of toggle buttons which follows the editor.
    private Component[] inputModeButtons(JMDCEditor editor) {
        Map<InputMode, JToggleButton> buttons = new EnumMap<>(InputMode.class);
        ButtonGroup group = new ButtonGroup();
        Object[][] modes = {
                { InputMode.HIEROGLYPHS, ActionsID.SET_MODE_HIEROGLYPHS, "toolbar.short.hieroglyphs", Font.PLAIN },
                { InputMode.LATIN, ActionsID.SET_MODE_LATIN, "toolbar.short.latin", Font.PLAIN },
                { InputMode.ITALIC, ActionsID.SET_MODE_ITALIC, "toolbar.short.italic", Font.ITALIC },
                { InputMode.BOLD, ActionsID.SET_MODE_BOLD, "toolbar.short.bold", Font.BOLD },
                { InputMode.TRANSLITERATION, ActionsID.SET_MODE_TRANSLIT, "toolbar.short.translit", Font.PLAIN },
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
            if (m[0] == InputMode.HIEROGLYPHS) {
                Icon icon = svgIcon("hiero");
                if (icon != null) {
                    b.setText(null);
                    b.setIcon(icon);
                }
            }
            b.setToolTipText(toolTip(action));
            b.setFocusable(false);
            b.addActionListener(e -> {
                action.actionPerformed(new ActionEvent(editor, ActionEvent.ACTION_PERFORMED, (String) m[1]));
                select(buttons, group, editor.getWorkflow().getMode());
            });
            group.add(b);
            buttons.put((InputMode) m[0], b);
        }
        editor.getWorkflow().addMDCModelListener(new MDCModelEditionAdapter() {
            @Override
            public void inputModeChanged(InputMode mode) {
                select(buttons, group, mode);
            }
        });
        select(buttons, group, editor.getWorkflow().getMode());
        return buttons.values().toArray(Component[]::new);
    }

    private static void select(Map<InputMode, JToggleButton> buttons, ButtonGroup group, InputMode mode) {
        InputMode shown = mode == InputMode.UPPERCASE_TRANSLITERATION ? InputMode.TRANSLITERATION : mode;
        JToggleButton b = buttons.get(shown);
        if (b == null) {
            group.clearSelection(); // line numbers.
        } else {
            b.setSelected(true);
        }
    }

    /// A button for an action: an MdC icon, or the action's own icon, or a
    /// short text. The full name and the shortcut are in the tooltip.
    ///
    /// @return null if the action doesn't exist.
    private AbstractButton iconButton(String id, String mdc, String shortKey) {
        Action action = map.get(id);
        if (action == null) {
            return null;
        }
        JButton b = new JButton(action);
        return dress(b, action, mdc, shortKey);
    }

    /// A button for an action, with an SVG icon of the application (or a short
    /// text if the picture is missing).
    ///
    /// @param svg the name of the icon, as for [#svgIcon(String)].
    /// @return null if the action doesn't exist.
    private AbstractButton svgButton(String id, String svg, String shortKey) {
        AbstractButton b = iconButton(id, null, shortKey);
        Icon icon = svgIcon(svg);
        if (b != null && icon != null) {
            b.setText(null);
            b.setIcon(icon);
        }
        return b;
    }

    /// An SVG icon of the application, adapted to the theme.
    ///
    /// @param svg the name of the file in `/jsesh/jhotdraw/icons`, without
    ///            extension.
    /// @return null if the picture is missing.
    private static Icon svgIcon(String svg) {
        URL url = DocumentToolBar.class.getResource("/jsesh/jhotdraw/icons/" + svg + ".svg");
        if (url == null) {
            return null;
        }
        // FlatLaf greys the icon by itself when the button is disabled.
        FlatSVGIcon icon = new FlatSVGIcon(url).derive(SVG_SCALE);
        if (ThemeColors.isDarkTheme()) {
            // Only the black parts need to change. FlatLaf adapts the
            // colors of its own icon palette (grey, green...) by itself.
            icon.setColorFilter(new FlatSVGIcon.ColorFilter(
                    color -> Color.BLACK.equals(color) ? ThemeColors.inkColor() : color));
        }
        return icon;
    }

    /// A toggle button for an action with a selected state.
    private AbstractButton toggle(String id, String shortKey) {
        Action action = map.get(id);
        if (action == null) {
            return null;
        }
        return dress(new JToggleButton(action), action, null, shortKey);
    }

    private AbstractButton dress(AbstractButton b, Action action, String mdc, String shortKey) {
        b.setFocusable(false);
        b.setToolTipText(toolTip(action));
        Icon icon = mdc == null ? (Icon) action.getValue(Action.SMALL_ICON) : mdcIcon(mdc);
        if (icon != null) {
            b.setHideActionText(true);
            b.setIcon(icon);
        } else if (shortKey != null) {
            b.setHideActionText(true);
            b.setText(bundle.getLabel(shortKey));
        }
        return b;
    }

    private Icon mdcIcon(String mdc) {
        try {
            return icons == null ? null : icons.buildImage(mdc);
        } catch (RuntimeException e) {
            return null;
        }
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
