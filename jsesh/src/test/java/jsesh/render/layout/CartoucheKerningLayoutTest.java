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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import jsesh.glyphs.fonts.PredefinedFonts;
import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.model.Cartouche;
import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.parser.MDCSyntaxError;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.render.style.CartoucheSizeHelper;
import jsesh.render.style.JSeshStyle;
import jsesh.render.view.MDCView;
import jsesh.render.view.ViewBuilder;
import jsesh.sharedvocabulary.CartouchePart;
import jsesh.sharedvocabulary.CartoucheType;

/// The ends of a cartouche behave as if there was a kerning between the loop and the
/// content: small signs slip into the bulge of the loop.
public class CartoucheKerningLayoutTest {

    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
    private static final double EPSILON = 1e-6;
    private static final JSeshStyle DEFAULT = JSeshStyle.DEFAULT;
    private static final double LOOP = CartoucheSizeHelper.computeCartouchePartLength(DEFAULT,
            CartoucheType.CARTOUCHE, CartouchePart.FIRST);

    private MDCView layout(String mdc, TextOrientation orientation, TextDirection direction) throws MDCSyntaxError {
        JSeshStyle style = DEFAULT.copy()
                .options(o -> o.textOrientation(orientation).textDirection(direction)).build();
        return new ViewBuilder().buildView(new MDCParserModelGenerator().parse(mdc),
                new JSeshRenderContext(style, PredefinedFonts.buildAllEmbeddedFonts()),
                new JSeshTechRenderContext(FRC, 1.0));
    }

    /// The view of the (only) cartouche of a text.
    private MDCView cartouche(String mdc, TextOrientation orientation, TextDirection direction)
            throws MDCSyntaxError {
        MDCView view = layout(mdc, orientation, direction);
        while (!(view.getModel() instanceof Cartouche)) {
            view = view.getFirstSubView();
        }
        return view;
    }

    private MDCView horizontal(String mdc) throws MDCSyntaxError {
        return cartouche(mdc, TextOrientation.HORIZONTAL, TextDirection.LEFT_TO_RIGHT);
    }

    @Test
    void smallSignSlipsIntoTheBulge() throws MDCSyntaxError {
        MDCView c = horizontal("<-ra-wsr-s-C10->");
        MDCView content = c.getFirstSubView();
        // Closer to the start than the chord (the loop's length).
        assertTrue(content.getPosition().x < LOOP - 1, "content at " + content.getPosition().x);
        assertTrue(content.getPosition().x >= 0);
    }

    @Test
    void tallSignKeepsTheUsualLayout() throws MDCSyntaxError {
        MDCView c = horizontal("<-A1->");
        MDCView content = c.getFirstSubView();
        assertEquals(LOOP, content.getPosition().x, EPSILON);
        // The usual size: loops (start, then end with the cartouche line) around the content.
        double end = CartoucheSizeHelper.computeCartouchePartLength(DEFAULT, CartoucheType.CARTOUCHE,
                CartouchePart.SECOND);
        assertEquals(LOOP + content.getWidth() + end, c.getWidth(), EPSILON);
    }

    @Test
    void theEndKernsToo() throws MDCSyntaxError {
        MDCView c = horizontal("<-mn-ra->");
        MDCView content = c.getFirstSubView();
        double end = CartoucheSizeHelper.computeCartouchePartLength(DEFAULT, CartoucheType.CARTOUCHE,
                CartouchePart.SECOND);
        assertTrue(c.getWidth() < content.getPosition().x + content.getWidth() + end - 1);
    }

    @Test
    void cartoucheIsNeverShorterThanItsTwoChords() throws MDCSyntaxError {
        MDCView c = horizontal("<-ra->");
        // Both loops fit, chord against chord at the worst.
        assertTrue(c.getWidth() >= LOOP + LOOP - EPSILON, "width " + c.getWidth());
        assertTrue(c.getFirstSubView().getPosition().x >= 0);
    }

    @Test
    void rightToLeftHasTheSameSize() throws MDCSyntaxError {
        for (String mdc : new String[] { "<-ra-wsr-s-C10->", "<-mn-ra->", "<-A1->" }) {
            assertEquals(horizontal(mdc).getWidth(),
                    cartouche(mdc, TextOrientation.HORIZONTAL, TextDirection.RIGHT_TO_LEFT).getWidth(), EPSILON, mdc);
        }
    }

