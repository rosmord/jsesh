/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.documentview;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;

import javax.swing.SwingUtilities;

/// Lays out the parts of the document toolbar on one row when the window is
/// wide enough, and one under the other when it is not.
///
/// On one row, each part gets its preferred width, except the last one, which
/// takes what is left (so that a glue in it pushes its last commands to the
/// right). One under the other, each part takes the whole width.
///
/// The height depends on the width: when a resize changes the number of rows,
/// the container asks for a new layout of its parent.
final class FoldingToolBarLayout implements LayoutManager {

    /// The space between two parts on the same row.
    private static final int GAP = 8;

    /// Did the last layout put the parts on one row?
    private boolean lastOnOneRow = true;

    @Override
    public void addLayoutComponent(String name, Component comp) {
    }

    @Override
    public void removeLayoutComponent(Component comp) {
    }

    /// Do the parts fit on one row in the given width?
    ///
    /// @param width the width available, without the insets; 0 or less means
    ///              unknown (the container isn't laid out yet).
    boolean fitsOnOneRow(Container parent, int width) {
        return width <= 0 || oneRowWidth(parent) <= width;
    }

    private static int oneRowWidth(Container parent) {
        int width = 0;
        int visible = 0;
        for (Component c : parent.getComponents()) {
            if (c.isVisible()) {
                width += c.getPreferredSize().width;
                visible++;
            }
        }
        return width + Math.max(0, visible - 1) * GAP;
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        Insets insets = parent.getInsets();
        int available = parent.getWidth() - insets.left - insets.right;
        int width = 0;
        int height = 0;
        if (fitsOnOneRow(parent, available)) {
            width = oneRowWidth(parent);
            for (Component c : parent.getComponents()) {
                if (c.isVisible()) {
                    height = Math.max(height, c.getPreferredSize().height);
                }
            }
        } else {
            for (Component c : parent.getComponents()) {
                if (c.isVisible()) {
                    Dimension d = c.getPreferredSize();
                    width = Math.max(width, d.width);
                    height += d.height;
                }
            }
        }
        return new Dimension(width + insets.left + insets.right, height + insets.top + insets.bottom);
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return preferredLayoutSize(parent);
    }

    @Override
    public void layoutContainer(Container parent) {
        Insets insets = parent.getInsets();
        int x = insets.left;
        int y = insets.top;
        int available = parent.getWidth() - insets.left - insets.right;
        boolean oneRow = fitsOnOneRow(parent, available);
        Component[] parts = parent.getComponents();
        if (oneRow) {
            int height = parent.getHeight() - insets.top - insets.bottom;
            int last = lastVisible(parts);
            for (int i = 0; i < parts.length; i++) {
                if (!parts[i].isVisible()) {
                    continue;
                }
                int w = i == last ? Math.max(0, insets.left + available - x) : parts[i].getPreferredSize().width;
                parts[i].setBounds(x, y, w, height);
                x += w + GAP;
            }
        } else {
            for (Component part : parts) {
                if (part.isVisible()) {
                    int h = part.getPreferredSize().height;
                    part.setBounds(x, y, available, h);
                    y += h;
                }
            }
        }
        if (oneRow != lastOnOneRow) {
            // The height computed by the parent was for the other number of
            // rows: ask for a new layout, once this one is over.
            lastOnOneRow = oneRow;
            SwingUtilities.invokeLater(parent::revalidate);
        }
    }

    private static int lastVisible(Component[] parts) {
        for (int i = parts.length - 1; i >= 0; i--) {
            if (parts[i].isVisible()) {
                return i;
            }
        }
        return -1;
    }
}
