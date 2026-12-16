/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/// What a [JMDCEditor] shows on screen beside the text itself: marks for the
/// invisible elements (kerning, line breaks, tabs), the limits of zones and
/// pages.
///
/// Only the editor is concerned: these options are not part of the style, they
/// are not saved with the document, and printing and exports never show them.
///
/// Each change fires a property change event, named after the option (see the
/// `..._PROPERTY` constants); the editor listens to them, and repaints itself.
public final class EditorDisplayOptions {

    /// Property fired by [#setShowKerningMarks(boolean)].
    public static final String SHOW_KERNING_MARKS_PROPERTY = "showKerningMarks";
    /// Property fired by [#setShowLineBreakMarks(boolean)].
    public static final String SHOW_LINE_BREAK_MARKS_PROPERTY = "showLineBreakMarks";
    /// Property fired by [#setShowZoneLimits(boolean)].
    public static final String SHOW_ZONE_LIMITS_PROPERTY = "showZoneLimits";
    /// Property fired by [#setShowTabs(boolean)].
    public static final String SHOW_TABS_PROPERTY = "showTabs";
    /// Property fired by [#setShowPageLimits(boolean)].
    public static final String SHOW_PAGE_LIMITS_PROPERTY = "showPageLimits";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);

    private boolean showKerningMarks = false;
    private boolean showLineBreakMarks = false;
    private boolean showZoneLimits = false;
    private boolean showTabs = false;
    private boolean showPageLimits = true;

    /// Shows kerning operators as marks, as paragraph marks in a word processor.
    ///
    /// @param show true to show the marks (default: false).
    public void setShowKerningMarks(boolean show) {
        boolean old = showKerningMarks;
        showKerningMarks = show;
        support.firePropertyChange(SHOW_KERNING_MARKS_PROPERTY, old, show);
    }

    public boolean isShowKerningMarks() {
        return showKerningMarks;
    }

    /// Shows explicit line breaks as marks, as paragraph marks in a word
    /// processor. Lines which are only wrapped to the window width get no mark.
    ///
    /// @param show true to show the marks (default: false).
    public void setShowLineBreakMarks(boolean show) {
        boolean old = showLineBreakMarks;
        showLineBreakMarks = show;
        support.firePropertyChange(SHOW_LINE_BREAK_MARKS_PROPERTY, old, show);
    }

    public boolean isShowLineBreakMarks() {
        return showLineBreakMarks;
    }

    /// Shows the limits of zones (`%zone(...)`), which are otherwise invisible.
    /// The zone around the cursor is highlighted.
    ///
    /// @param show true to show the limits (default: false).
    public void setShowZoneLimits(boolean show) {
        boolean old = showZoneLimits;
        showZoneLimits = show;
        support.firePropertyChange(SHOW_ZONE_LIMITS_PROPERTY, old, show);
    }

    public boolean isShowZoneLimits() {
        return showZoneLimits;
    }

    /// Shows the dynamic tabs (`%tab`), which are otherwise invisible: a blue
    /// mark at their tab stop, with the stop index.
    ///
    /// @param show true to show the tabs (default: false).
    public void setShowTabs(boolean show) {
        boolean old = showTabs;
        showTabs = show;
        support.firePropertyChange(SHOW_TABS_PROPERTY, old, show);
    }

    public boolean isShowTabs() {
        return showTabs;
    }

    /// Shows the limits of the pages (the edge of each page, and the area
    /// inside the margins), when the document has a page.
    ///
    /// @param show true to show the limits (default: true).
    public void setShowPageLimits(boolean show) {
        boolean old = showPageLimits;
        showPageLimits = show;
        support.firePropertyChange(SHOW_PAGE_LIMITS_PROPERTY, old, show);
    }

    public boolean isShowPageLimits() {
        return showPageLimits;
    }

    /// @param listener notified of each change of an option.
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    /// @param listener a listener added with [#addPropertyChangeListener(PropertyChangeListener)].
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        support.removePropertyChangeListener(listener);
    }
}
