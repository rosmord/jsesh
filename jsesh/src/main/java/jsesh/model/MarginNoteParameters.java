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

/// The settings of a [MarginNote], as written in `%inmargin[...]`.
///
/// @param position the side of the line or column.
/// @param scale the size of the text, in percent of the main text.
/// @param sep the distance to the main text, in percent of the height of a
///        quadrat of the main text.
public record MarginNoteParameters(MarginNotePosition position, int scale, int sep) implements Serializable {

    public static final int DEFAULT_SCALE = 50;
    public static final int DEFAULT_SEP = 10;

    public static final MarginNoteParameters DEFAULT = new MarginNoteParameters(MarginNotePosition.START,
            DEFAULT_SCALE, DEFAULT_SEP);

    private static final Comparator<MarginNoteParameters> ORDER = Comparator
            .comparing(MarginNoteParameters::position)
            .thenComparingInt(MarginNoteParameters::scale)
            .thenComparingInt(MarginNoteParameters::sep);

    /// Normalises the values: a null position, a scale of 0 or less, or a
    /// negative separation gets its default.
    public MarginNoteParameters {
        position = position == null ? MarginNotePosition.START : position;
        scale = scale > 0 ? scale : DEFAULT_SCALE;
        sep = sep >= 0 ? sep : DEFAULT_SEP;
    }

    /// The options as written between brackets in MdC, without the brackets;
    /// only those which differ from the default. Empty for the default.
    public String toMdcOptions() {
        List<String> options = new ArrayList<>();
        if (position != MarginNotePosition.START) {
            options.add("pos=" + position.mdcName());
        }
        if (scale != DEFAULT_SCALE) {
            options.add("scale=" + scale);
        }
        if (sep != DEFAULT_SEP) {
            options.add("sep=" + sep);
        }
        return String.join(",", options);
    }

    /// An arbitrary but consistent order, for [ModelElement#compareTo].
    public int compareTo(MarginNoteParameters other) {
        return ORDER.compare(this, other);
    }
}
