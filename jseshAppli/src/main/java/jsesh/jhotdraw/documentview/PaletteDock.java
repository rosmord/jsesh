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
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.Map;
import java.util.WeakHashMap;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import org.jhotdraw_7_6.app.Application;
import org.jhotdraw_7_6.app.View;

import jsesh.jhotdraw.actions.view.ToggleInspectorAction;

/// Puts the hieroglyphic palette either in its own window (the default, as in
/// older versions), or in the inspector of the document windows (*Window ▸
/// Dock the Palette in the Inspector*), for a laptop user who wants a single
/// window.
///
/// There is one palette for the application. When it is docked, it is moved
/// to the inspector of the active document window, each time a window becomes
/// active; the signs chosen in it go to the active document, as before.
public final class PaletteDock {

    private final Application app;
    private final JFrame paletteWindow;
    /// The content of the palette window, which moves between the windows.
    private final Component palette;
    private final Map<View, InspectorContainer> containers = new WeakHashMap<>();
    private boolean docked;
    private InspectorContainer holder;

    /// @param app           the application.
    /// @param paletteWindow the window of the palette; its content is what
    ///                      moves.
    public PaletteDock(Application app, JFrame paletteWindow) {
        this.app = app;
        this.paletteWindow = paletteWindow;
        this.palette = paletteWindow.getContentPane().getComponent(0);
        app.addPropertyChangeListener(e -> {
            if (Application.ACTIVE_VIEW_PROPERTY.equals(e.getPropertyName()) && docked) {
                moveToActiveView();
            }
        });
        // The palette window may be opened by its saved preferences: when the
        // palette is docked, it stays closed.
        paletteWindow.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                if (docked) {
                    SwingUtilities.invokeLater(() -> paletteWindow.setVisible(false));
                }
            }
        });
    }

    /// Registers the inspector of a new document window.
    public void register(View view, InspectorContainer container) {
        containers.put(view, container);
        container.setDocked(docked);
        if (docked && view == app.getActiveView()) {
            moveToActiveView();
        }
    }

    public boolean isDocked() {
        return docked;
    }

    /// Docks the palette in the inspectors, or gives it back its own window.
    public void setDocked(boolean docked) {
        if (this.docked == docked) {
            return;
        }
        this.docked = docked;
        for (InspectorContainer c : containers.values()) {
            c.setDocked(docked);
        }
        if (docked) {
            paletteWindow.setVisible(false);
            moveToActiveView();
        } else {
            if (holder != null) {
                holder.releasePalette();
                holder = null;
            }
            paletteWindow.getContentPane().add(palette, BorderLayout.CENTER);
            paletteWindow.getContentPane().revalidate();
            paletteWindow.setVisible(true);
        }
    }

    /// Shows the palette: its window, or, when docked, the *Signs* tab of the
    /// active window (with its inspector shown).
    ///
    /// @return false if there is no active document window to show it in.
    public boolean showDocked() {
        if (!docked) {
            return false;
        }
        View view = app.getActiveView();
        InspectorContainer c = view == null ? null : containers.get(view);
        if (c == null) {
            return false;
        }
        moveToActiveView();
        if (view instanceof JSeshView jseshView) {
            jseshView.getViewComponent().setInspectorVisible(true);
            if (app.getActionMap(view).get(ToggleInspectorAction.ID) instanceof ToggleInspectorAction toggle) {
                toggle.updateState();
            }
        }
        c.showSigns();
        return true;
    }

    private void moveToActiveView() {
        View view = app.getActiveView();
        InspectorContainer target = view == null ? null : containers.get(view);
        if (target == null || target == holder) {
            return;
        }
        if (holder != null) {
            holder.releasePalette();
        }
        holder = target;
        target.holdPalette(palette);
    }
}
