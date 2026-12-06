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

import jsesh.glyphs.fonts.PredefinedFonts;
import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.parser.MDCSyntaxError;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.render.style.JSeshStyle;
import jsesh.render.view.MDCView;
import jsesh.render.view.ViewBuilder;

/// Layout of the margin notes: they take no room in their line, and lines (or
/// columns) are only moved apart when the space between them is too small.
public class MarginNoteLayoutTest {

    private static final double EPSILON = 1e-2;
    private static final JSeshStyle STYLE = JSeshStyle.DEFAULT;
    private static final double UNIT = STYLE.geometry().maxCadratHeight();

    private static JSeshTechRenderContext tech() {
        return new JSeshTechRenderContext(new FontRenderContext(null, true, true), 1.0);
    }

    private MDCView layout(String mdc, JSeshStyle style) throws MDCSyntaxError {
        return new ViewBuilder().buildView(new MDCParserModelGenerator().parse(mdc),
                new JSeshRenderContext(style, PredefinedFonts.buildAllEmbeddedFonts()), tech());
    }

    private MDCView layout(String mdc) throws MDCSyntaxError {
        return layout(mdc, STYLE);
    }

    private static double x(MDCView text, int i) {
        return text.getSubView(i).getPosition().x;
    }

    private static double y(MDCView text, int i) {
        return text.getSubView(i).getPosition().y;
    }

    private static double bottom(MDCView text, int i) {
        return y(text, i) + text.getSubView(i).getHeight();
    }

    private static double right(MDCView text, int i) {
        return x(text, i) + text.getSubView(i).getWidth();
    }

    @Test
    public void itTakesNoRoomInTheLine() throws MDCSyntaxError {
        MDCView with = layout("A1-%inmargin(A1-A1-A1-A1)-A1");
        MDCView without = layout("A1-A1");
        assertEquals(x(without, 1), x(with, 2), EPSILON);
    }

    @Test
    public void itIsAnchoredOnTheNextElementAboveTheLine() throws MDCSyntaxError {
        MDCView text = layout("A1-%inmargin[sep=20](A1)-A1");
        assertEquals(x(text, 2), x(text, 1), EPSILON);
        assertEquals(y(text, 2) - 0.2 * UNIT, bottom(text, 1), 1.0);
        assertTrue(y(text, 1) >= -EPSILON, "inside the document: " + y(text, 1));
    }

    @Test
    public void atTheEndItIsBelowAndTheDocumentContainsIt() throws MDCSyntaxError {
        MDCView text = layout("A1-%inmargin[pos=end,scale=100](A1)");
        assertTrue(y(text, 1) >= bottom(text, 0) - EPSILON);
        assertEquals(right(text, 0), x(text, 1), EPSILON);
        assertTrue(text.getHeight() >= bottom(text, 1) - EPSILON);
    }

    @Test
    public void linesAreOnlyMovedApartWhenNeeded() throws MDCSyntaxError {
        JSeshStyle wide = STYLE.copy().geometry(g -> g.lineSkip(10 * UNIT)).build();
        MDCView without = layout("A1-!A1-!A1", wide);
        MDCView with = layout("A1-!A1-%inmargin(A1)-!A1", wide);
        assertEquals(y(without, 2), y(with, 2), EPSILON);
        assertEquals(y(without, 4), y(with, 5), EPSILON);

        MDCView tight = layout("A1-!%inmargin[scale=100](A1)-A1");
        assertTrue(y(tight, 2) >= bottom(tight, 0) - EPSILON, "no overlap with the previous line");
        assertTrue(y(tight, 3) > y(layout("A1-!A1"), 2));
    }

    @Test
    public void bothSidesAddUp() throws MDCSyntaxError {
        MDCView text = layout("%inmargin[pos=end,scale=100](A1)-A1-!%inmargin[scale=100](A1)-A1");
        // Views: 0 below, 1 A1, 2 !, 3 above, 4 A1.
        assertTrue(y(text, 3) >= bottom(text, 0) - EPSILON);
    }

    @Test
    public void overlappingOnesAreStacked() throws MDCSyntaxError {
        MDCView text = layout("%inmargin(A1-A1-A1-A1)-A1-%inmargin(A1)-A1");
        assertTrue(bottom(text, 2) <= y(text, 0) + EPSILON);
        assertTrue(y(text, 2) >= -EPSILON);
    }

    @Test
    public void justificationIgnoresIt() throws MDCSyntaxError {
        String zone = "%zone[width=1000](A1-%inmargin(A1-A1)-A1-![align=justify]-A1)";
        MDCView content = layout(zone).getSubView(0).getFirstSubView();
        assertEquals(10 * UNIT, right(content, 2), EPSILON);
        // It follows its anchor.
        assertEquals(x(content, 2), x(content, 1), EPSILON);
    }

    @Test
    public void inColumnsStartIsOnTheLeftAndEndOnTheRight() throws MDCSyntaxError {
        for (String direction : new String[] { "lr", "rl" }) {
            MDCView content = layout("%zone[layout=columns,dir=" + direction
                    + "](%inmargin(A1)-A1-%inmargin[pos=end](A1)-A1)").getSubView(0).getFirstSubView();
            // Layout coordinates are mirrored at drawing time when right to left.
            assertTrue(right(content, 0) <= x(content, 1) + EPSILON, direction);
            assertTrue(x(content, 2) >= right(content, 1) - EPSILON, direction);
            assertTrue(x(content, 0) >= -EPSILON, direction);
            assertEquals(y(content, 3), y(content, 2), 1.0);
        }
    }

    @Test
    public void columnsAreMovedApart() throws MDCSyntaxError {
        MDCView content = layout("%zone[layout=columns](%inmargin[pos=end,scale=100](A1)-A1-!"
                + "%inmargin[scale=100](A1)-A1)").getSubView(0).getFirstSubView();
        assertTrue(x(content, 3) >= right(content, 0) - EPSILON);
    }

    @Test
    public void itFollowsItsAnchorToTheNextLine() throws MDCSyntaxError {
        MDCView content = layout("%zone[width=300](A1-A1-A1-%inmargin(A1)-A1)").getSubView(0).getFirstSubView();
        assertEquals(x(content, 4), x(content, 3), EPSILON);
        assertTrue(y(content, 4) > y(content, 0));
        assertTrue(y(content, 3) >= bottom(content, 0) - EPSILON);
    }

    @Test
    public void aTextWithOnlyAMarginNote() throws MDCSyntaxError {
        MDCView text = layout("%inmargin(A1)");
        assertTrue(y(text, 0) >= -EPSILON);
        assertTrue(text.getHeight() >= bottom(text, 0) - EPSILON);
    }

    @Test
    public void layingOutAgainGivesTheSameResult() throws MDCSyntaxError {
        MDCView text = layout("A1-%inmargin(A1)-!A1");
        double height = text.getHeight();
        double y = y(text, 1);
        new ViewBuilder().reLayout(text, new JSeshRenderContext(STYLE, PredefinedFonts.buildAllEmbeddedFonts()),
                tech());
        assertEquals(height, text.getHeight(), EPSILON);
        assertEquals(y, y(text, 1), EPSILON);
    }
}
