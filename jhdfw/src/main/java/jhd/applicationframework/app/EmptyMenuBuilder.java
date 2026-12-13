/*
 * @(#)EmptyMenuBuilder.java
 * 
 * Copyright (c) 2010 by the original authors of JHotDraw and all its
 * contributors. All rights reserved.
 * 
 * You may not use, copy or modify this file, except in compliance with the 
 * license agreement you entered into with the copyright holders. For details
 * see accompanying license terms.
 */

package jhd.applicationframework.app;

import java.util.List;

import javax.swing.JMenu;

/**
 * {@code EmptyMenuBuilder} provides empty implementations of the
 * {@code MenuBuilder} interface.
 *
 * @author Werner Randelshofer
 * @version 1.0 2010-11-14 Created.
 */
public class EmptyMenuBuilder<V extends View> implements MenuBuilder<V> {

    
    public void addPreferencesItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addExitItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addClearFileItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addNewWindowItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addNewFileItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addLoadFileItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addOpenFileItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addCloseFileItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addSaveFileItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addExportFileItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addPrintFileItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addOtherFileItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addUndoItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addClipboardItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addSelectionItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addFindItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addOtherEditItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addOtherViewItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addOtherMenus(List<JMenu> m, Application<V> app,  V v) {
    }

    
    public void addOtherWindowItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addHelpItems(JMenu m, Application<V> app,  V v) {
    }

    
    public void addAboutItems(JMenu m, Application<V> app,  V v) {
    }
}
