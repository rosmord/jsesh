/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.document.pictures;

import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.ByteArrayInputStream;
import java.io.IOException;

import com.github.weisj.jsvg.SVGDocument;
import com.github.weisj.jsvg.parser.LoaderContext;
import com.github.weisj.jsvg.parser.SVGLoader;
import com.github.weisj.jsvg.parser.resources.ResourcePolicy;
import com.github.weisj.jsvg.view.FloatSize;
import com.github.weisj.jsvg.view.ViewBox;

/// An SVG picture, ready to be drawn on any `Graphics2D`.
///
/// The SVG is first cleaned by [SvgSanitizer], then read by JSVG with no
/// access to external resources.
///
/// The drawing is made of Java2D calls, so it is vector on every output.
/// But the vector devices used for exports (EMF, WMF, PICT, EPS, SVG, PDF)
/// only draw shapes with plain colours: gradients, clips, masks, filters and
/// bitmaps may be lost there. The screen and bitmap exports are complete.
public final class SvgPicture {

    /// The size of a picture whose SVG gives none.
    private static final float DEFAULT_SIZE = 100f;

    private final SVGDocument document;
    private final double width;
    private final double height;

    private SvgPicture(SVGDocument document) {
        this.document = document;
        FloatSize size = document.size();
        this.width = size.width > 0 ? size.width : DEFAULT_SIZE;
        this.height = size.height > 0 ? size.height : DEFAULT_SIZE;
    }

    /// Reads an SVG picture.
    ///
    /// @param svg the SVG file, byte for byte (untrusted data).
    /// @return the picture.
    /// @throws IOException if the data is not an SVG file JSVG can read.
    public static SvgPicture read(byte[] svg) throws IOException {
        byte[] clean = SvgSanitizer.sanitize(svg);
        LoaderContext context = LoaderContext.builder()
                .externalResourcePolicy(ResourcePolicy.DENY_EXTERNAL)
                .build();
        SVGDocument document = new SVGLoader().load(new ByteArrayInputStream(clean), null, context);
        if (document == null) {
            throw new IOException("The SVG file could not be read");
        }
        return new SvgPicture(document);
    }

    /// The own width of the picture, in SVG user units (pixels).
    public double getWidth() {
        return width;
    }

    /// The own height of the picture, in SVG user units (pixels).
    public double getHeight() {
        return height;
    }

    /// Draws the picture in the box `(0, 0, w, h)`, scaled to fit, keeping
    /// its proportions (as SVG's `preserveAspectRatio="xMidYMid meet"`, unless
    /// the SVG says otherwise).
    ///
    /// @param g the graphics; it is not changed.
    /// @param w the width of the box.
    /// @param h the height of the box.
    public void draw(Graphics2D g, double w, double h) {
        if (w <= 0 || h <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            document.render((Component) null, g2, new ViewBox(0, 0, (float) w, (float) h));
        } finally {
            g2.dispose();
        }
    }
}
