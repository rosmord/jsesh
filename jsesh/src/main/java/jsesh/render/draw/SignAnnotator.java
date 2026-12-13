package jsesh.render.draw;

import java.util.Map;

import jsesh.model.Hieroglyph;
import jsesh.model.Picture;
import jsesh.model.Zone;

/// Computes the annotations attached to a sign (or a zone) in a vector export.
///
/// The SVG export (see `jsesh.ui.export.svg.SVGExporter`) puts each sign in a
/// `<g>` group, whose attributes are the annotations. Other outputs (screen,
/// PDF, EMF...) ignore them.
///
/// The keys are full attribute names (e.g. `data-jsesh-code`). Embedding
/// programs can provide their own implementation, for instance to export
/// information taken from an external database, using the sign's `\sid`.
/// [ConfigurableSignAnnotator] is the implementation used by JSesh itself.
@FunctionalInterface
public interface SignAnnotator {

    /// Returns the annotations for a sign.
    ///
    /// @param h a sign (only real hieroglyphs are passed, not small texts or
    /// philological marks).
    /// @return an immutable map (attribute name → value), possibly empty. A
    /// new map must be returned for each sign: the SVG output delimits
    /// groups by map identity.
    Map<String, String> annotate(Hieroglyph h);

    /// Returns the annotations for a zone: its content (signs, frame...) is
    /// then drawn in a group with these attributes, and the groups of its
    /// signs are nested in it.
    ///
    /// @param zone a zone.
    /// @return an immutable map (attribute name → value), possibly empty (no
    /// group). By default, empty.
    default Map<String, String> annotateZone(Zone zone) {
        return Map.of();
    }

    /// Returns the annotations for a picture: its drawing is then put in a
    /// group with these attributes.
    ///
    /// @param picture a picture.
    /// @return an immutable map (attribute name → value), possibly empty (no
    /// group). A new map must be returned for each picture. By default, empty.
    default Map<String, String> annotatePicture(Picture picture) {
        return Map.of();
    }
}
