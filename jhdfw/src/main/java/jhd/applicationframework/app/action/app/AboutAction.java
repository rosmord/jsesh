/*
 * @(#)AboutAction.java
 *
 * Copyright (c) 1996-2010 by the original authors of JHotDraw and all its
 * contributors. All rights reserved.
 *
 * You may not use, copy or modify this file, except in compliance with the 
 * license agreement you entered into with the copyright holders. For details
 * see accompanying license terms.
 */
package jhd.applicationframework.app.action.app;

import java.awt.Component;
import java.awt.event.ActionEvent;

import javax.swing.JOptionPane;
import javax.swing.UIManager;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.ApplicationModel;
import jhd.applicationframework.app.View;
import jhd.applicationframework.app.MDIApplication;
import jhd.applicationframework.app.OSXApplication;
import jhd.applicationframework.app.SDIApplication;
import jhd.applicationframework.app.action.AbstractApplicationAction;
import jhd.applicationframework.util.ResourceBundleUtil;

/**
 * Displays a dialog showing information about the application.
 * <p>
 * This action is called when the user selects the "About" menu item.
 * The menu item is automatically created by the application.
 * {@link OSXApplication} places the menu item in the "Application" menu,
 * {@link SDIApplication} and {@link MDIApplication} in the "Help" menu.
 * <p>
 * This action is automatically created by the application and put into the
 * {@code ApplicationModel} before {@link ApplicationModel#initApplication} is
 * called.
 *
 * @author  Werner Randelshofer
 * @version $Id: AboutAction.java 717 2010-11-21 12:30:57Z rawcoder $
 */
public class AboutAction<V extends View> extends AbstractApplicationAction<V> {

    public final static String ID = "application.about";

    /** Creates a new instance. */
    public AboutAction(Application<V> app) {
        super(app);
        ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
        labels.configureAction(this, ID);
    }

    
    public void actionPerformed(ActionEvent evt) {
        Application<V> app = getApplication();

        Component c = app.getComponent();

        // This ensures that we open the option pane on the center of the screen
        // on Mac OS X.
        if (c == null || c.getBounds().isEmpty()) {
            c = null;
        }


        JOptionPane.showMessageDialog(c,
                "<html>" + UIManager.getString("OptionPane.css")
                + "<p><b>" + app.getName() + (app.getVersion() == null ? "" : " " + app.getVersion()) + "</b><br>" + app.getCopyright().replace("\n", "<br>")
                + "<br><br>Running on"
                + "<br>  Java: " + System.getProperty("java.version")
                + ", " + System.getProperty("java.vendor")
                + "<br>  JVM: " + System.getProperty("java.vm.version")
                + ", " + System.getProperty("java.vm.vendor")
                + "<br>  OS: " + System.getProperty("os.name") + " " + System.getProperty("os.version")
                + ", " + System.getProperty("os.arch"),
                "About", JOptionPane.PLAIN_MESSAGE);
    }
}
