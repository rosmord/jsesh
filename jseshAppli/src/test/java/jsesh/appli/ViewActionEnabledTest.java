/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.ActionEvent;

import jhd.applicationframework.app.AbstractView;
import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jhd.applicationframework.app.action.AbstractViewAction;
import org.junit.jupiter.api.Test;
import jhd.applicationframework.app.osx.QenherOSXLikeApplication;

import java.net.URI;

import jhd.applicationframework.gui.URIChooser;

/// The enabled state of the actions bound to a view (File ▸ Save, Close...).
class ViewActionEnabledTest {

    /// The order used by Quit ▸ Cancel: the view is enabled again while the
    /// application is still disabled.
    @Test
    void theActionComesBackWhenTheViewIsEnabledBeforeTheApplication() {
        Application<View> app = new QenherOSXLikeApplication<>();
        View view = new EmptyView();
        AbstractViewAction<View> action = new DummyAction(app, view);

        app.setEnabled(false);
        view.setEnabled(false);
        view.setEnabled(true);
        assertFalse(action.isEnabled(), "the application is still disabled");
        app.setEnabled(true);
        assertTrue(action.isEnabled());
    }

    @Test
    void theActionStaysDisabledWhileTheViewIs() {
        Application<View> app = new QenherOSXLikeApplication<>();
        View view = new EmptyView();
        AbstractViewAction<View> action = new DummyAction(app, view);

        view.setEnabled(false);
        app.setEnabled(false);
        app.setEnabled(true);
        assertFalse(action.isEnabled());
    }

    @SuppressWarnings("serial")
    private static final class DummyAction extends AbstractViewAction<View> {
        DummyAction(Application<View> app, View view) {
            super(app, view);
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            // Only the state matters here.
        }
    }

    @SuppressWarnings("serial")
    private static final class EmptyView extends AbstractView {
        @Override
        public void clear() {
        }

        @Override
        public void read(URI uri, URIChooser chooser) {
        }

        @Override
        public void write(URI uri, URIChooser chooser) {
        }
    }
}