    @Test
    void columnsKernAlongTheColumn() throws MDCSyntaxError {
        MDCView c = cartouche("<-ra-wsr-s-C10->", TextOrientation.VERTICAL, TextDirection.LEFT_TO_RIGHT);
        MDCView content = c.getFirstSubView();
        assertTrue(content.getPosition().y < LOOP - 1, "content at " + content.getPosition().y);
        assertTrue(content.getPosition().y >= 0);
        // The width of a column cartouche does not change.
        assertEquals(c.getWidth(), DEFAULT.geometry().maxCadratWidth() + 2 * (DEFAULT.geometry().cartoucheMargin() + DEFAULT.geometry().cartoucheLineWidth()),
                EPSILON);
    }

    @Test
    void noKernOptionKeepsTheChords() throws MDCSyntaxError {
        double end = CartoucheSizeHelper.computeCartouchePartLength(DEFAULT, CartoucheType.CARTOUCHE,
                CartouchePart.SECOND);
        for (TextDirection direction : TextDirection.values()) {
            MDCView c = cartouche("<-ra-wsr-s-C10->[kern=no]", TextOrientation.HORIZONTAL, direction);
            MDCView content = c.getFirstSubView();
            assertEquals(LOOP, content.getPosition().x, EPSILON);
            assertEquals(LOOP + content.getWidth() + end, c.getWidth(), EPSILON);
        }
        MDCView column = cartouche("<-ra-wsr-s-C10->[kern=no]", TextOrientation.VERTICAL, TextDirection.LEFT_TO_RIGHT);
        assertEquals(LOOP, column.getFirstSubView().getPosition().y, EPSILON);
    }

    @Test
    void aSpaceAtTheEndIsRespected() throws MDCSyntaxError {
        MDCView c = horizontal("<-d-..->");
        MDCView content = c.getFirstSubView();
        double end = CartoucheSizeHelper.computeCartouchePartLength(DEFAULT, CartoucheType.CARTOUCHE,
                CartouchePart.SECOND);
        // The end of the content is at the chord: the cursor after the space is inside the cartouche.
        assertEquals(content.getPosition().x + content.getWidth() + end, c.getWidth(), EPSILON);
    }

    @Test
    void aSpaceAtTheStartIsRespected() throws MDCSyntaxError {
        assertEquals(LOOP, horizontal("<-..-d->").getFirstSubView().getPosition().x, EPSILON);
    }

    @Test
    void noLoopNoKerning() throws MDCSyntaxError {
        // A cartouche without loops (hwt) is not changed.
        MDCView c = horizontal("<h-ra-wsr-s-C10-1>");
        assertEquals(c.getFirstSubView().getPosition().x,
                CartoucheSizeHelper.computeCartouchePartLength(DEFAULT, CartoucheType.HWT, CartouchePart.FIRST)
                        + 0,
                EPSILON);
    }

    @Test
    void circularEnclosureKernsToo() throws MDCSyntaxError {
        double loop = CartoucheSizeHelper.computeCartouchePartLength(DEFAULT, CartoucheType.CIRCULAR_ENCLOSURE,
                CartouchePart.FIRST);
        MDCView c = horizontal("<g1-ra-wsr-s-C10-g2>");
        assertTrue(c.getFirstSubView().getPosition().x < loop - 1);
        assertTrue(c.getFirstSubView().getPosition().x >= 0);
        // A tall sign does not move, and [kern=no] keeps the chords.
        assertEquals(loop, horizontal("<g1-A1-g2>").getFirstSubView().getPosition().x, EPSILON);
        assertEquals(loop, horizontal("<g1-ra-wsr-s-C10-g2>[kern=no]").getFirstSubView().getPosition().x, EPSILON);
        MDCView column = cartouche("<g1-ra-wsr-s-C10-g2>", TextOrientation.VERTICAL, TextDirection.LEFT_TO_RIGHT);
        assertTrue(column.getFirstSubView().getPosition().y < loop - 1);
        // The size does not depend on the direction.
        assertEquals(c.getWidth(),
                cartouche("<g1-ra-wsr-s-C10-g2>", TextOrientation.HORIZONTAL, TextDirection.RIGHT_TO_LEFT).getWidth(),
                EPSILON);
    }

    /// The width of a hwt as laid out without any kerning.
    private double unkernedHwtWidth(String mdc) throws MDCSyntaxError {
        MDCView c = horizontal(mdc + "[kern=no]");
        return c.getWidth();
    }

    @Test
    void signAboveTheSquareSlipsOverIt() throws MDCSyntaxError {
        // t:. has the t at the top: it can go over the square of the bottom corner.
        String mdc = "<h1-H-bit-t:.-h2>";
        assertTrue(horizontal(mdc).getWidth() < unkernedHwtWidth(mdc) - 5);
        // Not with a square at the top, where the t is.
        String top = "<h1-H-bit-t:.-h3>";
        assertTrue(horizontal(top).getWidth() > unkernedHwtWidth(top) - 5);
        // The square at the start works too.
        String start = "<h2-t:.-bit-h1>";
        assertTrue(horizontal(start).getFirstSubView().getPosition().x < unkernedHwtStart(start) - 5);
    }

