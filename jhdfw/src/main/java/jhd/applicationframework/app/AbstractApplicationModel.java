/*
 * @(#)AbstractApplicationModel.java
 * 
 * Copyright (c) 2009-2010 by the original authors of JHotDraw and all its
 * contributors. All rights reserved.
 * 
 * You may not use, copy or modify this file, except in compliance with the 
 * license agreement you entered into with the copyright holders. For details
 * see accompanying license terms.
 */
package jhd.applicationframework.app;

import java.util.List;

import javax.swing.JFileChooser;
import javax.swing.JToolBar;

import jhd.applicationframework.beans.AbstractBean;
import jhd.applicationframework.gui.JFileURIChooser;
import jhd.applicationframework.gui.URIChooser;

/**
 * This abstract class can be extended to implement an {@link ApplicationModel}.
 *
 * @author Werner Randelshofer
 * @version $Id: AbstractApplicationModel.java 717 2010-11-21 12:30:57Z rawcoder $
 */
public abstract class AbstractApplicationModel<V extends View> extends AbstractBean
        implements ApplicationModel<V> {

    protected String name;
    protected String version;
    protected String copyright;
    protected Class<? extends V> viewClass;
    protected String viewClassName;
    public final static String NAME_PROPERTY = "name";
    public final static String VERSION_PROPERTY = "version";
    public final static String COPYRIGHT_PROPERTY = "copyright";
    public final static String VIEW_CLASS_NAME_PROPERTY = "viewClassName";
    public final static String VIEW_CLASS_PROPERTY = "viewClass";

    /** Creates a new instance. */
    public AbstractApplicationModel() {
    }

    public void setName(String newValue) {
        String oldValue = name;
        name = newValue;
        firePropertyChange(NAME_PROPERTY, oldValue, newValue);
    }

    
    public String getName() {
        return name;
    }

    public void setVersion(String newValue) {
        String oldValue = version;
        version = newValue;
        firePropertyChange(VERSION_PROPERTY, oldValue, newValue);
    }

    
    public String getVersion() {
        return version;
    }

    public void setCopyright(String newValue) {
        String oldValue = copyright;
        copyright = newValue;
        firePropertyChange(COPYRIGHT_PROPERTY, oldValue, newValue);
    }

    
    public String getCopyright() {
        return copyright;
    }

    /**
     * Use this method for best application startup performance.
     */
    public void setViewClassName(String newValue) {
        String oldValue = viewClassName;
        viewClassName = newValue;
        firePropertyChange(VIEW_CLASS_NAME_PROPERTY, oldValue, newValue);
    }

    /**
     * Use this method only, if setViewClassName() does not suit you.
     */
    public void setViewClass(Class<? extends V> newValue) {
        Class<? extends V> oldValue = viewClass;
        viewClass = newValue;
        firePropertyChange(VIEW_CLASS_PROPERTY, oldValue, newValue);
    }

    @SuppressWarnings("unchecked")
    public Class<? extends V> getViewClass() {
        if (viewClass == null) {
            if (viewClassName != null) {
                try {
                    viewClass = (Class<? extends V>) Class.forName(viewClassName);
                } catch (Exception e) {
                    InternalError error = new InternalError("unable to get view class");
                    error.initCause(e);
                    throw error;
                }
            }
        }
        return viewClass;
    }

    
    public V createView() {
        try {
            return getViewClass().getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            InternalError error = new InternalError("unable to create view");
            error.initCause(e);
            throw error;
        }
    }

    /**
     * Creates toolbars for the application.
     */
    
    public abstract List<JToolBar> createToolBars(Application<V> a,  V p);

    /** This method is empty. */
    
    public void initView(Application<V> a, V p) {
    }
    /** This method is empty. */
    
    public void destroyView(Application<V> a, V p) {
    }

    /** This method is empty. */
    
    public void initApplication(Application<V> a) {
    }
    /** This method is empty. */
    
    public void destroyApplication(Application<V> a) {
    }

    
    public URIChooser createOpenChooser(Application<V> a,  V v) {
        URIChooser c = new JFileURIChooser();

        return c;
    }
    
    public URIChooser createOpenDirectoryChooser(Application<V> a,  V v) {
        JFileURIChooser c = new JFileURIChooser();
        c.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        return c;
    }


    
    public URIChooser createSaveChooser(Application<V> a,  V v) {
        JFileURIChooser c = new JFileURIChooser();
        return c;
    }
    /** Returns createOpenChooser. */
    
    public URIChooser createImportChooser(Application<V> a,  V v) {
        return createOpenChooser(a,v);
    }

    /** Returns createSaveChooser. */
    
    public URIChooser createExportChooser(Application<V> a,  V v) {
        return createSaveChooser(a,v);
    }

  
}
