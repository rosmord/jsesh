/*
 * @(#)OpenApplicationAction.java
 * 
 * Copyright (c) 2009-2010 by the original authors of JHotDraw and all its
 * contributors. All rights reserved.
 * 
 * You may not use, copy or modify this file, except in compliance with the 
 * license agreement you entered into with the copyright holders. For details
 * see accompanying license terms.
 */

package jhd.applicationframework.app.action.app;

import java.awt.event.ActionEvent;

import javax.swing.Action;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jhd.applicationframework.app.action.AbstractApplicationAction;

/**
 * Handles an open application request from Mac OS X (this action does nothing).
 * <p>
 * This action is called when {@code DefaultOSXApplication} receives an
 * Open Application event from the Mac OS X Finder or another Mac OS X application.
 * <p>
 * This action is automatically created by {@code DefaultOSXApplication}
 * and put into the {@code ApplicationModel} before
 * {@link jhd.applicationframework.app.ApplicationModel#initApplication} is called.
 *
 * @author Werner Randelshofer
 * @version $Id: OpenApplicationAction.java 717 2010-11-21 12:30:57Z rawcoder $
 */
public class OpenApplicationAction<V extends View> extends AbstractApplicationAction<V> {

    public final static String ID = "application.openApplication";
    /** Creates a new instance. */
    public OpenApplicationAction(Application<V> app) {
        super(app);
        putValue(Action.NAME, "OSX Open Application");
    }

    
    public void actionPerformed(ActionEvent e) {
        
    }

}
