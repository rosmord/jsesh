/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.export.html;

import java.awt.Color;
import java.awt.Font;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

import jsesh.io.mdc.MdCModelWriter;
import jsesh.model.AlphabeticCharacter;
import jsesh.model.HieroglyphicText;
import jsesh.model.LineBreak;
import jsesh.model.MdcComment;
import jsesh.model.ModelElementDeepAdapter;
import jsesh.model.PageBreak;
import jsesh.model.TopItem;
import jsesh.model.constants.ScriptCode;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.model.tools.AlphabeticRuns;
import jsesh.model.transliteration.TransliterationEncoding;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.style.FontSpecification;
import jsesh.ui.export.rtf.RTFExportGranularity;
import jsesh.ui.export.rtf.RTFExportPreferences;
import jsesh.ui.export.svg.EmbeddableSVGDrawer;
import jsesh.utils.resources.ResourcesManager;

/// Exports a text as an HTML document for the clipboard, for applications
/// which read HTML (web applications, LibreOffice...).
///
/// It follows the RTF clipboard export ([jsesh.ui.export.rtf.RTFExporter]):
/// the granularity and the quadrat height of the [RTFExportPreferences]
/// decide how the hieroglyphs are cut into SVG pictures, and the alphabetic
/// text (`+l ... +s`, transliteration...) is written as HTML text, in the
/// fonts of the style. Each line of the text is a paragraph.
///
/// The pictures are `<img>` elements with a `data:` URI, with the MdC as
/// alternative text. Inline `<svg>` elements were tried, but the targets
/// tested (LibreOffice, Word for the web) drop them when importing HTML.
///
/// Transliteration is always written in Unicode: the MdC transliteration
/// font is unlikely to be available in the target application.
/// 
/// RTF is still the most reliable copy/paste format for JSesh among platforms.
/// This one will probably produce larger files, but may have an advantage in the long run:
/// The output is easier to enrich than RTF, which is quite limited.
public class HTMLClipboardExporter {

    private JSeshRenderContext renderContext;
    private final RTFExportPreferences preferences;
    private final StringBuilder html = new StringBuilder();

    /// Creates the exporter.
    ///
    /// @param renderContext the render context of the text.
    /// @param preferences the RTF export preferences (granularity, quadrat height).
    public HTMLClipboardExporter(JSeshRenderContext renderContext,
            RTFExportPreferences preferences) {
        // Same as the RTF export: a light gray for shading.
        this.renderContext = renderContext.copy().jseshStyle(s -> s.painting(
                col -> col.grayColor(new Color(200, 200, 200)))).build();
        this.preferences = preferences;
    }

    /// Builds the HTML document.
    ///
    /// @param text the text to export.
    /// @return a complete HTML document (empty body for an empty text).
    public String export(HieroglyphicText text) {
        html.setLength(0);
        html.append("<html><head><meta charset=\"utf-8\"></head><body>");
        if (text.getNumberOfChildren() > 0) {
            if (shouldExportAsOnePicture()) {
                writePicture(text);
            } else {
                // Each picture is drawn left to right and horizontally, as in the RTF export.
                renderContext = renderContext.copy().jseshStyle(s -> s.options(opt -> opt
                        .textDirection(TextDirection.LEFT_TO_RIGHT)
                        .textOrientation(TextOrientation.HORIZONTAL))).build();
                html.append("<p>");
                ExporterAux aux = new ExporterAux();
                text.accept(aux);
                aux.flushElements();
                html.append("</p>");
            }
        }
        html.append("</body></html>");
        return html.toString();
    }

    /// Same rule as the RTF export: one picture if asked, or if the text is
    /// right to left or in columns and its layout must be kept.
    private boolean shouldExportAsOnePicture() {
        if (preferences.exportGranularity().equals(RTFExportGranularity.ONE_LARGE_PICTURE)) {
            return true;
        } else if (preferences.respectOriginalTextLayout()) {
            var opt = renderContext.jseshStyle().options();
            return opt.textDirection().equals(TextDirection.RIGHT_TO_LEFT)
                    || opt.textOrientation().equals(TextOrientation.VERTICAL);
        } else {
            return false;
        }
    }

    /// Should the hieroglyphs between two pieces of text be drawn as one picture?
    private boolean groupsPictures() {
        return renderContext.jseshStyle().options().textDirection().equals(TextDirection.RIGHT_TO_LEFT)
                || preferences.exportGranularity().equals(RTFExportGranularity.GROUPED_CADRATS);
    }

