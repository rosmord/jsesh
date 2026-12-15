package jsesh.render.context;

import java.util.function.Function;

import jsesh.model.ZoneParameters;
import jsesh.model.constants.TextOrientation;
import jsesh.render.style.JSeshStyle;
import jsesh.render.style.LayoutSettingsApplier;
import jsesh.render.style.PageSpecification;
import jsesh.glyphs.fonts.HieroglyphShapeRepository;
import jsesh.document.pictures.PictureSource;

/// What the layout and the drawing of a text need, besides the text itself.
///
/// @param jseshStyle the style in use.
/// @param hieroglyphShapeRepository the current font catalogue.
/// @param pictureSource the pictures of the document (`%picture`), or
///        [PictureSource#NONE].
public record JSeshRenderContext(JSeshStyle jseshStyle, HieroglyphShapeRepository hieroglyphShapeRepository,
        PictureSource pictureSource) {

    /// A null picture source is [PictureSource#NONE].
    public JSeshRenderContext {
        pictureSource = pictureSource == null ? PictureSource.NONE : pictureSource;
    }

    /// A context without pictures (`%picture` items are drawn as empty
    /// frames).
    ///
    /// @param jseshStyle the style.
    /// @param hieroglyphShapeRepository the signs.
    public JSeshRenderContext(JSeshStyle jseshStyle, HieroglyphShapeRepository hieroglyphShapeRepository) {
        this(jseshStyle, hieroglyphShapeRepository, PictureSource.NONE);
    }

    /**
     * Returns a copy builder.
     */
    public Builder copy() {
        return new Builder(this);
    }

    /**
     * A builder for JSeshRenderContext.
     * 
     * @author rosmord
     *
     */
    public static class Builder {
        private JSeshStyle jseshStyle;
        private HieroglyphShapeRepository hieroglyphShapeRepository;
        private PictureSource pictureSource;

        public Builder(JSeshRenderContext original) {
            this.jseshStyle = original.jseshStyle();
            this.hieroglyphShapeRepository = original.hieroglyphShapeRepository();
            this.pictureSource = original.pictureSource();
        }

        public Builder jseshStyle(Function<JSeshStyle.Builder, JSeshStyle.Builder> styleFuntion) {
            this.jseshStyle = styleFuntion.apply(this.jseshStyle.copy()).build();
            return this;
        }

        public Builder jseshStyle(JSeshStyle newStyle) {
            this.jseshStyle = newStyle;
            return this;
        }

        public Builder hieroglyphsDrawer(HieroglyphShapeRepository hieroglyphShapeRepository) {
            this.hieroglyphShapeRepository = hieroglyphShapeRepository;
            return this;
        }

        /// @param pictureSource where the pictures of the text are found.
        public Builder pictureSource(PictureSource pictureSource) {
            this.pictureSource = pictureSource;
            return this;
        }

        public JSeshRenderContext build() {
            return new JSeshRenderContext(jseshStyle, hieroglyphShapeRepository, pictureSource);
        }
    }

    /**
     * Create a margin-less copy of this context for use in embedded graphics.
     * @return a copy of this context with margins set to 1 pixel.
     */
    public  JSeshRenderContext marginLessContext() {
        return this.copy()
                .jseshStyle(style -> style.geometry(g -> g
                        .leftMargin(01)
                        .topMargin(01)
                        // A picture of a part of the text is not as tall as a page.
                        .withoutPagination()))
                .build();

    }

    /// The context in which the content of a zone is laid out and drawn.
    ///
    /// Settings which the zone doesn't set are inherited from this context
    /// (see [LayoutSettingsApplier], shared with the document preferences). A
    /// zone has no margins, and is never paged (a page break in a zone is a
    /// line break). A zone in lines wraps at its width, if it has one; a zone
    /// in columns aligns its columns in its height, if it has one. The
    /// alignment of its lines is never ignored: even when the text is wrapped
    /// to the width of the editor, a zone keeps its own width.
    ///
    /// The `scale` of a zone is not part of this context: the content is laid
    /// out at full size, and its view is scaled afterwards. So the lengths of
    /// the zone are in its own quadrats.
    ///
    /// @param p the settings of the zone.
    /// @return the context for the content of the zone.
    public JSeshRenderContext forZone(ZoneParameters p) {
        return forZone(p, Double.NaN, Double.NaN);
    }

    /// The context in which the content of a zone is laid out, when its size
    /// is not (only) given by its settings: a zone which fills its line (see
    /// [ZoneParameters#fill()]) is laid out as if it had the length computed by
    /// its parent as `width` (or `height`).
    ///
    /// @param p the settings of the zone.
    /// @param forcedWidth the width of the content of the zone, in layout units
    ///        (before its `scale`), or NaN to use the `width` of the settings.
    /// @param forcedHeight the same for the height.
    /// @return the context for the content of the zone.
    public JSeshRenderContext forZone(ZoneParameters p, double forcedWidth, double forcedHeight) {
        double unit = jseshStyle.geometry().percentUnit();
        TextOrientation orientation = p.orientation() != null ? p.orientation()
                : jseshStyle.options().textOrientation();
        double width = !Double.isNaN(forcedWidth) ? forcedWidth
                : p.width() != ZoneParameters.UNSET ? p.width() * unit : 0.0;
        double height = !Double.isNaN(forcedHeight) ? forcedHeight
                : p.height() != ZoneParameters.UNSET ? p.height() * unit : 0.0;
        double wrapWidth = orientation.isHorizontal() ? width : 0.0;
        double columnHeight = !orientation.isHorizontal() ? height : 0.0;
        return copy().jseshStyle(s -> {
            s.options(o -> o.paged(false).ignoreLineAlignment(false))
                    .geometry(g -> {
                        return g.leftMargin(0).topMargin(0).wrapWidth(wrapWidth).columnHeight(columnHeight)
                                .page(PageSpecification.NONE);
                    });
            return LayoutSettingsApplier.apply(p.settings(), jseshStyle.geometry().unit(), s);
        }).build();
    }
}
