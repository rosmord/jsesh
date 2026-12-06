/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.model;

/// A top item which holds a text of its own, laid out with its own settings:
/// a [Zone] or a [MarginNote].
///
/// Its only child is its [ZoneContent].
public interface TextBlock {

    /// @return the content of the block.
    ZoneContent getContent();

    /// @return the settings with which the content is laid out.
    ZoneParameters getParameters();
}
