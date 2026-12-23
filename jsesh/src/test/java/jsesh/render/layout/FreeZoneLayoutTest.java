/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.render.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import jsesh.document.pictures.EmbeddedPictureList;
import jsesh.document.pictures.PictureRepository;
import jsesh.glyphs.fonts.PredefinedFonts;
import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.model.Picture;
import jsesh.model.Zone;
import jsesh.model.ZoneContent;
import jsesh.parser.MDCSyntaxError;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.render.draw.ViewDrawer;
import jsesh.render.style.JSeshStyle;
import jsesh.render.view.MDCView;
import jsesh.render.view.ViewBuilder;

/// Layout and drawing of free zones (`%zone[layout=free]`) and pictures
/// (`%picture`).
public class FreeZoneLayoutTest {

    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
    private static final double EPSILON = 1e-3;
    private static final JSeshStyle STYLE = JSeshStyle.DEFAULT;
    private static final double QUADRAT = STYLE.geometry().maxCadratHeight();
    private static final double PERCENT = STYLE.geometry().percentUnit();

    /// pic1: a red rectangle, 200 × 100.
    private static final byte[] RED = ("<svg xmlns='http://www.w3.org/2000/svg' width='200' height='100'>"
            + "<rect width='200' height='100' fill='#ff0000'/></svg>").getBytes(StandardCharsets.UTF_8);

    private final EmbeddedPictureList pictures = new EmbeddedPictureList();
    private final JSeshRenderContext context;

    public FreeZoneLayoutTest() {
        pictures.add(RED, null);
        context = new JSeshRenderContext(STYLE, PredefinedFonts.buildAllEmbeddedFonts(),
                new PictureRepository(pictures));
    }

    private MDCView layout(String mdc) throws MDCSyntaxError {
        return new ViewBuilder().buildView(new MDCParserModelGenerator().parse(mdc), context,
                new JSeshTechRenderContext(FRC, 1.0));
    }

    /// The view of the content of the first zone of the text.
    private static MDCView content(MDCView text) {
        MDCView zone = text.getSubView(0);
        assertInstanceOf(Zone.class, zone.getModel());
        MDCView content = zone.getFirstSubView();
        assertInstanceOf(ZoneContent.class, content.getModel());
        return content;
    }

    @Test
    public void itemsArePlacedAtTheirPosition() throws MDCSyntaxError {
        MDCView content = content(layout(
                "%zone[layout=free](%picture[ref=pic1,x=0,y=0,width=2000]-%zone[x=150,y=300](A1)-%zone[x=900,y=100](B1))"));
        assertEquals(0, content.getSubView(0).getPosition().x, EPSILON);
        assertEquals(150 * PERCENT, content.getSubView(1).getPosition().x, EPSILON);
        assertEquals(300 * PERCENT, content.getSubView(1).getPosition().y, EPSILON);
        assertEquals(900 * PERCENT, content.getSubView(2).getPosition().x, EPSILON);
        assertEquals(100 * PERCENT, content.getSubView(2).getPosition().y, EPSILON);
    }

    @Test
    public void aFreeZoneTakesTheBoundingBoxOfItsItems() throws MDCSyntaxError {
        MDCView text = layout("%zone[layout=free](%picture[ref=pic1,x=100,y=50,width=1000]-%zone[x=500,y=900](A1))");
        MDCView content = content(text);
        MDCView zone = content.getSubView(1);
        assertEquals(Math.max(1100 * PERCENT, 500 * PERCENT + zone.getWidth()), content.getWidth(), EPSILON);
        assertEquals(900 * PERCENT + zone.getHeight(), content.getHeight(), EPSILON);
    }

    @Test
    public void aFreeZoneMayHaveAFixedSize() throws MDCSyntaxError {
        MDCView zone = layout("%zone[layout=free,width=3000,height=2000](%zone[x=10,y=10](A1))").getSubView(0);
        assertEquals(3000 * PERCENT, zone.getWidth(), EPSILON);
        assertEquals(2000 * PERCENT, zone.getHeight(), EPSILON);
    }

    @Test
    public void thePictureKeepsItsProportions() throws MDCSyntaxError {
        MDCView content = content(layout("%zone[layout=free](%picture[ref=pic1,width=1000]-%picture[ref=pic1,y=600,height=300])"));
        assertEquals(1000 * PERCENT, content.getSubView(0).getWidth(), EPSILON);
        assertEquals(500 * PERCENT, content.getSubView(0).getHeight(), EPSILON);
        assertEquals(600 * PERCENT, content.getSubView(1).getWidth(), EPSILON);
        assertEquals(300 * PERCENT, content.getSubView(1).getHeight(), EPSILON);
    }

    @Test
    public void aPictureWithoutSizeHasItsOwnSizeInPoints() throws MDCSyntaxError {
        MDCView picture = layout("%picture[ref=pic1]").getSubView(0);
        assertInstanceOf(Picture.class, picture.getModel());
        assertEquals(200, picture.getWidth(), EPSILON);
        assertEquals(100, picture.getHeight(), EPSILON);
    }

    @Test
    public void aMissingPictureIsOneQuadrat() throws MDCSyntaxError {
        MDCView picture = layout("A1-%picture[ref=pic9]").getSubView(1);
        assertEquals(QUADRAT, picture.getWidth(), EPSILON);
        assertEquals(QUADRAT, picture.getHeight(), EPSILON);
    }

