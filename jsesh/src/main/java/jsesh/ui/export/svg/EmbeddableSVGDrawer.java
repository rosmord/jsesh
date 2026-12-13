/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.export.svg;

import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.qenherkhopeshef.graphics.svg.SVGGraphics2D;
import org.qenherkhopeshef.graphics.svg.XMLUtils;

import jsesh.render.context.JSeshRenderContext;
import jsesh.ui.export.generic.AbtractExportDrawer;
import jsesh.utils.datatypes.DoubleDimensions;

/// Draws a text as an SVG document kept in memory, for the clipboard.
///
/// Unlike [SVGExporter], which writes a file, the result is a string
/// ([#getSvg()]), meant to be embedded in HTML. The size of the picture is
/// in points, given by the quadrat height passed to the constructor; the
/// margins of the render context are removed.
///
/// The root element gets a `viewBox`, and its `width` and `height` are
/// written in `pt`: the picture can then be resized (e.g. by the `width` of
/// an HTML `<img>`) and scaled instead of being cropped.
public class EmbeddableSVGDrawer extends AbtractExportDrawer {

    /// The `width` and `height` attributes of the root element, as
    /// [SVGGraphics2D] writes them (unitless, single quotes).
    private static final Pattern ROOT_SIZE = Pattern.compile(
            "(<svg\\b[^>]*?)\\swidth='[^']*'\\s+height='[^']*'");

    private final String mdc;
    private StringWriter out;

    /// Creates the drawer.
    ///
    /// @param renderContext the render context (its margins are ignored).
    /// @param cadratHeight the height of a quadrat, in points.
    /// @param mdc the MdC of the text, written in the SVG metadata; may be null.
    public EmbeddableSVGDrawer(JSeshRenderContext renderContext, double cadratHeight, String mdc) {
        super(renderContext.marginLessContext(), new FontRenderContext(null, true, true), cadratHeight);
        this.mdc = mdc;
    }

    @Override
    protected Graphics2D buildGraphics() {
        out = new StringWriter();
        try {
            SVGGraphics2D g = new SVGGraphics2D(out,
                    new DoubleDimensions(getScaledWidth(), getScaledHeight()));
            if (mdc != null) {
                g.declareNamespace("jsesh", SVGExporter.JSESH_SVG_NAMESPACE);
                g.addMetadata("<jsesh:mdc>" + XMLUtils.escapeText(mdc) + "</jsesh:mdc>");
            }
            return g;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /// The SVG document, once [#drawHieroglyphicText] has been called.
    ///
    /// @return the SVG source, or null if nothing was drawn (empty text).
    public String getSvg() {
        return out == null ? null : addViewBox(out.toString());
    }

    private String addViewBox(String svg) {
        Matcher m = ROOT_SIZE.matcher(svg);
        if (!m.find()) {
            return svg;
        }
        String w = String.format(Locale.ROOT, "%.3f", getScaledWidth());
        String h = String.format(Locale.ROOT, "%.3f", getScaledHeight());
        String size = " width='" + w + "pt' height='" + h + "pt' viewBox='0 0 " + w + " " + h + "'";
        return svg.substring(0, m.start()) + m.group(1) + size + svg.substring(m.end());
    }
}
