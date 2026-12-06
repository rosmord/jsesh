/*
 * @(#)AbstractPreferencesAction.java
 * 
 * Copyright (c) 2009-2010 by the original authors of JHotDraw and all its
 * contributors. All rights reserved.
 * 
 * You may not use, copy or modify this file, except in compliance with the 
 * license agreement you entered into with the copyright holders. For details
 * see accompanying license terms.
 */
package jhd.applicationframework.app.action.app;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jhd.applicationframework.app.action.AbstractApplicationAction;
import jhd.applicationframework.util.ResourceBundleUtil;

/**
 * Displays a preferences dialog for the application.
 * <p>
 * This action is called when the user selects the Preferences item in the
 * Application menu. The menu item is automatically created by the application.
 * <p>
 * If you want this behavior in your application, you have to create an action
 * with this ID and put it in your {@code ApplicationModel} in method
 * {@link jhd.applicationframework.app.ApplicationModel#initApplication}.
 *
 * @author Werner Randelshofer
 * @version $Id: AbstractPreferencesAction.java 717 2010-11-21 12:30:57Z rawcoder $
 */
public abstract class AbstractPreferencesAction<V extends View> extends AbstractApplicationAction<V> {

    public final static String ID = "application.preferences";

    /** Creates a new instance. */
    public AbstractPreferencesAction(Application<V> app) {
        super(app);
        ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
        labels.configureAction(this, ID);
    }
}
