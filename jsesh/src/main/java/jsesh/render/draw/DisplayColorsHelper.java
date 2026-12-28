package jsesh.render.draw;

import java.awt.Color;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.UIManager;

import jsesh.render.context.JSeshRenderContext;
import jsesh.render.style.PaintingSpecifications;
import jsesh.utils.swing.ThemeColors;

/// The colors used to show hieroglyphic texts **on screen**, according to the
/// current look and feel.
///
/// With a dark look and feel, the default colors of a style (black on white)
/// are replaced by light colors on a dark background. This is only a display
/// effect: the style of the document is not modified, and exports, copies and
/// printing keep its colors. Components should thus use these colors when they
/// paint themselves, and nowhere else.
///
/// Only the standard keys of [UIManager] are used, so this works with any dark
/// look and feel.
public final class DisplayColorsHelper {

    /// The red of the texts on a dark background.
    private static final Color DARK_THEME_RED = new Color(0xFF, 0x6B, 0x68);

    /// The shading on a dark background.
    private static final Color DARK_THEME_GRAY = new Color(0.8f, 0.8f, 0.8f, 0.25f);

    /// The cursor color, if the look and feel has no accent color.
    private static final Color DARK_THEME_ACCENT = new Color(0x58, 0x9D, 0xF6);

    private DisplayColorsHelper() {
    }

    /// The colors to use on screen for a text with the given colors.
    ///
    /// With a light look and feel, they are returned unchanged. With a dark one,
    /// each color which has its default value is replaced; colors which were
    /// explicitly chosen are kept.
    ///
    /// @param painting the colors of the style.
    /// @return the colors for the screen.
    public static PaintingSpecifications displayPainting(PaintingSpecifications painting) {
        if (!ThemeColors.isDarkTheme()) {
            return painting;
        }
        PaintingSpecifications defaults = PaintingSpecifications.DEFAULT;
        Color ink = uiColor("TextPane.foreground", ThemeColors.inkColor());
        Map<String, Color> tagColors = new LinkedHashMap<>(painting.colorMap());
        tagColors.replaceAll((tag, color) -> Color.BLACK.equals(color) ? ink : color);
        return painting.copy()
                .blackColor(replace(painting.blackColor(), defaults.blackColor(), ink))
                .redColor(replace(painting.redColor(), defaults.redColor(), DARK_THEME_RED))
                .cursorColor(replace(painting.cursorColor(), defaults.cursorColor(),
                        uiColor("Component.accentColor", DARK_THEME_ACCENT)))
                .grayColor(replace(painting.grayColor(), defaults.grayColor(), DARK_THEME_GRAY))
                .backgroundColor(replace(painting.backgroundColor(), defaults.backgroundColor(),
                        uiColor("TextPane.background", uiColor("Panel.background", Color.DARK_GRAY))))
                .colorMap(tagColors)
                .build();
    }

    /// The render context to use for painting a component: the given one, with
    /// the colors of [#displayPainting(PaintingSpecifications)].
    ///
    /// @param renderContext the context of the document.
    /// @return the context for the screen.
    public static JSeshRenderContext displayContext(JSeshRenderContext renderContext) {
        PaintingSpecifications painting = renderContext.jseshStyle().painting();
        PaintingSpecifications display = displayPainting(painting);
        if (display == painting) {
            return renderContext;
        }
        return renderContext.copy().jseshStyle(style -> style.painting(display)).build();
    }

    /// The background of the components which show hieroglyphic texts.
    public static Color displayBackground() {
        return displayPainting(PaintingSpecifications.DEFAULT).backgroundColor();
    }

    /// Is a background color a dark one? (a transparent color is not).
    static boolean isDarkBackground(Color color) {
        return color.getAlpha() != 0
                && 299 * color.getRed() + 587 * color.getGreen() + 114 * color.getBlue() < 128_000;
    }

    private static Color replace(Color color, Color defaultColor, Color darkColor) {
        return defaultColor.equals(color) ? darkColor : color;
    }

    private static Color uiColor(String key, Color fallback) {
        Color color = UIManager.getColor(key);
        return color != null ? color : fallback;
    }
}
