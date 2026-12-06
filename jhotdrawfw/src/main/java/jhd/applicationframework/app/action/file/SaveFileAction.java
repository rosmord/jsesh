/*
 * @(#)SaveFileAction.java
 *
 * Copyright (c) 1996-2010 by the original authors of JHotDraw and all its
 * contributors. All rights reserved.
 *
 * You may not use, copy or modify this file, except in compliance with the 
 * license agreement you entered into with the copyright holders. For details
 * see accompanying license terms.
 */
package jhd.applicationframework.app.action.file;

import java.awt.Component;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import java.net.URI;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.ApplicationModel;
import jhd.applicationframework.app.View;
import jhd.applicationframework.app.action.AbstractViewAction;
import jhd.applicationframework.gui.JFileURIChooser;
import jhd.applicationframework.gui.JSheet;
import jhd.applicationframework.gui.URIChooser;
import jhd.applicationframework.gui.Worker;
import jhd.applicationframework.gui.event.SheetEvent;
import jhd.applicationframework.gui.event.SheetListener;
import jhd.applicationframework.gui.filechooser.ExtensionFileFilter;
import jhd.applicationframework.net.URIUtil;
import jhd.applicationframework.util.ResourceBundleUtil;

/**
 * Saves the changes in the active view. If the active view has not an URI, an
 * {@code URIChooser} is presented.
 * <p>
 * This action is called when the user selects the Save item in the File menu.
 * The menu item is automatically created by the application.
 * <p>
 * If you want this behavior in your application, you have to create it and put
 * it in your {@code ApplicationModel} in method
 * {@link ApplicationModel#initApplication}.
 *
 * @author Werner Randelshofer
 * @version $Id: SaveFileAction.java 717 2010-11-21 12:30:57Z rawcoder $
 */
public class SaveFileAction extends AbstractViewAction {

    public final static String ID = "file.save";
    private boolean saveAs;
    private Component oldFocusOwner;

    /**
     * Creates a new instance.
     */
    public SaveFileAction(Application app, View view) {
        this(app, view, false);
    }

    /**
     * Creates a new instance.
     */
    public SaveFileAction(Application app, View view, boolean saveAs) {
        super(app, view);
        this.saveAs = saveAs;
        ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
        labels.configureAction(this, ID);
    }

    protected URIChooser getChooser(View view) {
        URIChooser chsr = (URIChooser) (view.getComponent()).getClientProperty("saveChooser");
        if (chsr == null) {
            chsr = getApplication().getModel().createSaveChooser(getApplication(), view);
            view.getComponent().putClientProperty("saveChooser", chsr);
        }
        return chsr;
    }

    private static final System.Logger LOGGER = System.getLogger(SaveFileAction.class.getName());

    @Override
    public void actionPerformed(ActionEvent evt) {
        final View activeView = getActiveView();
        if (activeView == null) {
            return;
        }
        if (activeView.isEnabled()) {
            oldFocusOwner = SwingUtilities.getWindowAncestor(activeView.getComponent()).getFocusOwner();
            activeView.setEnabled(false);
            try {
            if (!saveAs && activeView.getURI() != null && activeView.canSaveTo(activeView.getURI())) {
                saveViewToURI(activeView, activeView.getURI(), null);
            } else {
                URIChooser fileChooser = getChooser(activeView);

                if (fileChooser.getComponent() == null) {
                    int rep = fileChooser.showSaveDialog(activeView.getComponent());
                    if (rep == URIChooser.APPROVE_OPTION) {
                        URI uri = fileChooser.getSelectedURI();
                        saveViewToURI(activeView, uri, fileChooser);
                    } else {
                        activeView.setEnabled(true);
                        if (oldFocusOwner != null) {
                            oldFocusOwner.requestFocus();
                        }
                    }
                } else {
                    saveToSheet(fileChooser, activeView);
                }
            }
            } catch (RuntimeException e) {
                // Don't leave the view (and its menus) disabled.
                activeView.setEnabled(true);
                throw e;
            }
        }
    }

    private void saveToSheet(URIChooser fileChooser, final View view) {
        JSheet.showSaveSheet(fileChooser, view.getComponent(), new SheetListener() {

            public void optionSelected(final SheetEvent evt) {
                if (evt.getOption() == JFileChooser.APPROVE_OPTION) {
                    final URI uri;
                    if ((evt.getChooser() instanceof JFileURIChooser) && (evt.getFileChooser().getFileFilter() instanceof ExtensionFileFilter)) {
                        uri = ((ExtensionFileFilter) evt.getFileChooser().getFileFilter()).makeAcceptable(evt.getFileChooser().getSelectedFile()).toURI();
                    } else {
                        uri = evt.getChooser().getSelectedURI();
                    }
                    saveViewToURI(view, uri, evt.getChooser());
                } else {
                    view.setEnabled(true);
                    if (oldFocusOwner != null) {
                        oldFocusOwner.requestFocus();
                    }
                }
            }
        });
    }

    protected void saveViewToURI(final View view, final URI file,
            final URIChooser chooser) {
        view.execute(new Worker() {

            protected Object construct() throws IOException {
                view.write(file, chooser);
                return null;
            }

            protected void done(Object value) {
                view.setURI(file);
                view.markChangesAsSaved();
                int multiOpenId = 1;
                for (View p : view.getApplication().views()) {
                    if (p != view && p.getURI() != null && p.getURI().equals(file)) {
                        multiOpenId = Math.max(multiOpenId, p.getMultipleOpenId() + 1);
                    }
                }
                getApplication().addRecentURI(file);
                view.setMultipleOpenId(multiOpenId);
            }

            protected void failed(Throwable value) {
                LOGGER.log(System.Logger.Level.ERROR, "Could not save to " + file, value);
                String message = value.getMessage() != null ? value.getMessage() : value.toString();
                ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
                JSheet.showMessageSheet(view.getComponent(),
                        "<html>" + UIManager.getString("OptionPane.css")
                        + "<b>" + labels.getFormatted("file.save.couldntSave.message", URIUtil.getName(file)) + "</b><p>"
                        + ((message == null) ? "" : message),
                        JOptionPane.ERROR_MESSAGE);
            }

            protected void finished() {
                view.setEnabled(true);
                SwingUtilities.getWindowAncestor(view.getComponent()).toFront();
                if (oldFocusOwner != null) {
                    oldFocusOwner.requestFocus();
                }
            }
        });
    }
}