    @Test
    public void inRightToLeftTheXPositionIsFromTheRightEdge() throws MDCSyntaxError {
        MDCView content = content(layout(
                "%zone[layout=free,dir=rl,width=2000](%zone[x=100,y=0](A1))"));
        MDCView zone = content.getSubView(0);
        Rectangle2D drawn = content.getSubViewBounds(0);
        assertEquals(content.getWidth() - 100 * PERCENT - zone.getWidth(), drawn.getX(), EPSILON);
    }

    @Test
    public void aTurnedZoneOccupiesTheBoxAroundIt() throws MDCSyntaxError {
        MDCView content = content(layout("%zone[layout=free](%zone[x=100,y=50,rotation=90](A1-B1-C1))"));
        MDCView zone = content.getSubView(0);
        // The view keeps its own size; it occupies the turned one.
        assertEquals(90, zone.getRotation(), EPSILON);
        assertEquals(zone.getHeight(), zone.getOuterWidth(), EPSILON);
        assertEquals(zone.getWidth(), zone.getOuterHeight(), EPSILON);
        // x and y are those of the box around the turned zone.
        Rectangle2D box = content.getSubViewBounds(0);
        assertEquals(100 * PERCENT, box.getX(), EPSILON);
        assertEquals(50 * PERCENT, box.getY(), EPSILON);
        assertEquals(zone.getHeight(), box.getWidth(), EPSILON);
        // The free zone contains the turned zone.
        assertEquals(100 * PERCENT + zone.getHeight(), content.getWidth(), EPSILON);
        assertEquals(50 * PERCENT + zone.getWidth(), content.getHeight(), EPSILON);
    }

    @Test
    public void theBoxOfAZoneTurnedBy45DegreesIsLarger() throws MDCSyntaxError {
        MDCView zone = content(layout("%zone[layout=free](%zone[rotation=45](A1-B1-C1))")).getSubView(0);
        double side = (zone.getWidth() + zone.getHeight()) / Math.sqrt(2);
        assertEquals(side, zone.getOuterWidth(), EPSILON);
        assertEquals(side, zone.getOuterHeight(), EPSILON);
    }

    @Test
    public void aZoneOutsideAFreeZoneIsNotTurned() throws MDCSyntaxError {
        MDCView zone = layout("%zone[rotation=90](A1-B1-C1)").getSubView(0);
        assertEquals(0, zone.getRotation(), EPSILON);
        assertEquals(zone.getWidth(), zone.getOuterWidth(), EPSILON);
    }

    @Test
    public void aTurnedZoneIsDrawnTurned() throws MDCSyntaxError, IOException {
        // pic1 is 200 × 100: turned by 90°, it is 100 wide and 200 high.
        MDCView text = layout(
                "%zone[layout=free](%zone[layout=free,x=0,y=0,rotation=90](%picture[ref=pic1]))");
        BufferedImage image = draw(text, "freeZoneTurned");
        MDCView content = content(text);
        double left = STYLE.geometry().leftMargin() + text.getSubView(0).getPosition().x;
        double top = STYLE.geometry().topMargin() + text.getSubView(0).getPosition().y;
        Rectangle2D box = content.getSubViewBounds(0);
        assertEquals(100, box.getWidth(), EPSILON);
        assertEquals(200, box.getHeight(), EPSILON);
        // Red low in the box, where the unturned picture (100 high) isn't.
        assertEquals(0xFF0000, image.getRGB((int) (left + 50), (int) (top + 180)) & 0xFFFFFF);
    }

    @Test
    public void thePicturesAreDrawnBehindTheZones() throws MDCSyntaxError, IOException {
        // The zone comes first in the text, but the picture must not hide it.
        MDCView text = layout("%zone[layout=free](%zone[x=50,y=50](A1)-%picture[ref=pic1,x=0,y=0,width=600])");
        BufferedImage image = draw(text, "freeZonePictureBehind");
        MDCView content = content(text);
        // The text starts after the margins of the page.
        double left = STYLE.geometry().leftMargin() + text.getSubView(0).getPosition().x;
        double top = STYLE.geometry().topMargin() + text.getSubView(0).getPosition().y;
        // Somewhere in the sign, a black pixel; where there is no sign, red.
        MDCView signZone = content.getSubView(0);
        boolean black = false;
        for (int x = 0; x < (int) signZone.getWidth(); x++) {
            for (int y = 0; y < (int) signZone.getHeight(); y++) {
                int rgb = image.getRGB((int) (left + signZone.getPosition().x) + x,
                        (int) (top + signZone.getPosition().y) + y) & 0xFFFFFF;
                if (rgb == 0) {
                    black = true;
                }
            }
        }
        assertEquals(true, black, "the sign is drawn over the picture");
        int corner = image.getRGB((int) left + 2, (int) top + 2) & 0xFFFFFF;
        assertEquals(0xFF0000, corner, "the picture is drawn");
        assertNotEquals(0xFFFFFF, corner);
    }

    /// Draws the view at scale 1 on white; the picture is also saved in
    /// `build/reports/pictures`, to be looked at.
    private BufferedImage draw(MDCView view, String name) throws IOException {
        int width = (int) Math.ceil(view.getWidth()) + 1;
        int height = (int) Math.ceil(view.getHeight()) + 1;
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, width, height);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        new ViewDrawer().draw(g, context, new JSeshTechRenderContext(FRC, 1.0), view);
        g.dispose();
        File out = new File(System.getProperty("buildDir", "build") + "/reports/pictures/" + name + ".png");
        out.getParentFile().mkdirs();
        ImageIO.write(image, "png", out);
        return image;
    }
}
