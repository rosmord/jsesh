/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.document.pictures;

import java.io.Serializable;
import java.util.Arrays;
import java.util.Objects;

/// An SVG picture stored in the document itself, and drawn by
/// `%picture[ref=pic1,...]` ([jsesh.model.Picture]).
///
/// @param code        the code used in the MdC text, `pic1`, `pic2`...
/// @param svg         the user's SVG file, byte for byte. The array is
///                    copied: the record is immutable.
/// @param description a free description; never `null`, possibly empty.
///
/// Serializable, to travel on the clipboard with copied text.
public record EmbeddedPicture(String code, byte[] svg, String description) implements Serializable {

    public EmbeddedPicture {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(svg, "svg");
        if (!EmbeddedPictureList.isPictureCode(code)) {
            throw new IllegalArgumentException("Not a picture code: " + code);
        }
        svg = svg.clone();
        description = description == null ? "" : description;
    }

    /// A copy of the SVG data.
    @Override
    public byte[] svg() {
        return svg.clone();
    }

    /// Is the SVG of this picture the same as `data`, byte for byte.
    public boolean hasSameSvg(byte[] data) {
        return Arrays.equals(svg, data);
    }

    /// A copy of this picture with another description.
    public EmbeddedPicture withDescription(String newDescription) {
        return new EmbeddedPicture(code, svg, newDescription);
    }

    /// A copy of this picture with another code.
    public EmbeddedPicture withCode(String newCode) {
        return new EmbeddedPicture(newCode, svg, description);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof EmbeddedPicture p && code.equals(p.code) && Arrays.equals(svg, p.svg)
                && description.equals(p.description);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, Arrays.hashCode(svg), description);
    }

    @Override
    public String toString() {
        return "EmbeddedPicture[" + code + ", " + svg.length + " bytes of SVG, description=" + description + "]";
    }
}