    /// Writes `text` as one picture.
    private void writePicture(HieroglyphicText text) {
        String mdc = new MdCModelWriter().toMdC(text);
        EmbeddableSVGDrawer drawer = new EmbeddableSVGDrawer(renderContext,
                preferences.cadratHeight(), mdc);
        drawer.drawHieroglyphicText(text);
        String svg = drawer.getSvg();
        if (svg == null) {
            return;
        }
        html.append("<img src=\"data:image/svg+xml;base64,")
                .append(Base64.getEncoder().encodeToString(svg.getBytes(StandardCharsets.UTF_8)))
                .append("\" width=\"").append(cssPixels(drawer.getScaledWidth()))
                .append("\" height=\"").append(cssPixels(drawer.getScaledHeight()))
                .append("\" alt=\"").append(escape(mdc))
                .append("\">");
    }

    /// Converts points (72 per inch) into CSS pixels (96 per inch).
    private static String cssPixels(double points) {
        return String.format(Locale.ROOT, "%.0f", Math.ceil(points * 4 / 3));
    }

    /// Writes a run of alphabetic text, in the font of its script.
    private void writeText(ScriptCode script, HieroglyphicText t, int start, int end) {
        FontSpecification fonts = renderContext.jseshStyle().fonts();
        TransliterationEncoding styleEncoding = fonts.transliterationEncoding();
        TransliterationEncoding encoding = new TransliterationEncoding(true,
                styleEncoding.getYodChoice(), styleEncoding.isGardinerQofUsed());
        Font font = fonts.getFont(script);
        if (script == ScriptCode.TRANSLITERATION && !styleEncoding.isTranslitUnicode()) {
            // The style's font expects the MdC encoding, not Unicode.
            font = ResourcesManager.getInstance().getUnicodeTransliterationFont();
        }
        html.append("<span style=\"").append(escape(cssFont(font))).append("\">")
                .append(escape(AlphabeticRuns.displayText(t, start, end, encoding)))
                .append("</span>");
    }

    /// The CSS for a font: its family, with a generic fallback, and its
    /// style. The size is left to the target, as in the RTF export.
    static String cssFont(Font font) {
        String family = font.getFamily();
        // Java's logical fonts have no meaning outside Java: only their generic family is kept.
        boolean logical = switch (family) {
            case "Serif", "SansSerif", "Monospaced", "Dialog", "DialogInput" -> true;
            default -> false;
        };
        String generic = switch (family) {
            case "SansSerif", "Dialog", "DialogInput" -> "sans-serif";
            case "Monospaced" -> "monospace";
            default -> "serif";
        };
        StringBuilder css = new StringBuilder("font-family:");
        if (!logical) {
            css.append('"').append(family.replace("\"", "")).append("\",");
        }
        css.append(generic)
                .append(";font-weight:").append(font.isBold() ? "bold" : "normal")
                .append(";font-style:").append(font.isItalic() ? "italic" : "normal");
        return css.toString();
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("\"", "&quot;")
                .replace("<", "&lt;").replace(">", "&gt;");
    }

    /// Walks the text, as `RTFExporter.RTFExporterAux` does.
    private class ExporterAux extends ModelElementDeepAdapter {

        /// The hieroglyphs waiting to be drawn as one picture, when
        /// [#groupsPictures()].
        private HieroglyphicText toDraw = null;

        @Override
        public void visitHieroglyphicText(HieroglyphicText t) {
            int i = 0;
            while (i < t.getNumberOfChildren()) {
                if (t.getTopItemAt(i) instanceof AlphabeticCharacter c) {
                    int end = AlphabeticRuns.runEnd(t, i, false);
                    flushElements();
                    writeText(c.getScript(), t, i, end);
                    i = end;
                } else {
                    t.getTopItemAt(i).accept(this);
                    i++;
                }
            }
        }

        /// Comments are not exported.
        @Override
        public void visitComment(MdcComment c) {
            flushElements();
        }

        @Override
        public void visitLineBreak(LineBreak b) {
            flushElements();
            html.append("</p><p>");
        }

        @Override
        public void visitPageBreak(PageBreak b) {
            flushElements();
            html.append("</p><p>");
        }

        @Override
        public void visitTopItem(TopItem t) {
            if (groupsPictures()) {
                if (toDraw == null) {
                    toDraw = new HieroglyphicText();
                }
                toDraw.addTopItem((TopItem) t.deepCopy());
            } else {
                HieroglyphicText single = new HieroglyphicText();
                single.addTopItem((TopItem) t.deepCopy());
                writePicture(single);
            }
        }

        void flushElements() {
            if (toDraw != null) {
                writePicture(toDraw);
                toDraw = null;
            }
        }
    }
}
