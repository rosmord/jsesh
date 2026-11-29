/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.documentview;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;

import javax.swing.AbstractButton;
import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.Scrollable;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import org.jhotdraw_7_6.app.Application;
import org.jhotdraw_7_6.app.View;

import jsesh.jhotdraw.JSeshApplicationModel;
import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.actions.text.EditGroupAction;
import jsesh.jhotdraw.actions.text.EditZoneAction;
import jsesh.jhotdraw.actions.text.ToggleCartoucheFillAction;
import jsesh.jhotdraw.constants.AdditionalSymbols;
import jsesh.jhotdraw.dialogs.ZoneParametersPanel;
import jsesh.model.Zone;
import jsesh.model.ZoneParameters;
import jsesh.ui.editor.ActionsID;
import jsesh.ui.editor.JMDCEditor;
import jsesh.ui.editor.JMDCEditorWorkflow;
import jsesh.ui.editor.MDCModelEditionAdapter;
import jsesh.ui.editor.actions.group.CenterGroupAction;
import jsesh.ui.editor.actions.sign.EditorSignRotationAction;
import jsesh.ui.editor.actions.sign.EditorSignSizeAction;
import jsesh.ui.editor.actions.text.AddPhilologicalMarkupAction;
import jsesh.ui.editor.actions.text.EditorCartoucheAction;
import jsesh.ui.editor.actions.text.EditorShadeAction;
import jsesh.ui.editor.actions.text.EditorSignShadeAction;
import jsesh.document.caret.MDCCaret;
import jsesh.model.operations.ModelOperation;
import net.miginfocom.swing.MigLayout;

/// The inspector: a panel on the right of the editor (*View ▸ Inspector*),
/// whose sections follow what the commands would act on (the selection, or
/// the item before the cursor).
///
/// - **Sign** and **Group**, when there is a sign: size, rotation, flags,
///   colour, shading...;
/// - **Zone**, in a zone: its settings, edited in place, with Apply;
/// - **Cartouches** and **Philological markup**: grids of icons, always there,
///   which replace the long submenus.
///
/// Every button calls an action of the view's action map, the same object as
/// in the menus: nothing is done here which can't be done from the menus.
/// The buttons don't take the focus, so that typing goes on in the editor.
/// A section can be folded by a click on its title.
public final class InspectorPanel extends JPanel implements Scrollable {

    /// A titled part of the inspector, shown only when it applies.
    private final class Section {
        final String titleKey;
        final JPanel panel = new JPanel(new MigLayout("wrap 1, fillx, insets 0 0 6 0, gap 0 3", "[grow, fill]"));
        final JLabel title = new JLabel();
        final JPanel content;
        final BooleanSupplier applies;

