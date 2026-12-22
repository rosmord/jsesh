/*
 * @(#)LoadFileAction.java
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
import java.awt.Window;
import java.io.IOException;
import java.net.URI;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jhd.applicationframework.app.action.AbstractSaveUnsavedChangesAction;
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
 * Lets the user save unsaved changes of the active view, then presents
 * an {@code URIChooser} and loads the selected URI into the active view.
 * <p>
 * This action is called when the user selects the Load item in the File
 * menu. The menu item is automatically created by the application.
 * A Recent Files sub-menu is also automatically generated.
 * <p>
 * If you want this behavior in your application, you have to create it
 * and put it in your {@code ApplicationModel} in method
 * {@link jhd.applicationframework.app.ApplicationModel#initApplication}.
 * <p>
 * This action is designed for applications which do not automatically
 * create a new view for each opened file. This action goes together with
 * {@link ClearFileAction}, {@link NewWindowAction}, {@link LoadFileAction},
 * {@link LoadDirectoryAction} and {@link CloseFileAction}.
 * This action should not be used together with {@link OpenFileAction}.
 *
 * @author  Werner Randelshofer
 * @version $Id: LoadFileAction.java 717 2010-11-21 12:30:57Z rawcoder $
 */
public class LoadFileAction<V extends View> extends AbstractSaveUnsavedChangesAction<V> {

    public final static String ID = "file.load";

    /** Creates a new instance. */
    public LoadFileAction(Application<V> app,  V view) {
        super(app, view);
        ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
        labels.configureAction(this, ID);
    }

    
    protected URIChooser getChooser(V view) {
        URIChooser chsr = (URIChooser) (view.getComponent()).getClientProperty("loadChooser");
        if (chsr == null) {
            chsr = getApplication().getModel().createSaveChooser(getApplication(), view);
            view.getComponent().putClientProperty("loadChooser", chsr);
        }
        return chsr;
    }

    
    public void doIt(final V view) {
        URIChooser fileChooser = getChooser(view);
            Window wAncestor = SwingUtilities.getWindowAncestor(view.getComponent());
            final Component oldFocusOwner = (wAncestor == null) ? null : wAncestor.getFocusOwner();

                    JSheet.showOpenSheet(fileChooser, view.getComponent(), new SheetListener() {

            
                public void optionSelected(final SheetEvent evt) {
                    if (evt.getOption() == JFileChooser.APPROVE_OPTION) {
                        final URI uri;
                        if ((evt.getChooser() instanceof JFileURIChooser) && evt.getFileChooser().getFileFilter() instanceof ExtensionFileFilter) {
                            uri = ((ExtensionFileFilter) evt.getFileChooser().getFileFilter()).makeAcceptable(evt.getFileChooser().getSelectedFile()).toURI();
                        } else {
                            uri = evt.getChooser().getSelectedURI();
                        }
                        loadViewFromURI(view, uri, evt.getChooser());
                    } else {
                        view.setEnabled(true);
                        if (oldFocusOwner != null) {
                            oldFocusOwner.requestFocus();
                        }
                    }
                }
            });
    }

    public void loadViewFromURI(final V view, final URI uri, final URIChooser chooser) {
        view.setEnabled(false);

        // Open the file
        view.execute(new Worker<Void>() {

            
            protected Void construct() throws IOException {
                view.read(uri, chooser);
                return null;
            }

            
            protected void done(Void value) {
                view.setURI(uri);
                view.setEnabled(true);
                getApplication().addRecentURI(uri);
            }

            
            protected void failed(Throwable value) {
                ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
                JSheet.showMessageSheet(view.getComponent(),
                        "<html>" + UIManager.getString("OptionPane.css") +
                        "<b>" + labels.getFormatted("file.load.couldntLoad.message", URIUtil.getName(uri)) + "</b><p>" +
                        ((value == null) ? "" : value),
                        JOptionPane.ERROR_MESSAGE, new SheetListener() {

                    
                    public void optionSelected(SheetEvent evt) {
                        view.clear();
                        view.setEnabled(true);
                    }
                });
            }

        });
    }
}
