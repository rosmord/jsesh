/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.render.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.font.FontRenderContext;

import org.junit.jupiter.api.Test;

import jsesh.document.DocumentPreferences;
import jsesh.glyphs.fonts.PredefinedFonts;
import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.model.LayoutSetting;
import jsesh.parser.MDCSyntaxError;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.render.style.DocumentPreferencesStyleConverter;
import jsesh.render.style.JSeshStyle;
import jsesh.render.view.ViewBuilder;

/// The default size of the squares of a hwt enclosure is a layout setting: it can be set
/// for the document, or for a zone.
public class HwtSquareSizeSettingTest {

    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
    private static final double EPSILON = 1e-6;
    private static final String HWT = "<h2-i-h3>[kern=no]";

    private double width(String mdc, JSeshStyle style) throws MDCSyntaxError {
        return new ViewBuilder().buildView(new MDCParserModelGenerator().parse(mdc),
                new JSeshRenderContext(style, PredefinedFonts.buildAllEmbeddedFonts()),
                new JSeshTechRenderContext(FRC, 1.0)).getWidth();
    }

    @Test
    public void defaultIsTheStyleOne() {
        // 6 points, one third of the default unit.
        assertEquals(6.0, JSeshStyle.DEFAULT.geometry().hwtSquareSize(), EPSILON);
        assertEquals(100.0 / 3, DocumentPreferencesStyleConverter.toDocumentPreferences(JSeshStyle.DEFAULT)
                .percent(LayoutSetting.HWT_SQUARE_SIZE), EPSILON);
    }

    private JSeshStyle withSquareSize(double percent) {
        DocumentPreferences prefs = new DocumentPreferences().with(LayoutSetting.HWT_SQUARE_SIZE, percent);
        return DocumentPreferencesStyleConverter.applyDocumentPreferences(prefs, JSeshStyle.DEFAULT);
    }

    @Test
    public void documentSetting() throws MDCSyntaxError {
        JSeshStyle big = withSquareSize(50);
        assertEquals(9.0, big.geometry().hwtSquareSize(), EPSILON);
        assertTrue(width(HWT, big) > width(HWT, JSeshStyle.DEFAULT) + 1);
        assertTrue(width(HWT, withSquareSize(20)) < width(HWT, JSeshStyle.DEFAULT) - 1);
    }

    @Test
    public void zoneSettingActsAsTheDocumentOne() throws MDCSyntaxError {
        double gainInDocument = width(HWT, withSquareSize(50)) - width(HWT, JSeshStyle.DEFAULT);
        double gainInZone = width("%zone[hwtsquaresize=50](" + HWT + ")", JSeshStyle.DEFAULT)
                - width("%zone(" + HWT + ")", JSeshStyle.DEFAULT);
        assertTrue(gainInZone > 1);
        assertEquals(gainInDocument, gainInZone, EPSILON);
    }

    @Test
    public void explicitSquareWins() throws MDCSyntaxError {
        String explicit = "<h2-i-h3>[kern=no,square=30]";
        assertEquals(width("%zone(" + explicit + ")", JSeshStyle.DEFAULT),
                width("%zone[hwtsquaresize=50](" + explicit + ")", JSeshStyle.DEFAULT), EPSILON);
    }
}
