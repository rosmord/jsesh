package jsesh.render.draw;

/// What [ConfigurableSignAnnotator] exports for each sign.
///
/// @param code export the canonical Gardiner code as `data-jsesh-code`.
/// @param sid export the sign id (`\sid`) as `data-jsesh-sid`.
/// @param ending export word and sentence ends as `data-jsesh-ending`
/// (`word` or `sentence`).
/// @param grammar export the grammar mark (`=`) as `data-jsesh-grammar`.
/// @param zone put each zone in a group, with its options (as written in
/// MdC, e.g. `layout=columns,dir=rl`) as `data-jsesh-zone`, and each picture
/// in a group, with its reference as `data-jsesh-picture`. Zones and pictures
/// get `data-jsesh-sid` too if `sid` is set.
/// @param exportedModifiers comma-separated list of modifiers to export, e.g.
/// `det, phon, ?=doubtful`. See [ConfigurableSignAnnotator] for the syntax.
/// Never null (use an empty string).
public record SvgSignAnnotationOptions(boolean code, boolean sid, boolean ending,
        boolean grammar, boolean zone, String exportedModifiers) {

    /// The default export: code, sign id and zones.
    public static final SvgSignAnnotationOptions DEFAULT = new SvgSignAnnotationOptions(true, true, false, false, true, "");

    /// Nothing exported.
    public static final SvgSignAnnotationOptions NONE = new SvgSignAnnotationOptions(false, false, false, false, false, "");

    public SvgSignAnnotationOptions {
        if (exportedModifiers == null) {
            exportedModifiers = "";
        }
    }

    /// Is anything exported at all?
    public boolean isEmpty() {
        return !code && !sid && !ending && !grammar && !zone && exportedModifiers.isBlank();
    }
}
