/*
 * @(#)NewFileAction.java
 *
 * Copyright (c) 1996-2010 by the original authors of JHotDraw and all its
 * contributors. All rights reserved.
 *
 * You may not use, copy or modify this file, except in compliance with the 
 * license agreement you entered into with the copyright holders. For details
 * see accompanying license terms.
 */

package jhd.applicationframework.app.action.file;

import java.awt.event.ActionEvent;

import jhd.applicationframework.app.Application;
import jhd.applicationframework.app.View;
import jhd.applicationframework.app.action.AbstractApplicationAction;
import jhd.applicationframework.util.ResourceBundleUtil;

/**
 * Creates a new view.
 * <p>
 * This action is called when the user selects the New item in the File
 * menu.
 * <p>
 * If you want this behavior in your application, you have to create it
 * and put it in your {@code ApplicationModel} in method
 * {@link jhd.applicationframework.app.ApplicationModel#initApplication}.
 * <p>
 * This action is designed for applications which automatically create
 * a new view for each opened file. This action goes together with
 * {@link OpenFileAction} and {@link CloseFileAction}. It should
 * not be used together with {@link NewWindowAction}.
 *
 * @author Werner Randelshofer
 * @version $Id: NewFileAction.java 722 2010-11-26 08:49:25Z rawcoder $
 */
public class NewFileAction<V extends View> extends AbstractApplicationAction<V> {
    public final static String ID = "file.new";
    
    /** Creates a new instance. */
    public NewFileAction(Application<V> app) {
        this(app,ID);
    }
    public NewFileAction(Application<V> app, String id) {
        super(app);
        ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
        labels.configureAction(this, id);
    }
    
    
    public void actionPerformed(ActionEvent evt) {
        Application<V> app = getApplication();
        final V newView = app.createView();
        int multiOpenId = 1;
        for (V existingP : app.views()) {
            if (existingP.getURI() == null) {
                multiOpenId = Math.max(multiOpenId, existingP.getMultipleOpenId() + 1);
            }
        }
        newView.setMultipleOpenId(multiOpenId);
        app.add(newView);
        newView.execute(new Runnable() {
            
            public void run() {
                newView.clear();
            }
        });
        app.show(newView);
    }
}
