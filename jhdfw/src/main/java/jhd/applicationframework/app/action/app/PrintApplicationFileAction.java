/*
 * @(#)OSXOpenFileAction.java
 *
 * Copyright (c) 1996-2010 by the original authors of JHotDraw and all its
 * contributors. All rights reserved.
 *
 * You may not use, copy or modify this file, except in compliance with the 
 * license agreement you entered into with the copyright holders. For details
 * see accompanying license terms.
 */
package jhd.applicationframework.app.action.app;

import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;

import javax.swing.Action;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.UIManager;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.PrintableView;
import jhd.applicationframework.app.View;
import jhd.applicationframework.app.action.file.PrintFileAction;
import jhd.applicationframework.gui.Worker;
import jhd.applicationframework.util.ResourceBundleUtil;

/**
 * Prints a file for which a print request was sent to the application.
 * <p>
 * The file name is passed in the action command of the action event.
 * <p>
 * This action is called when {@code DefaultOSXApplication} receives a print
 * request from another application. The file name is passed in the action
 * command of the action event.
 * <p>
 * If you want this behavior in your application, you have to create an action
 * with this ID and put it in your {@code ApplicationModel} in method
 * {@link jhd.applicationframework.app.ApplicationModel#initApplication}. The views created by
 * {@code ApplicationModel} must implement the {@link PrintableView} interface.
 * <p>
 * You should also create a {@link PrintFileAction} when you create this action.
 *
 * @author  Werner Randelshofer
 * @version $Id: PrintApplicationFileAction.java 717 2010-11-21 12:30:57Z rawcoder $
 */
public class PrintApplicationFileAction<V extends View> extends PrintFileAction<V> {

    public final static String ID = "application.printFile";
    private JFileChooser fileChooser;
    private int entries;

    /** Creates a new instance. */
    public PrintApplicationFileAction(Application<V> app) {
        super(app, null);
        putValue(Action.NAME, "OSX Print File");
    }

    public void actionPerformed(ActionEvent evt) {
        final Application<V> app = getApplication();
        final String filename = evt.getActionCommand();
        final V v = app.createView();
        if (!(v instanceof PrintableView)) {
            return;
        }
        final PrintableView p = (PrintableView) v;
        p.setEnabled(false);
        app.add(v);
//            app.show(v);
        p.execute(new Worker() {

            
            public Object construct() throws IOException {
                p.read(new File(filename).toURI(), null);
                return null;
            }

            
            protected void done(Object value) {
                p.setURI(new File(filename).toURI());
                p.setEnabled(false);
                if (System.getProperty("apple.awt.graphics.UseQuartz", "false").equals("true")) {
                    printQuartz(p);
                } else {
                    printJava2D(p);
                }
                p.setEnabled(true);
                app.dispose(v);
            }

            
            protected void failed(Throwable value) {
                ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
                app.dispose(v);
                JOptionPane.showMessageDialog(
                        null,
                        "<html>" + UIManager.getString("OptionPane.css")
                        + "<b>" + labels.getFormatted("file.open.couldntOpen.message", new File(filename).getName()) + "</b><p>"
                        + value,
                        "",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
