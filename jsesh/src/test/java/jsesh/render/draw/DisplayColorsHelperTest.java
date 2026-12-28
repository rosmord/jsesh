package jsesh.render.draw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.awt.Color;
import java.util.List;
import java.util.Map;

import javax.swing.UIManager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import jsesh.render.style.PaintingSpecifications;

class DisplayColorsHelperTest {

    private static final List<String> KEYS = List.of("Panel.background", "TextPane.background",
            "TextPane.foreground", "Component.accentColor");

    @AfterEach
    void restoreLookAndFeelColors() {
        KEYS.forEach(key -> UIManager.put(key, null));
    }

    @Test
    void lightThemeKeepsTheColors() {
        UIManager.put("Panel.background", Color.WHITE);
        assertSame(PaintingSpecifications.DEFAULT,
                DisplayColorsHelper.displayPainting(PaintingSpecifications.DEFAULT));
    }

    @Test
    void darkThemeReplacesTheDefaultColors() {
        useDarkColors();
        PaintingSpecifications display = DisplayColorsHelper.displayPainting(PaintingSpecifications.DEFAULT);
        assertEquals(Color.DARK_GRAY, display.backgroundColor());
        assertEquals(Color.LIGHT_GRAY, display.blackColor());
        assertEquals(Color.CYAN, display.cursorColor());
    }

    @Test
    void darkThemeKeepsTheChosenColors() {
        useDarkColors();
        PaintingSpecifications chosen = PaintingSpecifications.DEFAULT.copy()
                .redColor(Color.GREEN)
                .colorMap(Map.of("det", Color.ORANGE, "ink", Color.BLACK))
                .build();
        PaintingSpecifications display = DisplayColorsHelper.displayPainting(chosen);
        assertEquals(Color.GREEN, display.redColor());
        assertEquals(Color.ORANGE, display.colorMap().get("det"));
        assertEquals(Color.LIGHT_GRAY, display.colorMap().get("ink"));
    }

    private static void useDarkColors() {
        UIManager.put("Panel.background", Color.DARK_GRAY);
        UIManager.put("TextPane.background", Color.DARK_GRAY);
        UIManager.put("TextPane.foreground", Color.LIGHT_GRAY);
        UIManager.put("Component.accentColor", Color.CYAN);
    }
}
