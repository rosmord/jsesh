/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.actions.file;

import java.awt.event.ActionEvent;
import java.lang.System.Logger.Level;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.osx.ApplicationHelper;
import jsesh.appli.actions.BundleHelper;
import jsesh.appli.actions.generic.TextLibraryURI;
import jsesh.appli.actions.generic.ViewOpenerForDocument;
import jsesh.appli.dialogs.TextLibraryFrame;
import jsesh.appli.documentview.JSeshView;
import jsesh.appli.utils.AbstractCoreApplicationAction;
import jsesh.jseshtexts.JSeshTextLibrary;

/// Show the text library browser. Choosing a text opens it in an empty (or new) view.
public class TextLibraryAction extends AbstractCoreApplicationAction {
    public static final String ID = "file.textLibrary";

    private static final System.Logger LOGGER = System.getLogger(TextLibraryAction.class.getName());

    private TextLibraryFrame frame;

    public TextLibraryAction(Application<JSeshView> app) {
        super(app);
        BundleHelper.getInstance().configureActionWithID(this, ID);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        LOGGER.log(Level.DEBUG, () -> frame == null ? "Showing a new text library browser"
                : "Showing the text library browser again");
        if (frame == null) {
            frame = new TextLibraryFrame(JSeshTextLibrary.getInstance().getEntries(), this::open);
        }
        frame.setVisible(true);
        frame.toFront();
        frame.focusSearchField();
    }

    private void open(JSeshTextLibrary.Entry entry) {
        Application<JSeshView> app = getApplication();
        JSeshView view = ApplicationHelper.findEmptyView(app);
        LOGGER.log(Level.DEBUG, () -> "Opening " + entry.path() + " in view " + view);
        app.show(view);
        new ViewOpenerForDocument<>(app).openViewFromURI(view, TextLibraryURI.forLibraryPath(entry.path()));
    }
}
