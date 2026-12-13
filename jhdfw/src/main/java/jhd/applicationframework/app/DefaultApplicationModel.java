/*
 * @(#)DefaultApplicationModel.java
 *
 * Copyright (c) 1996-2010 by the original authors of JHotDraw and all its
 * contributors. All rights reserved.
 *
 * You may not use, copy or modify this file, except in compliance with the 
 * license agreement you entered into with the copyright holders. For details
 * see accompanying license terms.
 */
package jhd.applicationframework.app;

import java.util.Collections;
import java.util.List;

import javax.swing.ActionMap;
import javax.swing.JToolBar;

import jhd.applicationframework.app.action.edit.ClearSelectionAction;
import jhd.applicationframework.app.action.edit.CopyAction;
import jhd.applicationframework.app.action.edit.CutAction;
import jhd.applicationframework.app.action.edit.DeleteAction;
import jhd.applicationframework.app.action.edit.DuplicateAction;
import jhd.applicationframework.app.action.edit.PasteAction;
import jhd.applicationframework.app.action.edit.RedoAction;
import jhd.applicationframework.app.action.edit.SelectAllAction;
import jhd.applicationframework.app.action.edit.UndoAction;
import jhd.applicationframework.app.action.file.CloseFileAction;
import jhd.applicationframework.app.action.file.NewFileAction;
import jhd.applicationframework.app.action.file.OpenFileAction;
import jhd.applicationframework.app.action.file.SaveFileAction;
import jhd.applicationframework.app.action.file.SaveFileAsAction;
import jhd.applicationframework.app.View;

/**
 * An {@link ApplicationModel} which creates a default set of {@code Action}s
 * and which does not override any of the default menu bars nor create tool bars.
 * <p>
 * The following actions are created by the {@code createActionMap} method of
 * this model:
 * <ul>
 * <li>{@link NewFileAction}</li>
 * <li>{@link OpenFileAction}</li>
 * <li>{@link SaveFileAction}</li>
 * <li>{@link SaveFileAsAction}</li>
 * <li>{@link CloseFileAction}</li>
 *
 * <li>{@link UndoAction}</li>
 * <li>{@link RedoAction}</li>
 * <li>{@link CutAction}</li>
 * <li>{@link CopyAction}</li>
 * <li>{@link PasteAction}</li>
 * <li>{@link DeleteAction}</li>
 * <li>{@link DuplicateAction}</li>
 * <li>{@link SelectAllAction}</li>
 * <li>{@link ClearSelectionAction}</li>
 * </ul>
 *
 * <p>The {@code createMenu...} methods of this model return null, resulting in
 * a set of default menu bars created by the {@link Application} which holds
 * this model.
 *
 * @author Werner Randelshofer.
 * @version $Id: DefaultApplicationModel.java 717 2010-11-21 12:30:57Z rawcoder $
 */
public class DefaultApplicationModel<V extends View>
        extends AbstractApplicationModel<V> {
     private MenuBuilder<V> menuBuilder;

    /**
     * Does nothing.
     */
    
    public void initView(Application<V> a, V v) {
    }

    /**
     * Returns an {@code ActionMap} with a default set of actions (See
     * class comments).
     */
    
    public ActionMap createActionMap(Application<V> a,  V v) {
        ActionMap m=new ActionMap();
        m.put(NewFileAction.ID, new NewFileAction<>(a));
        m.put(OpenFileAction.ID, new OpenFileAction<>(a));
        m.put(SaveFileAction.ID, new SaveFileAction<>(a,v));
        m.put(SaveFileAsAction.ID, new SaveFileAsAction<>(a,v));
        m.put(CloseFileAction.ID, new CloseFileAction<>(a,v));

        m.put(UndoAction.ID, new UndoAction<>(a,v));
        m.put(RedoAction.ID, new RedoAction<>(a,v));
        m.put(CutAction.ID, new CutAction());
        m.put(CopyAction.ID, new CopyAction());
        m.put(PasteAction.ID, new PasteAction());
        m.put(DeleteAction.ID, new DeleteAction());
        m.put(DuplicateAction.ID, new DuplicateAction());
        m.put(SelectAllAction.ID, new SelectAllAction());
        m.put(ClearSelectionAction.ID, new ClearSelectionAction());
        return m;
    }

    /** Returns an empty unmodifiable list. */
    
    public List<JToolBar> createToolBars(Application<V> app,  V p) {
        return Collections.emptyList();
    }

    /** Creates the DefaultMenuBuilder. */
    protected MenuBuilder<V> createMenuBuilder() {
        return new DefaultMenuBuilder<>();
    }

    
    public MenuBuilder<V> getMenuBuilder() {
        if (menuBuilder==null) {
            menuBuilder=createMenuBuilder();
        }
        return menuBuilder;
    }

    public void setMenuBuilder( MenuBuilder<V> newValue) {
        menuBuilder = newValue;
    }

}
