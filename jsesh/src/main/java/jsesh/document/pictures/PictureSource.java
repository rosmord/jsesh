/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.document.pictures;

import java.util.Optional;

/// Where the layout and the drawing code find the pictures of a text, from
/// their code (`pic1`...): the third part of the render context
/// (`jsesh.render.context.JSeshRenderContext`).
public interface PictureSource {

    /// A source without any picture.
    PictureSource NONE = ref -> Optional.empty();

    /// The picture with a given code.
    ///
    /// @param ref the code of the picture (`pic1`...).
    /// @return the picture, or empty if there is none, or if its SVG can't be
    ///         read.
    Optional<SvgPicture> get(String ref);

    /// The pictures stored in the document, if this source knows them (for
    /// exporters and the clipboard, which only have a render context).
    ///
    /// @return the list, or empty.
    default Optional<EmbeddedPictureList> getPictureList() {
        return Optional.empty();
    }
}
