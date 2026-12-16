package jsesh.ui.editor;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import jsesh.model.CaretGranularity;
import jsesh.model.MDCPosition;

/// Draws a [JMDCEditor] with the cursor inside a quadrat, in headless mode.
class InnerCursorRenderingTest {

    private static BufferedImage render(JMDCEditor editor) {
        Dimension d = editor.getPreferredSize();
        BufferedImage image = new BufferedImage(Math.max(d.width, 100), Math.max(d.height, 100),
                BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        editor.setSize(image.getWidth(), image.getHeight());
        editor.paint(g);
        g.dispose();
        try {
            File dir = new File(System.getProperty("buildDir", "build"), "test-images");
            dir.mkdirs();
            String name = editor.getWorkflow().getCaret().getInsertExactPosition().toString()
                    .replaceAll("[^0-9a-z]+", "_");
            ImageIO.write(image, "png", new File(dir, "cursor-" + name + ".png"));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return image;
    }

    private static boolean sameImage(BufferedImage a, BufferedImage b) {
        return Arrays.equals(a.getRGB(0, 0, a.getWidth(), a.getHeight(), null, 0, a.getWidth()),
                b.getRGB(0, 0, b.getWidth(), b.getHeight(), null, 0, b.getWidth()));
    }

    @Test
    void innerCursorIsDrawnAndDiffersFromOtherPositions() throws Exception {
        JMDCEditor editor = new JMDCEditor();
        editor.setMDCText("A1-N5*N5*N5-D21:D21");
        editor.getWorkflow().moves().setGranularity(CaretGranularity.INNER);

        editor.getWorkflow().moves().setCursor(new MDCPosition(1));
        BufferedImage before = render(editor);
        editor.getWorkflow().moves().setCursor(MDCPosition.of(1, 0, 1));
        BufferedImage inRow = render(editor);
        editor.getWorkflow().moves().setCursor(MDCPosition.of(1, 0, 2));
        BufferedImage inRow2 = render(editor);
        editor.getWorkflow().moves().setCursor(MDCPosition.of(2, 1));
        BufferedImage inColumn = render(editor);

        assertFalse(sameImage(before, inRow));
        assertFalse(sameImage(inRow, inRow2));
        assertFalse(sameImage(inRow, inColumn));
        assertTrue(inRow.getWidth() > 0);
    }

    @Test
    void edgeCursorsDifferFromTheOuterCursor() throws Exception {
        JMDCEditor editor = new JMDCEditor();
        editor.setMDCText("A1-N5*N5-D21");
        editor.getWorkflow().moves().setGranularity(CaretGranularity.INNER);

        editor.getWorkflow().moves().setCursor(new MDCPosition(1));
        BufferedImage outsideBefore = render(editor);
        editor.getWorkflow().moves().setCursor(MDCPosition.of(1, 0, 0));
        BufferedImage rowStart = render(editor);
        editor.getWorkflow().moves().setCursor(MDCPosition.of(1, 0, 2));
        BufferedImage rowEnd = render(editor);
        editor.getWorkflow().moves().setCursor(MDCPosition.of(1, 1));
        BufferedImage bottom = render(editor);
        editor.getWorkflow().moves().setCursor(new MDCPosition(2));
        BufferedImage outsideAfter = render(editor);

        assertFalse(sameImage(outsideBefore, rowStart));
        assertFalse(sameImage(rowEnd, outsideAfter));
        assertFalse(sameImage(rowEnd, bottom));
        assertFalse(sameImage(bottom, outsideAfter));
        assertFalse(sameImage(rowStart, rowEnd));
    }

    @Test
    void cursorIsDrawnInsideCartouchesAndLigatures() throws Exception {
        JMDCEditor editor = new JMDCEditor();
        editor.setMDCText("<-A1-N5->-t^^^A&&&n");
        editor.getWorkflow().moves().setGranularity(CaretGranularity.INNER);

        editor.getWorkflow().moves().setCursor(new MDCPosition(1));
        BufferedImage outside = render(editor);
        editor.getWorkflow().moves().setCursor(MDCPosition.of(0, 0, 0, 0, 0));
        BufferedImage cartoucheStart = render(editor);
        editor.getWorkflow().moves().setCursor(MDCPosition.of(0, 0, 0, 0, 1));
        BufferedImage cartoucheMiddle = render(editor);
        editor.getWorkflow().moves().setCursor(MDCPosition.of(0, 0, 0, 0, 2));
        BufferedImage cartoucheEnd = render(editor);
        editor.getWorkflow().moves().setCursor(MDCPosition.of(1, 0, 0, 1));
        BufferedImage inComplexLigature = render(editor);

        assertFalse(sameImage(outside, cartoucheStart));
        assertFalse(sameImage(cartoucheStart, cartoucheMiddle));
        assertFalse(sameImage(cartoucheMiddle, cartoucheEnd));
        assertFalse(sameImage(cartoucheStart, cartoucheEnd));
        assertFalse(sameImage(outside, inComplexLigature));
    }

    @Test
    void cursorIsDrawnInsideAbsoluteGroups() throws Exception {
        JMDCEditor editor = new JMDCEditor();
        editor.setMDCText("n**x{{967,79,100}}**N5{{0,0,100}}-A1");
        editor.getWorkflow().moves().setGranularity(CaretGranularity.INNER);

        editor.getWorkflow().moves().setCursor(new MDCPosition(0));
        BufferedImage outside = render(editor);
        editor.getWorkflow().moves().setCursor(MDCPosition.of(0, 0, 0, 1));
        BufferedImage first = render(editor);
        editor.getWorkflow().moves().setCursor(MDCPosition.of(0, 0, 0, 2));
        BufferedImage second = render(editor);

        assertFalse(sameImage(outside, first));
        assertFalse(sameImage(first, second));
    }
}
