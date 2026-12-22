/*
 * @(#)ExportFileAction.java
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
import jhd.applicationframework.net.URIUtil;
import jhd.applicationframework.util.ResourceBundleUtil;

/**
 * Presents a file chooser to the user and then exports the contents of the
 * active view to the chosen file.
 * <p>
 * This action requires that {@link ApplicationModel#createExportChooser}
 * creates an appropriate {@link URIChooser}.
 * <p>
 * This action is called when the user selects the Export item in the File
 * menu. The menu item is automatically created by the application.
 * <p>
 * If you want this behavior in your application, you have to create an action
 * with this ID and put it in your {@code ApplicationModel} in method
 * {@link ApplicationModel#initApplication}. 
 *
 * @author Werner Randelshofer
 * @version $Id: ExportFileAction.java 717 2010-11-21 12:30:57Z rawcoder $
 */
public class ExportFileAction<V extends View> extends AbstractViewAction<V> {

    public final static String ID = "file.export";
    private Component oldFocusOwner;

    /** Creates a new instance. */
    public ExportFileAction(Application<V> app,  V view) {
        super(app, view);
        ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
        labels.configureAction(this, ID);
    }

    
    private static final System.Logger LOGGER = System.getLogger(ExportFileAction.class.getName());

    public void actionPerformed(ActionEvent evt) {
        final V view = getActiveView();
        if (view.isEnabled()) {
            ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");

            oldFocusOwner = SwingUtilities.getWindowAncestor(view.getComponent()).getFocusOwner();
            view.setEnabled(false);
            try {
            URIChooser fileChooser = getApplication().getExportChooser(view);

            JSheet.showSheet(fileChooser, view.getComponent(), labels.getString("filechooser.export"), new SheetListener() {

                
                public void optionSelected(final SheetEvent evt) {
                    if (evt.getOption() == JFileChooser.APPROVE_OPTION) {
                        final URI uri = evt.getChooser().getSelectedURI();
                        if (evt.getChooser()instanceof JFileURIChooser) {
                        exportView(view, uri, evt.getChooser());
                        } else {
                        exportView(view, uri, null);
                        }
                    } else {
                        view.setEnabled(true);
                        if (oldFocusOwner != null) {
                            oldFocusOwner.requestFocus();
                        }
                    }
                }
            });
            } catch (RuntimeException e) {
                // Don't leave the view (and its menus) disabled.
                view.setEnabled(true);
                throw e;
            }
        }
    }

    protected void exportView(final V view, final URI uri,
             final URIChooser chooser) {
        view.execute(new Worker<Void>() {

            
            protected Void construct() throws IOException {
                view.write(uri,chooser);
                return null;
            }

            
            protected void failed(Throwable value) {
                LOGGER.log(System.Logger.Level.ERROR, "Could not export to " + uri, value);
                // FIXME localize this error messsage
                JSheet.showMessageSheet(view.getComponent(),
                        "<html>" + UIManager.getString("OptionPane.css") +
                        "<b>Couldn't export to the file \"" + URIUtil.getName(uri) + "\".<p>" +
                        "Reason: " + value,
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
