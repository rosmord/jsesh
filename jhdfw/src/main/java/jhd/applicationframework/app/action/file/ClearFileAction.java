/*
 * @(#)ClearFileAction.java
 *
 * Copyright (c) 1996-2010 by the original authors of JHotDraw and all its
 * contributors. All rights reserved.
 *
 * You may not use, copy or modify this file, except in compliance with the 
 * license agreement you entered into with the copyright holders. For details
 * see accompanying license terms.
 */

package jhd.applicationframework.app.action.file;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jhd.applicationframework.app.action.AbstractSaveUnsavedChangesAction;
import jhd.applicationframework.gui.Worker;
import jhd.applicationframework.util.ResourceBundleUtil;

/**
 * Clears (empties) the contents of the active view.
 * <p>
 * This action is called when the user selects the Clear item in the File
 * menu. The menu item is automatically created by the application.
 * <p>
 * If you want this behavior in your application, you have to create it
 * and put it in your {@code ApplicationModel} in method
 * {@link jhd.applicationframework.app.ApplicationModel#initApplication}.
 * <p>
 * This action is designed for applications which do not automatically
 * create a new view for each opened file. This action goes together with
 * {@link NewWindowAction}, {@link LoadFileAction}, {@link LoadDirectoryAction}
 * and {@link CloseFileAction}.
 * This action should not be used together with {@code NewFileAction}.
 *
 * @author Werner Randelshofer
 * @version $Id: ClearFileAction.java 717 2010-11-21 12:30:57Z rawcoder $
 */
public class ClearFileAction<V extends View> extends AbstractSaveUnsavedChangesAction<V> {
    public final static String ID = "file.clear";
    
    /** Creates a new instance. */
    public ClearFileAction(Application<V> app,  V view) {
        super(app, view);
        ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
        labels.configureAction(this, "file.clear");
    }
    
     public void doIt(final V view) {
        view.setEnabled(false);
        view.execute(new Worker<Void>() {
            
            public Void construct() {
                view.clear();
                return null;
            }
            
            public void finished() {
                view.setEnabled(true);
            }
        });
    }
}
