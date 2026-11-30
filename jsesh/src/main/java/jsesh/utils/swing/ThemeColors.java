package jsesh.utils.swing;

import java.awt.Color;
import java.awt.image.BufferedImage;

import javax.swing.UIManager;

/// Helpers for the few things the look and feel can't adapt by itself to a dark
/// theme, mainly pictures drawn in black.
///
/// They only rely on the colors of the current look and feel, so they also work
/// for an application which embeds the library with its own dark look and feel.
/// The edited texts themselves are not concerned: their colors come from their
/// style, and they remain black on white, like a sheet of paper.
public final class ThemeColors {

    private ThemeColors() {
    }

    /// Is the current look and feel a dark one (dark panels)?
    public static boolean isDarkTheme() {
        Color background = UIManager.getColor("Panel.background");
        return background != null && luminance(background.getRGB()) < 128;
    }

    /// The color to use for drawing on the background of the interface.
    public static Color inkColor() {
        Color foreground = UIManager.getColor("Label.foreground");
        return foreground != null ? foreground : Color.BLACK;
    }

    /// Adapts a monochrome picture to the current theme.
    ///
    /// The picture must be black, either on white or on a transparent
    /// background. With a light theme, it is returned unchanged. With a dark
    /// theme, the result is a copy drawn with [#inkColor()] on a transparent
    /// background: the darker the original pixel, the more opaque the new one.
    ///
    /// @param picture a black picture.
    /// @return a picture suitable for the current theme.
    public static BufferedImage adaptBlackPicture(BufferedImage picture) {
        if (!isDarkTheme()) {
            return picture;
        }
        int width = picture.getWidth();
        int height = picture.getHeight();
        int ink = inkColor().getRGB() & 0xFFFFFF;
        int[] pixels = picture.getRGB(0, 0, width, height, null, 0, width);
        for (int i = 0; i < pixels.length; i++) {
            int alpha = (pixels[i] >>> 24) * (255 - luminance(pixels[i])) / 255;
            pixels[i] = (alpha << 24) | ink;
        }
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        result.setRGB(0, 0, width, height, pixels, 0, width);
        return result;
    }

    /// The perceived luminance of a color, between 0 and 255.
    private static int luminance(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return (299 * r + 587 * g + 114 * b) / 1000;
    }
}
