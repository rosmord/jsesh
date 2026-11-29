/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.actions.windows;

import java.awt.event.ActionEvent;
import java.util.function.Supplier;

import javax.swing.Action;

import org.jhotdraw_7_6.app.Application;

import jsesh.jhotdraw.actions.BundleHelper;
import jsesh.jhotdraw.documentview.PaletteDock;
import jsesh.jhotdraw.utils.AbstractCoreApplicationAction;

/// *Window ▸ Dock the Palette in the Inspector*: puts the hieroglyphic
/// palette in a *Signs* tab of the inspector, or back in its own window
/// ([PaletteDock]). The choice is remembered.
@SuppressWarnings("serial")
public class DockPaletteAction extends AbstractCoreApplicationAction {

    public static final String ID = "windows.dockPalette";

    private final Supplier<PaletteDock> dock;

    /// @param app  the application.
    /// @param dock gives the dock (built when first needed).
    public DockPaletteAction(Application app, Supplier<PaletteDock> dock) {
        super(app);
        this.dock = dock;
        BundleHelper.getInstance().configureActionWithID(this, ID);
        putValue(Action.SELECTED_KEY, appCore().isPaletteDocked());
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        PaletteDock d = dock.get();
        boolean docked = !d.isDocked();
        d.setDocked(docked);
        appCore().setPaletteDocked(docked);
        putValue(Action.SELECTED_KEY, docked);
        if (docked) {
            d.showDocked();
        }
    }
}
