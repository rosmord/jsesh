/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.utils.swing;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;

import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

/// A [FlowLayout] whose preferred size takes the line breaks into account.
///
/// A plain [FlowLayout] wraps its components when it lays them out, but its
/// preferred size is always a single line: the parent layout then gives it the
/// height of one line, and the following lines are cut. This layout computes its
/// preferred height for the width the container actually has (or, before the
/// first layout, for the width of its nearest ancestor).
@SuppressWarnings("serial")
public class WrapLayout extends FlowLayout {

    /// Creates a left-aligned layout (leading, in right-to-left orientation).
    ///
    /// @param hgap horizontal gap between the components.
    /// @param vgap vertical gap between the lines.
    public WrapLayout(int hgap, int vgap) {
        super(LEADING, hgap, vgap);
    }

    @Override
    public Dimension preferredLayoutSize(Container target) {
        return layoutSize(target, true);
    }

    @Override
    public Dimension minimumLayoutSize(Container target) {
        Dimension minimum = layoutSize(target, false);
        minimum.width -= getHgap() + 1;
        return minimum;
    }

    private Dimension layoutSize(Container target, boolean preferred) {
        synchronized (target.getTreeLock()) {
            int targetWidth = availableWidth(target);
            Insets insets = target.getInsets();
            int horizontalInsetsAndGap = insets.left + insets.right + getHgap() * 2;
            int maxWidth = targetWidth - horizontalInsetsAndGap;

            Dimension result = new Dimension(0, 0);
            int rowWidth = 0;
            int rowHeight = 0;

            for (Component component : target.getComponents()) {
                if (!component.isVisible()) {
                    continue;
                }
                Dimension d = preferred ? component.getPreferredSize() : component.getMinimumSize();
                if (rowWidth > 0 && rowWidth + getHgap() + d.width > maxWidth) {
                    addRow(result, rowWidth, rowHeight);
                    rowWidth = 0;
                    rowHeight = 0;
                }
                if (rowWidth > 0) {
                    rowWidth += getHgap();
                }
                rowWidth += d.width;
                rowHeight = Math.max(rowHeight, d.height);
            }
            addRow(result, rowWidth, rowHeight);

            result.width += horizontalInsetsAndGap;
            result.height += insets.top + insets.bottom + getVgap() * 2;
            // Inside a scroll pane, don't ask for more than what is visible:
            // the lines are wrapped instead.
            Container scrollPane = (Container) SwingUtilities.getAncestorOfClass(JScrollPane.class, target);
            if (scrollPane != null && target.isValid()) {
                result.width -= getHgap() + 1;
            }
            return result;
        }
    }

    /// The width in which the components should fit.
    private static int availableWidth(Container target) {
        int width = target.getSize().width;
        Container container = target;
        // Before the first layout, the target has no size: use its ancestors'.
        while (width == 0 && container.getParent() != null) {
            container = container.getParent();
            width = container.getSize().width;
        }
        return width == 0 ? Integer.MAX_VALUE : width;
    }

    private void addRow(Dimension dimension, int rowWidth, int rowHeight) {
        if (rowWidth == 0) {
            return;
        }
        dimension.width = Math.max(dimension.width, rowWidth);
        if (dimension.height > 0) {
            dimension.height += getVgap();
        }
        dimension.height += rowHeight;
    }
}