        Section(String titleKey, JPanel content, BooleanSupplier applies) {
            this.titleKey = titleKey;
            this.content = content;
            this.applies = applies;
            String text = BundleHelper.getInstance().getLabel(titleKey);
            title.setFont(title.getFont().deriveFont(Font.BOLD));
            title.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            title.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    content.setVisible(!content.isVisible());
                    updateTitle(text);
                    InspectorPanel.this.revalidate();
                }
            });
            updateTitle(text);
            panel.add(title);
            panel.add(new JSeparator());
            panel.add(content);
            InspectorPanel.this.add(panel);
            sections.add(this);
        }

        void updateTitle(String text) {
            title.setText((content.isVisible() ? "▾ " : "▸ ") + text);
        }

        void refresh() {
            panel.setVisible(applies.getAsBoolean());
        }
    }

    private final JMDCEditor editor;
    private final ActionMap map;
    private final List<Section> sections = new ArrayList<>();

    private final ZoneParametersPanel zonePanel = new ZoneParametersPanel(ZoneParameters.DEFAULT, true);
    /// The settings of the zone, as they were last loaded in [#zonePanel].
    private ZoneParameters zoneLoaded;
    /// The zone whose settings are in [#zonePanel] (compared by identity).
    private Zone zoneShown;
    private ToggleCartoucheFillAction fillAction;

    private boolean refreshPending;

    /// @param app    the application.
    /// @param view   the view, whose action map has been built.
    /// @param editor its editor.
    public InspectorPanel(Application app, View view, JMDCEditor editor) {
        this(app.getActionMap(view), editor);
    }

    /// @param map    the actions the buttons call (those of the menus).
    /// @param editor the editor.
    InspectorPanel(ActionMap map, JMDCEditor editor) {
        super(new MigLayout("wrap 1, fillx, insets 6", "[grow, fill]"));
        this.editor = editor;
        this.map = map;
        JMDCEditorWorkflow workflow = editor.getWorkflow();

        new Section("inspector.sign", signContent(), workflow::hasSignAtCaret);
        new Section("inspector.group", groupContent(), workflow::hasSignAtCaret);
        new Section("inspector.zone", zoneContent(), () -> workflow.getCurrentZone().isPresent());
        new Section("inspector.cartouches", cartoucheContent(), () -> true);
        new Section("inspector.philology", philologyContent(), () -> true);

        workflow.addMDCModelListener(new MDCModelEditionAdapter() {
            @Override
            public void caretChanged(MDCCaret caret) {
                scheduleRefresh();
            }

            @Override
            public void textEdited(ModelOperation op) {
                scheduleRefresh();
            }

            @Override
            public void textChanged() {
                scheduleRefresh();
            }
        });
        refresh();
    }

    /// The inspector in a scroll pane, as it goes in the view.
    public JScrollPane inScrollPane() {
        JScrollPane scroll = new JScrollPane(this, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setMinimumSize(new Dimension(120, 0));
        return scroll;
    }

    private void scheduleRefresh() {
        if (!refreshPending) {
            refreshPending = true;
            SwingUtilities.invokeLater(this::refresh);
        }
    }

    /// Shows the sections which apply, and loads the settings of the zone.
    void refresh() {
        refreshPending = false;
        for (Section s : sections) {
            s.refresh();
        }
        if (fillAction != null) {
            fillAction.refresh();
        }
        refreshZone();
        revalidate();
        repaint();
    }

    /// Is a section shown? (for tests)
    ///
    /// @param titleKey the label key of its title.
    boolean isShown(String titleKey) {
        return sections.stream().anyMatch(s -> s.titleKey.equals(titleKey) && s.panel.isVisible());
    }

    /// The settings shown in the zone section (for tests).
    ZoneParameters shownZoneParameters() {
        return zonePanel.getParameters();
    }

    // ---------------------------------------------------------------- Sign

    private JPanel signContent() {
        JPanel p = column();
        p.add(label("inspector.size"));
        p.add(grid(5, false, List.of(EditorSignSizeAction.actionNames)));
        p.add(label("inspector.rotation"));
        p.add(grid(4, true, EditorSignRotationAction.getActionNames()));
        p.add(label("inspector.signShading"));
        p.add(grid(4, true, EditorSignShadeAction.getActionNames()));
        p.add(label("inspector.signFlags"));
        p.add(grid(1, false, List.of(ActionsID.REVERSE_SIGN, ActionsID.TOGGLE_SIGN_IS_RED,
                ActionsID.TOGGLE_SIGN_IS_WIDE, ActionsID.TOGGLE_IGNORED_SIGN)));
        p.add(label("inspector.word"));
        p.add(grid(1, false, List.of(ActionsID.SIGN_IS_INSIDE_WORD, ActionsID.SIGN_IS_WORD_END,
                ActionsID.SIGN_IS_SENTENCE_END, ActionsID.TOGGLE_GRAMMAR)));
        return p;
    }

    // --------------------------------------------------------------- Group

    private JPanel groupContent() {
        JPanel p = column();
        p.add(grid(2, false, List.of(ActionsID.RED_ZONE, ActionsID.BLACK_ZONE, ActionsID.SHADE_ZONE,
                ActionsID.UNSHADE_ZONE)));
        p.add(label("inspector.shading"));
        p.add(grid(4, true, EditorShadeAction.getActionNames()));
        p.add(grid(1, false, List.of(ActionsID.EXPLODE_GROUP, CenterGroupAction.ID, EditGroupAction.ID)));
        return p;
    }

    // ---------------------------------------------------------------- Zone

    private JPanel zoneContent() {
        JPanel p = column();
        p.add(zonePanel);
        JButton apply = new JButton(BundleHelper.getInstance().getLabel("inspector.zone.apply"));
        apply.addActionListener(e -> applyZone());
        JButton revert = new JButton(BundleHelper.getInstance().getLabel("inspector.zone.revert"));
        revert.addActionListener(e -> {
            if (zoneLoaded != null) {
                zonePanel.setParameters(zoneLoaded);
            }
        });
        JPanel buttons = new JPanel(new GridLayout(1, 2, 4, 0));
        buttons.add(revert);
        buttons.add(apply);
        p.add(buttons);
        p.add(grid(1, false, List.of(ActionsID.SELECT_CURRENT_ZONE, ActionsID.UNWRAP_ZONE,
                ActionsID.MOVE_TO_PARENT_ZONE)));
        return p;
    }

    /// Loads the settings of the zone around the cursor, unless the user has
    /// changed them in the panel and the zone is still the same.
    private void refreshZone() {
        Optional<ZoneParameters> current = editor.getWorkflow().getZoneParametersAtCaret();
        Zone zone = editor.getWorkflow().getCurrentZone().orElse(null);
        if (current.isEmpty() || zone == null) {
            zoneLoaded = null;
            zoneShown = null;
            return;
        }
        boolean otherZone = zone != zoneShown;
        boolean edited = zoneLoaded != null && !zonePanel.getParameters().equals(zoneLoaded);
        if (otherZone || (!edited && !current.get().equals(zoneLoaded))) {
            zoneShown = zone;
            zoneLoaded = current.get();
            zonePanel.setParameters(zoneLoaded);
        }
    }

    private void applyZone() {
        ZoneParameters parameters = zonePanel.getParameters();
        if (editor.isEditable() && editor.getWorkflow().setZoneParametersAtCaret(parameters)) {
            zoneLoaded = parameters;
        }
        editor.requestFocusInWindow();
    }

    // ---------------------------------------------------------- Cartouches

    private JPanel cartoucheContent() {
        JPanel p = column();
        Set<String> ids = new LinkedHashSet<>();
        for (char type : EditorCartoucheAction.getTypes()) {
            ids.add(EditorCartoucheAction.getSimpleActionName(type));
            ids.addAll(EditorCartoucheAction.getVariantActionNames(type));
        }
        p.add(grid(5, true, new ArrayList<>(ids)));
        if (map.get(ToggleCartoucheFillAction.ID) instanceof ToggleCartoucheFillAction fill) {
            fillAction = fill;
            JCheckBox box = new JCheckBox(fill);
            box.setFocusable(false);
            p.add(box);
        }
        return p;
    }

    // ---------------------------------------------------------- Philology

    /// One line per kind of markup: its name, then the buttons "around the
    /// selection", "start" and "end". Then the arrows.
    private JPanel philologyContent() {
        BundleHelper bundle = BundleHelper.getInstance();
        JPanel p = new JPanel(new MigLayout("insets 0, gap 2 2", "[grow, fill][][][]"));
        p.add(new JLabel());
        for (String key : new String[] { "inspector.philology.around", "inspector.philology.start",
                "inspector.philology.end" }) {
            JLabel l = new JLabel(bundle.getLabel(key), SwingConstants.CENTER);
            l.setFont(l.getFont().deriveFont(l.getFont().getSize2D() * 0.85f));
            p.add(l, key.endsWith("end") ? "wrap" : "");
        }
        String[] names = AddPhilologicalMarkupAction.philologyActionNames;
        int[] codes = AddPhilologicalMarkupAction.philologyCodes;
        for (int i = 0; i < names.length; i++) {
            p.add(new JLabel(bundle.getLabel(names[i] + ".ShortDescription")));
            addButton(p, names[i], true, "");
            addButton(p, JSeshApplicationModel.INSERT_CODE + (codes[i] * 2), true, "");
            addButton(p, JSeshApplicationModel.INSERT_CODE + (codes[i] * 2 + 1), true, "wrap");
        }
        JPanel column = column();
        column.add(p);
        column.add(label("inspector.arrows"));
        List<String> arrows = new ArrayList<>();
        for (String s : AdditionalSymbols.ARROWS) {
            arrows.add(JSeshApplicationModel.INSERT_CODE + s);
        }
        column.add(grid(5, true, arrows));
        return column;
    }

    // ------------------------------------------------------------- Helpers

    private static JPanel column() {
        return new JPanel(new MigLayout("wrap 1, fillx, insets 0, gap 0 2", "[grow, fill]"));
    }

    private static JLabel label(String key) {
        JLabel l = new JLabel(BundleHelper.getInstance().getLabel(key));
        l.setFont(l.getFont().deriveFont(l.getFont().getSize2D() * 0.9f));
        l.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        return l;
    }

    /// A grid of buttons for the actions which exist.
    ///
    /// @param columns  the number of columns.
    /// @param iconOnly if true, the buttons show the icons of the actions
    ///                 (their names become tooltips).
    private JPanel grid(int columns, boolean iconOnly, List<String> ids) {
        JPanel grid = new JPanel(new GridLayout(0, columns, 2, 2));
        for (String id : ids) {
            Action action = map.get(id);
            if (action != null) {
                grid.add(button(action, iconOnly));
            }
        }
        return grid;
    }

    private void addButton(JPanel panel, String id, boolean iconOnly, String constraints) {
        Action action = map.get(id);
        panel.add(action == null ? new JLabel() : button(action, iconOnly), constraints);
    }

    private static AbstractButton button(Action action, boolean iconOnly) {
        JButton b = new JButton(action);
        b.setFocusable(false);
        b.putClientProperty("JButton.buttonType", "toolBarButton");
        boolean hasIcon = action.getValue(Action.SMALL_ICON) != null;
        if (iconOnly && hasIcon) {
            b.setHideActionText(true);
            if (b.getToolTipText() == null && action.getValue(Action.NAME) instanceof String name) {
                b.setToolTipText(name);
            }
        } else {
            b.setIcon(null);
            b.setHorizontalAlignment(SwingConstants.LEADING);
        }
        return b;
    }

    // ---------------------------------------------------------- Scrollable

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return visibleRect.height - 16;
    }

    /// The inspector follows the width of its scroll pane.
    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return false;
    }
}
