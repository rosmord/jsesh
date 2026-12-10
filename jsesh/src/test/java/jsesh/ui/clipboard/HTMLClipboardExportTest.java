/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.clipboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.datatransfer.DataFlavor;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;

import jsesh.glyphs.fonts.PredefinedFonts;
import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.style.JSeshStyle;
import jsesh.ui.export.rtf.RTFExportGranularity;
import jsesh.ui.export.rtf.RTFExportPreferences;

/// The HTML flavor: SVG pictures for the hieroglyphs, HTML text for the rest.
public class HTMLClipboardExportTest {

    private static String html(String mdc, RTFExportGranularity granularity) throws Exception {
        JSeshRenderContext context = new JSeshRenderContext(JSeshStyle.DEFAULT,
                PredefinedFonts.buildAllEmbeddedFonts());
        RTFExportPreferences prefs = new RTFExportPreferences().copy().exportGranularity(granularity).build();
        return (String) new MDCModelTransferable(new DataFlavor[] { JSeshPasteFlavors.HTMLFlavor },
                new MDCParserModelGenerator().parse(mdc), prefs, context)
                .getTransferData(JSeshPasteFlavors.HTMLFlavor);
    }

    private static int count(String s, String part) {
        return s.split(Pattern.quote(part), -1).length - 1;
    }

    @Test
    public void imgHoldsAWellFormedScalableSvg() throws Exception {
        String html = html("i-w-r:a-C1", RTFExportGranularity.ONE_LARGE_PICTURE);
        assertEquals(1, count(html, "<img "), html);
        assertTrue(html.contains("alt=\"i-w-r:a-C1\""), html);
        Matcher m = Pattern.compile("base64,([A-Za-z0-9+/=]+)\"").matcher(html);
        assertTrue(m.find());
        byte[] svg = Base64.getDecoder().decode(m.group(1));
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new ByteArrayInputStream(svg));
        assertEquals("svg", doc.getDocumentElement().getTagName());
        // Without a viewBox, the picture would be cropped instead of scaled to the <img> size.
        assertTrue(doc.getDocumentElement().getAttribute("viewBox").startsWith("0 0 "));
        assertTrue(doc.getDocumentElement().getAttribute("width").endsWith("pt"));
        assertTrue(new String(svg, StandardCharsets.UTF_8).contains("<path"), "no drawing in the SVG");
    }

    @Test
    public void granularityDecidesTheNumberOfPictures() throws Exception {
        String mdc = "A1-N5-+lhello+s-G17-D21";
        assertEquals(4, count(html(mdc, RTFExportGranularity.ONE_PICTURE_PER_CADRAT), "<img "));
        assertEquals(2, count(html(mdc, RTFExportGranularity.GROUPED_CADRATS), "<img "));
        String one = html(mdc, RTFExportGranularity.ONE_LARGE_PICTURE);
        assertEquals(1, count(one, "<img "));
        assertFalse(one.contains("hello</span>"), "text is part of the picture");
    }

    @Test
    public void alphabeticTextIsHtmlTextWithItsFont() throws Exception {
        String html = html("A1-+lplain +bbold +iitalic +txpr+s-A1", RTFExportGranularity.GROUPED_CADRATS);
        assertTrue(html.contains("font-family:serif;font-weight:normal;font-style:normal\">plain </span>"), html);
        assertTrue(html.contains("font-weight:bold;font-style:normal\">bold </span>"), html);
        assertTrue(html.contains("font-style:italic\">italic </span>"), html);
        // Transliteration in Unicode, in its own font.
        assertTrue(html.contains("EgyptoSerif"), html);
        assertTrue(html.contains(">ḫpr</span>"), html);
    }

    @Test
    public void lineBreaksMakeParagraphs() throws Exception {
        String html = html("A1-!G17", RTFExportGranularity.ONE_PICTURE_PER_CADRAT);
        assertEquals(2, count(html, "<p>"), html);
    }

    @Test
    public void emptyTextGivesAnEmptyBody() throws Exception {
        assertTrue(html("", RTFExportGranularity.GROUPED_CADRATS).contains("<body></body>"));
    }
}