    private double unkernedHwtStart(String mdc) throws MDCSyntaxError {
        return horizontal(mdc + "[kern=no]").getFirstSubView().getPosition().x;
    }

    @ParameterizedTest
    @ValueSource(strings = { "<h1-H-h2>", "<h2-H-h3>" })
    void tallSignKeepsTheUsualHwt(String mdc) throws MDCSyntaxError {
        MDCView c = horizontal(mdc);
        assertEquals(unkernedHwtWidth(mdc), c.getWidth(), 1.0, mdc);
    }

    @Test
    void hwtWithoutSquareIsNotKerned() throws MDCSyntaxError {
        assertEquals(unkernedHwtWidth("<h1-ra-h1>"), horizontal("<h1-ra-h1>").getWidth(), EPSILON);
    }

    @Test
    void hwtSpacesAtTheEndAreRespectedButNotInAStack() throws MDCSyntaxError {
        // A space of its own is room the user asked for.
        assertEquals(unkernedHwtWidth("<h1-t-..-h2>"), horizontal("<h1-t-..-h2>").getWidth(), EPSILON);
        // The space of a stack only lifts the sign.
        assertTrue(horizontal("<h1-t:..-h2>").getWidth() < unkernedHwtWidth("<h1-t:..-h2>") - 5);
    }

    @Test
    void hwtKerningIsTheSameInRightToLeftText() throws MDCSyntaxError {
        for (String mdc : new String[] { "<h1-H-bit-t:.-h2>", "<h1-H-bit-t:.-h3>", "<h3-ra-h2>" }) {
            assertEquals(horizontal(mdc).getWidth(),
                    cartouche(mdc, TextOrientation.HORIZONTAL, TextDirection.RIGHT_TO_LEFT).getWidth(), EPSILON, mdc);
        }
    }

    @Test
    void hwtInColumnsKernsAlongTheColumn() throws MDCSyntaxError {
        String mdc = "<h2-ra-h3>";
        MDCView c = cartouche(mdc, TextOrientation.VERTICAL, TextDirection.LEFT_TO_RIGHT);
        MDCView unkerned = cartouche(mdc + "[kern=no]", TextOrientation.VERTICAL, TextDirection.LEFT_TO_RIGHT);
        assertTrue(c.getHeight() <= unkerned.getHeight() + EPSILON);
        assertEquals(unkerned.getWidth(), c.getWidth(), EPSILON);
        assertTrue(c.getFirstSubView().getPosition().y >= 0);
    }

    @Test
    void hwtEndsNeverCross() throws MDCSyntaxError {
        MDCView c = horizontal("<h2-ra-h3>");
        double parts = 2 * CartoucheSizeHelper.computeCartouchePartLength(DEFAULT, CartoucheType.HWT,
                CartouchePart.SECOND);
        assertTrue(c.getWidth() >= parts - EPSILON, "width " + c.getWidth());
    }

    @Test
    void hwtSquareSizeIsAPercentageOfTheHeight() throws MDCSyntaxError {
        MDCView c = horizontal("<h2-A1-h3>[kern=no,square=30]");
        double margin = DEFAULT.geometry().cartoucheMargin() + DEFAULT.geometry().cartoucheLineWidth();
        double expected = c.getFirstSubView().getWidth() + 2 * (margin + 0.3 * c.getHeight());
        assertEquals(expected, c.getWidth(), EPSILON);
    }

    @Test
    void hwtSquareSizeIsAPercentageOfTheWidthInColumns() throws MDCSyntaxError {
        MDCView c = cartouche("<h2-A1-h3>[kern=no,square=30]", TextOrientation.VERTICAL, TextDirection.LEFT_TO_RIGHT);
        double margin = DEFAULT.geometry().cartoucheMargin() + DEFAULT.geometry().cartoucheLineWidth();
        double expected = c.getFirstSubView().getHeight() + 2 * (margin + 0.3 * c.getWidth());
        assertEquals(expected, c.getHeight(), EPSILON);
    }

    @Test
    void hwtWithoutSquareSizeKeepsTheStyleSize() throws MDCSyntaxError {
        MDCView c = horizontal("<h2-A1-h3>[kern=no]");
        double expected = c.getFirstSubView().getWidth() + 2 * CartoucheSizeHelper
                .computeCartouchePartLength(DEFAULT, CartoucheType.HWT, CartouchePart.SECOND);
        assertEquals(expected, c.getWidth(), EPSILON);
    }
}
