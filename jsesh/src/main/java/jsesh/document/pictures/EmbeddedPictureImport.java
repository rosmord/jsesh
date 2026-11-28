/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.document.pictures;

import java.util.List;
import java.util.Map;

/// How pictures coming from another document (pasted text) fit in a list:
/// built by [EmbeddedPictureList#planImport(java.util.Collection)], which
/// changes nothing.
///
/// The caller renames the `ref`s of the incoming text with [#renaming()],
/// inserts it, and only then calls [#commit()], so that a refused insertion
/// adds no picture.
public final class EmbeddedPictureImport {

    private final EmbeddedPictureList target;
    private final int expectedMaxId;
    private final Map<String, String> renaming;
    private final List<EmbeddedPicture> added;

    EmbeddedPictureImport(EmbeddedPictureList target, int expectedMaxId, Map<String, String> renaming,
            List<EmbeddedPicture> added) {
        this.target = target;
        this.expectedMaxId = expectedMaxId;
        this.renaming = Map.copyOf(renaming);
        this.added = List.copyOf(added);
    }

    /// The new code of each incoming code which changes. Codes which keep
    /// their name are not in the map.
    public Map<String, String> renaming() {
        return renaming;
    }

    /// The pictures [#commit()] adds to the list, with their new codes.
    public List<EmbeddedPicture> addedPictures() {
        return added;
    }

    /// Adds the new pictures to the list.
    ///
    /// @throws IllegalStateException if pictures were added to the list since
    ///                               this import was planned (the codes would
    ///                               clash).
    public void commit() {
        if (target.getMaxId() != expectedMaxId) {
            throw new IllegalStateException("The picture list changed since the import was planned");
        }
        for (EmbeddedPicture p : added) {
            target.put(p);
        }
    }
}
