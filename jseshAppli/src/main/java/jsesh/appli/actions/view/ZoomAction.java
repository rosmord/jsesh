/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.view;

import java.awt.event.ActionEvent;

import jhd.applicationframework.app.Application;

import jsesh.appli.actions.BundleHelper;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreViewAction;

/// *View ▸ Zoom In / Zoom Out / Actual Size*: the same steps as the zoom menu
/// of the status bar.
@SuppressWarnings("serial")
public final class ZoomAction extends AbstractCoreViewAction {

    public static final String ZOOM_IN_ID = "view.zoomIn";
    public static final String ZOOM_OUT_ID = "view.zoomOut";
    public static final String ACTUAL_SIZE_ID = "view.actualSize";

    /// Steps of the zoom menu, or 0 for 100 %.
    private final int steps;

    private ZoomAction(Application<JSeshView> app, JSeshView view, String id, int steps) {
        super(app, view);
        this.steps = steps;
        BundleHelper.getInstance().configureActionWithID(this, id);
    }

    public static ZoomAction zoomIn(Application<JSeshView> app, JSeshView view) {
        return new ZoomAction(app, view, ZOOM_IN_ID, 1);
    }

    public static ZoomAction zoomOut(Application<JSeshView> app, JSeshView view) {
        return new ZoomAction(app, view, ZOOM_OUT_ID, -1);
    }

    public static ZoomAction actualSize(Application<JSeshView> app, JSeshView view) {
        return new ZoomAction(app, view, ACTUAL_SIZE_ID, 0);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (getActiveView() instanceof JSeshView view) {
            if (steps == 0) {
                view.zoomToActualSize();
            } else {
                view.zoomBy(steps);
            }
        }
    }
}
