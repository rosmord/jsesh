/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.clipboard;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import jsesh.glyphs.fonts.PredefinedFonts;
import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.model.HieroglyphicText;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.style.JSeshStyle;
import jsesh.ui.export.rtf.RTFExportGraphicFormat;
import jsesh.ui.export.rtf.RTFExportGranularity;
import jsesh.ui.export.rtf.RTFExportPreferences;
import jsesh.ui.export.rtf.RTFExporter;

/// The RTF put on the clipboard embeds EMF pictures, which must state their goal width.
public class RTFClipboardExportTest {

    private static String exportRtf(String mdc, RTFExportGranularity granularity) throws Exception {
        HieroglyphicText model = new MDCParserModelGenerator().parse(mdc);
        RTFExportPreferences prefs = new RTFExportPreferences(20, granularity, true,
                RTFExportGraphicFormat.EMF);
        JSeshRenderContext context = new JSeshRenderContext(JSeshStyle.DEFAULT,
                PredefinedFonts.buildAllEmbeddedFonts());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new RTFExporter(context, prefs).ExportModelTo(model, out);
        return out.toString(StandardCharsets.ISO_8859_1);
    }

    /// Returns the header of the (first) picture group: what lies between `\pict` and the hex data.
    private static String pictureIntro(String rtf) {
        int start = rtf.indexOf("\\pict");
        assertTrue(start >= 0, "no \\pict group in the RTF output");
        int end = rtf.indexOf("\\emfblip", start);
        assertTrue(end >= 0, "the picture is not an EMF one (no \\emfblip)");
        // The introduction goes on until the binary data begins.
        int dataStart = rtf.indexOf('\n', end);
        if (dataStart < 0) {
            dataStart = Math.min(rtf.length(), end + 200);
        }
        return rtf.substring(start, dataStart);
    }

    @Test
    public void emfPictureIntroContainsPicwgoal() throws Exception {
        String rtf = exportRtf("i-w-r:a-ra-m-p*t:pt", RTFExportGranularity.ONE_LARGE_PICTURE);
        assertTrue(pictureIntro(rtf).contains("\\picwgoal"), "missing \\picwgoal in: " + pictureIntro(rtf));
    }

    @Test
    public void everyCadratPictureContainsPicwgoal() throws Exception {
        String rtf = exportRtf("A1-N5", RTFExportGranularity.ONE_PICTURE_PER_CADRAT);
        assertTrue(pictureIntro(rtf).contains("\\picwgoal"), "missing \\picwgoal in: " + pictureIntro(rtf));
    }
}
