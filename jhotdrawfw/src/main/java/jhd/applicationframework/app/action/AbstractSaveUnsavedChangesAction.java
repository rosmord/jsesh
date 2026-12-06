/*
 * @(#)AbstractSaveUnsavedChangesAction.java
 *
 * Copyright (c) 1996-2010 by the original authors of JHotDraw and all its
 * contributors. All rights reserved.
 *
 * You may not use, copy or modify this file, except in compliance with the 
 * license agreement you entered into with the copyright holders. For details
 * see accompanying license terms.
 */
package jhd.applicationframework.app.action;

import java.awt.Component;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.net.URI;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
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
 * This abstract class can be extended to implement an {@code Action} that asks
 * to save unsaved changes of a {@link jhd.applicationframework.app.View} before a
 * destructive action is performed.
 * <p>
 * If the view has no unsaved changes, method {@code doIt} is invoked
 * immediately. If unsaved changes are present, a dialog is shown asking whether
 * the user wants to discard the changes, cancel or save the changes before
 * doing it. If the user chooses to discard the changes, {@code doIt} is invoked
 * immediately. If the user chooses to cancel, the action is aborted. If the
 * user chooses to save the changes, the view is saved, and {@code doIt} is only
 * invoked after the view was successfully saved.
 *
 * @author Werner Randelshofer
 * @version $Id: AbstractSaveUnsavedChangesAction.java 717 2010-11-21 12:30:57Z
 * rawcoder $
 */
public abstract class AbstractSaveUnsavedChangesAction extends AbstractViewAction {

    private Component oldFocusOwner;

    /**
     * Creates a new instance.
     * @param app the application
     * @param view the view
     */
    public AbstractSaveUnsavedChangesAction(Application app, View view) {
        super(app, view);
    }

    public void actionPerformed(ActionEvent evt) {
        final View v = getActiveView();
        if (v == null) {
            return;
        }
        if (v.isEnabled()) {
            final ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
            Window wAncestor = SwingUtilities.getWindowAncestor(v.getComponent());
            oldFocusOwner = (wAncestor == null) ? null : wAncestor.getFocusOwner();
            v.setEnabled(false);

            if (v.hasUnsavedChanges()) {
                URI unsavedURI = v.getURI();
                String css = UIManager.getString("OptionPane.css");
                if (css == null)
                    css = "";
                JOptionPane pane = new JOptionPane(
                        "<html>" + css
                        +
                        "<b>" + labels.getFormatted("file.saveBefore.doYouWantToSave.message",//
                                (unsavedURI == null) ? labels.getString("unnamedFile") : URIUtil.getName(unsavedURI)) + "</b><p>"
                        +//
                        labels.getString("file.saveBefore.doYouWantToSave.details"),
                        JOptionPane.WARNING_MESSAGE);
                Object[] options = { //
                    labels.getString("file.saveBefore.saveOption.text"),//
                    labels.getString("file.saveBefore.cancelOption.text"), //
                    labels.getString("file.saveBefore.dontSaveOption.text")//
                };
                pane.setOptions(options);
                pane.setInitialValue(options[0]);
                pane.putClientProperty("Quaqua.OptionPane.destructiveOption", 2);
                JSheet.showSheet(pane, v.getComponent(), new SheetListener() {

                    public void optionSelected(SheetEvent evt) {
                        Object value = evt.getValue();
                        if (value == null || value.equals(labels.getString("file.saveBefore.cancelOption.text"))) {
                            v.setEnabled(true);
                        } else if (value.equals(labels.getString("file.saveBefore.dontSaveOption.text"))) {
                            doIt(v);
                            v.setEnabled(true);
                        } else if (value.equals(labels.getString("file.saveBefore.saveOption.text"))) {
                            saveView(v);
                        }
                    }
                });

            } else {
                doIt(v);
                v.setEnabled(true);
                if (oldFocusOwner != null) {
                    oldFocusOwner.requestFocus();
                }
            }
        }
    }

    protected URIChooser getChooser(View view) {
        URIChooser chsr = (URIChooser) (view.getComponent()).getClientProperty("saveChooser");
        if (chsr == null) {
            chsr = getApplication().getModel().createSaveChooser(getApplication(), view);
            view.getComponent().putClientProperty("saveChooser", chsr);
        }
        return chsr;
    }

    protected void saveView(final View v) {
        if (v.getURI() == null) {
            URIChooser chooser = getChooser(v);
            // Change made by S. Rosmorduc : 
            // (See SaveFileAction#actionPerformed) : 
            // I prefer using the AWTFileSelector, especially on the Mac.
            // Hence, JSheet doesn't work correctly.
            // This code is a bit repetitive (see SaveFileAction and others) 
            // and should be factorized somewhere.

            //int option = fileChooser.showSaveDialog(this);
            if (chooser.getComponent() != null) {
                saveToSheet(chooser, v);
            } else {
                directSave(chooser, v);
            }
        } else {
            saveViewToURI(v, v.getURI(), null);
        }
    }

    private void directSave(URIChooser chooser, View v) {
        int option = chooser.showSaveDialog(v.getComponent());
        if (option == JFileChooser.APPROVE_OPTION) {
            final URI uri= chooser.getSelectedURI();
            saveViewToURI(v, uri, chooser);
        } else {
            v.setEnabled(true);
            if (oldFocusOwner != null) {
                oldFocusOwner.requestFocus();
            }
        }

    }

    private void saveToSheet(URIChooser chooser, final View v) {
        JSheet.showSaveSheet(chooser, v.getComponent(), (final SheetEvent evt) -> {
            if (evt.getOption() == JFileChooser.APPROVE_OPTION) {
                final URI uri;
                if ((evt.getChooser() instanceof JFileURIChooser) && evt.getFileChooser().getFileFilter() instanceof ExtensionFileFilter) {
                    uri = ((ExtensionFileFilter) evt.getFileChooser().getFileFilter()).makeAcceptable(evt.getFileChooser().getSelectedFile()).toURI();
                } else {
                    uri = evt.getChooser().getSelectedURI();
                }
                saveViewToURI(v, uri, evt.getChooser());
            } else {
                v.setEnabled(true);
                if (oldFocusOwner != null) {
                    oldFocusOwner.requestFocus();
                }
            }
        });
    }

    protected void saveViewToURI(final View v, final URI uri, final URIChooser chooser) {
        v.execute(new Worker() {

            @Override
            protected Object construct() throws IOException {
                v.write(uri, chooser);
                return null;
            }

            @Override
            protected void done(Object value) {
                v.setURI(uri);
                v.markChangesAsSaved();
                doIt(v);
            }

            @Override
            protected void failed(Throwable value) {
                String message = (value.getMessage() != null) ? value.getMessage() : value.toString();
                ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
                JSheet.showMessageSheet(v.getComponent(),
                        "<html>" + UIManager.getString("OptionPane.css")
                        + "<b>" + labels.getFormatted("file.save.couldntSave.message", URIUtil.getName(uri)) + "</b><p>"
                        + ((message == null) ? "" : message),
                        JOptionPane.ERROR_MESSAGE);
            }

            @Override
            protected void finished() {
                v.setEnabled(true);
                if (oldFocusOwner != null) {
                    oldFocusOwner.requestFocus();
                }
            }
        });
    }

    protected abstract void doIt(View p);

}
