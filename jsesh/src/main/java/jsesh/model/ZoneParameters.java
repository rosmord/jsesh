/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;

/// The settings of a [Zone], as written in `%zone[...]`.
///
/// They are of two sorts:
///
/// - the [TextLayoutSettings], shared with the document preferences
///   (`layout`, `dir`, `linegap`, `fitsigns`…, see [LayoutSetting]). An unset
///   one is inherited from the enclosing zone (or, for the outermost zones,
///   from the document preferences);
/// - the settings which only make sense for a zone: its scale, its size, its
///   tab gap, its separators, its frame, and whether it fills its line.
///
/// Lengths are in **percent of the unit** of the document (the height of a
/// quadrat), as the `dw`/`dh` of [Insert]: `width=1200` is twelve quadrats
/// wide. The lengths of a zone with a `scale` are in its own quadrats: with
/// `scale=50`, `width=1200` is twelve half-sized quadrats.
///
/// @param settings the layout settings shared with the document.
/// @param scale the scale of the content of the zone, in percent (signs,
///        quadrats, gaps... everything is scaled), or [#UNSET] for none
///        (100 %).
/// @param width the fixed width of the zone, or [#UNSET] for its natural
///        width. For a zone in lines, it is also the width at which its lines
///        wrap.
/// @param height the fixed height of the zone, or [#UNSET] for its natural
///        height.
/// @param tabGap the minimal space between the text of a tab cell and the
///        next tab stop (see [Tab]), or [#UNSET] for the quadrat gap.
/// @param separator the thickness of the rules drawn between the lines (for a
///        zone in lines) or the columns (for a zone in columns), or [#UNSET]
///        for no rule.
/// @param frame should a frame be drawn around the zone?
/// @param fill should the zone stretch to fill the free space of its line, in
///        its parent (`fill=yes`)? Its length along the lines of the parent
///        (its width if the parent is in lines, its height if it is in
///        columns) is then computed by the parent, and the zone is laid out as
///        if it had that `width` (or `height`). Ignored when the zone has a
///        fixed size along that axis.
/// @param free is it a *free zone* (`layout=free`)? Its content is not laid
///        out in lines or columns: it holds zones and pictures ([Picture]),
///        each placed at its own `x`, `y` position. The pictures are drawn
///        behind the zones. The orientation of a free zone is only inherited
///        by the zones it contains.
/// @param x the position of the zone in its parent, if the parent is a free
///        zone: distance from the start edge of the parent (the left edge, or
///        the right edge in right-to-left text), or [#UNSET] for 0. Ignored
///        elsewhere.
/// @param y the position of the zone in its parent free zone: distance from
///        the top edge, or [#UNSET] for 0. Ignored elsewhere.
/// @param shift the displacement of the zone across the line of its parent,
///        from its normal place: downwards in a parent in lines, towards the
///        next column in a parent in columns; negative values go the other
///        way. 0 for none. The line grows to contain the shifted zone. Like
///        `x` and `y`, it is in the quadrats of the parent (`scale` doesn't
///        apply). Ignored in a free zone.
/// @param rotation the rotation of the zone, if its parent is a free zone, in
///        degrees, clockwise, from 0 to 359; 0 for none. The zone turns around
///        its centre; its position, `x` and `y`, is then the one of the box
///        around the turned zone. Ignored elsewhere.
public record ZoneParameters(TextLayoutSettings settings, int scale,
        int width, int height, int tabGap, int separator, boolean frame, boolean fill,
        boolean free, int x, int y, int shift, int rotation)
        implements Serializable {

    /// The value of an unset length.
    public static final int UNSET = -1;

    /// Everything inherited, natural size, no frame.
    public static final ZoneParameters DEFAULT = new ZoneParameters(TextLayoutSettings.INHERIT_ALL,
            UNSET, UNSET, UNSET, UNSET, UNSET, false, false, false, UNSET, UNSET, 0, 0);

    /// An empty free zone (`%zone[layout=free]`), of natural size.
    public static final ZoneParameters FREE = DEFAULT.withFree(true);

    private static final Comparator<ZoneParameters> ORDER = Comparator
            .comparing(ZoneParameters::settings)
            .thenComparingInt(ZoneParameters::scale)
            .thenComparingInt(ZoneParameters::width)
            .thenComparingInt(ZoneParameters::height)
            .thenComparingInt(ZoneParameters::tabGap)
            .thenComparingInt(ZoneParameters::separator)
            .thenComparing(ZoneParameters::frame)
            .thenComparing(ZoneParameters::fill)
            .thenComparing(ZoneParameters::free)
            .thenComparingInt(ZoneParameters::x)
            .thenComparingInt(ZoneParameters::y)
            .thenComparingInt(ZoneParameters::shift)
            .thenComparingInt(ZoneParameters::rotation);

    /// A zone which is not free, and has no position.
    public ZoneParameters(TextLayoutSettings settings, int scale,
            int width, int height, int tabGap, int separator, boolean frame, boolean fill) {
        this(settings, scale, width, height, tabGap, separator, frame, fill, false, UNSET, UNSET, 0, 0);
    }

    /// Normalises the lengths: a scale, a size or a separator of 0 or less, or
    /// a negative gap or position, is [#UNSET]; a scale of 100 is [#UNSET] too.
    /// The rotation is brought between 0 and 359 (-90 is 270, 360 is 0).
    public ZoneParameters {
        settings = settings == null ? TextLayoutSettings.INHERIT_ALL : settings;
        scale = scale > 0 && scale != 100 ? scale : UNSET;
        width = width > 0 ? width : UNSET;
        height = height > 0 ? height : UNSET;
        tabGap = tabGap >= 0 ? tabGap : UNSET;
        separator = separator > 0 ? separator : UNSET;
        x = x >= 0 ? x : UNSET;
        y = y >= 0 ? y : UNSET;
        rotation = Math.floorMod(rotation, 360);
    }

    /// @return the orientation of the zone, or null if inherited.
    public TextOrientation orientation() {
        return settings.orientation();
    }

    /// @return the direction of the zone, or null if inherited.
    public TextDirection direction() {
        return settings.direction();
    }

    /// @return the scale of the content, as a factor (1 for no scale).
    public double scaleFactor() {
        return scale == UNSET ? 1.0 : scale / 100.0;
    }

    public ZoneParameters withSettings(TextLayoutSettings settings) {
        return new ZoneParameters(settings, scale, width, height, tabGap, separator, frame, fill, free, x, y, shift, rotation);
    }

    /// @param setting a shared layout setting.
    /// @param value its value (null for inherited).
    /// @return a copy with the new value.
    public ZoneParameters with(LayoutSetting setting, Object value) {
        return withSettings(settings.with(setting, value));
    }

    public ZoneParameters withOrientation(TextOrientation orientation) {
        return withSettings(settings.withOrientation(orientation));
    }

    public ZoneParameters withDirection(TextDirection direction) {
        return withSettings(settings.withDirection(direction));
    }

    public ZoneParameters withScale(int scale) {
        return new ZoneParameters(settings, scale, width, height, tabGap, separator, frame, fill, free, x, y, shift, rotation);
    }

    public ZoneParameters withWidth(int width) {
        return new ZoneParameters(settings, scale, width, height, tabGap, separator, frame, fill, free, x, y, shift, rotation);
    }

    public ZoneParameters withHeight(int height) {
        return new ZoneParameters(settings, scale, width, height, tabGap, separator, frame, fill, free, x, y, shift, rotation);
    }

    public ZoneParameters withTabGap(int tabGap) {
        return new ZoneParameters(settings, scale, width, height, tabGap, separator, frame, fill, free, x, y, shift, rotation);
    }

    public ZoneParameters withSeparator(int separator) {
        return new ZoneParameters(settings, scale, width, height, tabGap, separator, frame, fill, free, x, y, shift, rotation);
    }

    public ZoneParameters withFrame(boolean frame) {
        return new ZoneParameters(settings, scale, width, height, tabGap, separator, frame, fill, free, x, y, shift, rotation);
    }

    public ZoneParameters withFill(boolean fill) {
        return new ZoneParameters(settings, scale, width, height, tabGap, separator, frame, fill, free, x, y, shift, rotation);
    }

    public ZoneParameters withFree(boolean free) {
        return new ZoneParameters(settings, scale, width, height, tabGap, separator, frame, fill, free, x, y, shift, rotation);
    }

    /// @param x the new x position (see [#x()]).
    /// @param y the new y position (see [#y()]).
    /// @return a copy at this position in a free zone.
    public ZoneParameters withPosition(int x, int y) {
        return new ZoneParameters(settings, scale, width, height, tabGap, separator, frame, fill, free, x, y, shift, rotation);
    }

    /// @param shift the new shift (see [#shift()]).
    /// @return a copy with this shift.
    public ZoneParameters withShift(int shift) {
        return new ZoneParameters(settings, scale, width, height, tabGap, separator, frame, fill, free, x, y, shift, rotation);
    }

    /// @param rotation the new rotation, in degrees, clockwise (see
    ///        [#rotation()]).
    /// @return a copy with this rotation.
    public ZoneParameters withRotation(int rotation) {
        return new ZoneParameters(settings, scale, width, height, tabGap, separator, frame, fill, free, x, y, shift, rotation);
    }

    /// @return the x position, 0 if unset.
    public int xOrZero() {
        return x == UNSET ? 0 : x;
    }

    /// @return the y position, 0 if unset.
    public int yOrZero() {
        return y == UNSET ? 0 : y;
    }

    /// Does the zone fill its line, in a parent of a given orientation? Only
    /// if `fill` is set and the zone has no fixed size along the lines of its
    /// parent.
    ///
    /// @param parentHorizontal is the parent of the zone (zone or text) in lines?
    public boolean fills(boolean parentHorizontal) {
        return fill && !free && (parentHorizontal ? width : height) == UNSET;
    }

    /// An arbitrary but consistent order, for [ModelElement#compareTo].
    public int compareTo(ZoneParameters other) {
        return ORDER.compare(this, other);
    }

    /// The options of the zone, as written between brackets in MdC
    /// (`layout=columns,dir=rl`), without the brackets. Empty when no option
    /// is set.
    ///
    /// @param inFreeZone is the zone placed in a free zone (see
    ///        [ZoneContent#isInFreeZone(TopItem)])? Its position, `x` and
    ///        `y`, and its rotation are only written there.
    /// @return the options, comma-separated.
    public String toMdcOptions(boolean inFreeZone) {
        List<String> options = new ArrayList<>();
        if (free()) {
            options.add("layout=free");
        }
        for (Map.Entry<LayoutSetting, Object> e : settings().asMap().entrySet()) {
            LayoutSetting setting = e.getKey();
            // The lexer only reads integer option values.
            Object value = setting.kind() == LayoutSetting.Kind.LENGTH
                    ? (double) Math.round((Double) e.getValue())
                    : e.getValue();
            options.add(setting.settingName() + "=" + setting.format(value));
        }
        addLengthOption(options, "scale", scale());
        addLengthOption(options, "width", width());
        addLengthOption(options, "height", height());
        addLengthOption(options, "tabgap", tabGap());
        addLengthOption(options, "separator", separator());
        if (frame()) {
            options.add("frame");
        }
        if (fill()) {
            options.add("fill=yes");
        }
        // Signed: -1 is a value like any other.
        if (shift() != 0) {
            options.add("shift=" + shift());
        }
        if (inFreeZone) {
            addLengthOption(options, "x", x());
            addLengthOption(options, "y", y());
            if (rotation() != 0) {
                options.add("rotation=" + rotation());
            }
        }
        return String.join(",", options);
    }

    private static void addLengthOption(List<String> options, String name, int value) {
        if (value != UNSET) {
            options.add(name + "=" + value);
        }
    }
}
