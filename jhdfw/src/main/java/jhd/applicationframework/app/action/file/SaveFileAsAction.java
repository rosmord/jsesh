/*
 * @(#)SaveFileAsAction.java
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
import jhd.applicationframework.util.ResourceBundleUtil;

/**
 * Presents an {@code URIChooser} and then saves the active view to the
 * specified location.
 * <p>
 * This action is called when the user selects the Save As item in the File
 * menu. The menu item is automatically created by the application.
 * <p>
 * If you want this behavior in your application, you have to create it
 * and put it in your {@code ApplicationModel} in method
 * {@link jhd.applicationframework.app.ApplicationModel#initApplication}.
 *
 * @author  Werner Randelshofer
 * @version $Id: SaveFileAsAction.java 717 2010-11-21 12:30:57Z rawcoder $
 */
public class SaveFileAsAction<V extends View> extends SaveFileAction<V> {
    public final static String ID = "file.saveAs";

    /** Creates a new instance. */
    public SaveFileAsAction(Application<V> app,  V view) {
        super(app, view, true);
        ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
        labels.configureAction(this, ID);
    }
}