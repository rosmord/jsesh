/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.documentview;

import java.awt.BorderLayout;
import java.awt.Component;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;

import jsesh.jhotdraw.actions.BundleHelper;

/// What goes on the right of the editor: the inspector alone, or, when the
/// hieroglyphic palette is docked ([PaletteDock]), two tabs, *Properties*
/// (the inspector) and *Signs* (the palette).
///
/// There is only one palette for the whole application: the *Signs* tab of
/// the active window holds it, the others show a short note until their
/// window becomes active.
public final class InspectorContainer extends JPanel {

    private final JComponent inspector;
    private final JPanel signsHolder = new JPanel(new BorderLayout());
    private final JLabel elsewhere = new JLabel(
            BundleHelper.getInstance().getLabel("inspector.signs.elsewhere"), SwingConstants.CENTER);
    private JTabbedPane tabs;

    /// @param inspector the inspector, in its scroll pane.
    public InspectorContainer(JComponent inspector) {
        super(new BorderLayout());
        this.inspector = inspector;
        add(inspector, BorderLayout.CENTER);
        signsHolder.add(elsewhere, BorderLayout.CENTER);
    }

    /// Shows the inspector alone, or with the *Signs* tab.
    void setDocked(boolean docked) {
        if (docked == (tabs != null)) {
            return;
        }
        removeAll();
        if (docked) {
            BundleHelper bundle = BundleHelper.getInstance();
            tabs = new JTabbedPane();
            tabs.setFocusable(false);
            tabs.addTab(bundle.getLabel("inspector.tab.properties"), inspector);
            tabs.addTab(bundle.getLabel("inspector.tab.signs"), signsHolder);
            add(tabs, BorderLayout.CENTER);
        } else {
            tabs = null;
            add(inspector, BorderLayout.CENTER);
        }
        revalidate();
        repaint();
    }

    /// Puts the palette in the *Signs* tab.
    void holdPalette(Component palette) {
        signsHolder.removeAll();
        signsHolder.add(palette, BorderLayout.CENTER);
        signsHolder.revalidate();
        signsHolder.repaint();
    }

    /// The palette has gone to another window (or back to its own).
    void releasePalette() {
        signsHolder.removeAll();
        signsHolder.add(elsewhere, BorderLayout.CENTER);
        signsHolder.revalidate();
        signsHolder.repaint();
    }

    /// Selects the *Signs* tab, if there is one.
    void showSigns() {
        if (tabs != null) {
            tabs.setSelectedComponent(signsHolder);
        }
    }
}
