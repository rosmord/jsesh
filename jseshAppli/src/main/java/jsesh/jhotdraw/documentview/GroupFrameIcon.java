/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.documentview;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Rectangle2D;

import javax.swing.Icon;

/// An icon (usually the picture of a group, as `p:t`) drawn inside a square
/// dashed frame, which stands for the quadrat: it shows that the signs are
/// grouped into one quadrat, and not simply written one after the other.
///
/// The frame is drawn, so that it follows the colour of the component (light
/// or dark theme) and stays sharp on high resolution screens.
final class GroupFrameIcon implements Icon {

    /// The space between the frame and the picture, in pixels.
    private static final int PADDING = 3;

    private final Icon content;
    private final int size;

    /// @param content the picture of the group.
    GroupFrameIcon(Icon content) {
        this.content = content;
        this.size = Math.max(content.getIconWidth(), content.getIconHeight()) + 2 * PADDING;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fg = c.getForeground();
            int alpha = c.isEnabled() ? 140 : 60;
            g2.setColor(new Color(fg.getRed(), fg.getGreen(), fg.getBlue(), alpha));
            g2.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f,
                    new float[] { 2f, 2f }, 0f));
            g2.draw(new Rectangle2D.Double(x + 0.5, y + 0.5, size - 1, size - 1));
        } finally {
            g2.dispose();
        }
        int cx = x + (size - content.getIconWidth()) / 2;
        int cy = y + (size - content.getIconHeight()) / 2;
        content.paintIcon(c, g, cx, cy);
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
