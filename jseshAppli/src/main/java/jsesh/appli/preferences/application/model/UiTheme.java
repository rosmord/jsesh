package jsesh.appli.preferences.application.model;

/// The theme (colors) of the user interface.
///
/// The names are stored in the preferences: don't rename them.
public enum UiTheme {
    /// Light theme suited to the platform.
    LIGHT(false),
    /// Dark theme suited to the platform.
    DARK(true),
    FLATLAF_LIGHT(false),
    FLATLAF_DARK(true),
    FLATLAF_INTELLIJ(false),
    FLATLAF_DARCULA(true),
    FLATLAF_MAC_LIGHT(false),
    FLATLAF_MAC_DARK(true),
    HIGH_CONTRAST(true);

    private final boolean dark;

    UiTheme(boolean dark) {
        this.dark = dark;
    }

    /// Is it a theme with a dark background?
    public boolean isDark() {
        return dark;
    }
}
