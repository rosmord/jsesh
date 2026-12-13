/*
 * @(#)ClearSelectionAction.java
 *
 * Copyright (c) 2008 by the original authors of JHotDraw and all its
 * contributors. All rights reserved.
 *
 * You may not use, copy or modify this file, except in compliance with the 
 * license agreement you entered into with the copyright holders. For details
 * see accompanying license terms.
 */
package jhd.applicationframework.app.action.edit;

import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;

import javax.swing.JComponent;
import javax.swing.text.JTextComponent;

import jhd.applicationframework.gui.EditableComponent;
import jhd.applicationframework.util.ResourceBundleUtil;

/**
 * Clears (de-selects) the selected region.
 * <p>
 * This action acts on the last {@link jhd.applicationframework.gui.EditableComponent} /
 * {@code JTextComponent} which had the focus when the {@code ActionEvent}
 * was generated.
 * <p>
 * This action is called when the user selects the Clear Selection item in the
 * Edit menu. The menu item is automatically created by the application.
 * <p>
 * If you want this behavior in your application, you have to create an action
 * with this ID and put it in your {@code ApplicationModel} in method
 * {@link jhd.applicationframework.app.ApplicationModel#initApplication}.
 * 
 * <hr>
 * <b>Design Patterns</b>
 *
 * <p><em>Framework</em><br>
 * The interfaces and classes listed below work together:
 * <br>
 * Contract: {@link jhd.applicationframework.gui.EditableComponent}, {@code JTextComponent}.<br>
 * Client: {@link jhd.applicationframework.app.action.edit.AbstractSelectionAction},
 * {@link jhd.applicationframework.app.action.edit.DeleteAction},
 * {@link jhd.applicationframework.app.action.edit.DuplicateAction},
 * {@link jhd.applicationframework.app.action.edit.SelectAllAction},
 * {@link jhd.applicationframework.app.action.edit.ClearSelectionAction}.
 * <hr>
 *
 * @author Werner Randelshofer.
 * @version $Id: ClearSelectionAction.java 717 2010-11-21 12:30:57Z rawcoder $
 */
public class ClearSelectionAction extends AbstractSelectionAction {

    public final static String ID = "edit.clearSelection";

    /** Creates a new instance which acts on the currently focused component. */
    public ClearSelectionAction() {
        this(null);
    }

    /** Creates a new instance which acts on the specified component.
     *
     * @param target The target of the action. Specify null for the currently
     * focused component.
     */
    public ClearSelectionAction( JComponent target) {
        super(target);
        ResourceBundleUtil labels = ResourceBundleUtil.getBundle("jhd.applicationframework.app.Labels");
        labels.configureAction(this, ID);
    }

    
    public void actionPerformed(ActionEvent evt) {
        JComponent c = target;
        if (c == null && (KeyboardFocusManager.getCurrentKeyboardFocusManager().
                getPermanentFocusOwner() instanceof JComponent)) {
            c = (JComponent) KeyboardFocusManager.getCurrentKeyboardFocusManager().
                    getPermanentFocusOwner();
        }
        if (c != null && c.isEnabled()) {
            if (c instanceof EditableComponent) {
                ((EditableComponent) c).clearSelection();
            } else if (c instanceof JTextComponent) {
                JTextComponent tc = ((JTextComponent) c);
                tc.select(tc.getSelectionStart(), tc.getSelectionStart());
            } else {
                c.getToolkit().beep();
            }
        }
    }

    
    protected void updateEnabled() {
        if (target != null) {
            setEnabled(target.isEnabled());
        }
    }
}
