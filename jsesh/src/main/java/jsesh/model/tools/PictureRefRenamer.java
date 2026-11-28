/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.model.tools;

import java.util.Map;

import jsesh.model.ModelElement;
import jsesh.model.ModelElementDeepAdapter;
import jsesh.model.Picture;

/// Renames the pictures (`%picture[ref=...]`) of a piece of model, as
/// [SignCodeRenamer] does for sign codes.
///
/// The renaming is simultaneous: with `pic1 → pic2` and `pic2 → pic3`, a
/// `pic1` becomes `pic2`, not `pic3`. Codes which are not in the map are left
/// as they are.
///
/// The elements are changed in place (through
/// [Picture#setParameters(jsesh.model.PictureParameters)]): use it on copies
/// which are not yet in a text model, or the changes are not undoable.
public final class PictureRefRenamer {

    private final Map<String, String> renaming;

    /// @param renaming the new code of each code to rename.
    public PictureRefRenamer(Map<String, String> renaming) {
        this.renaming = Map.copyOf(renaming);
    }

    /// Renames the pictures in some elements and in their descendants.
    public void rename(Iterable<? extends ModelElement> elements) {
        if (renaming.isEmpty()) {
            return;
        }
        ModelElementDeepAdapter visitor = new ModelElementDeepAdapter() {
            @Override
            public void visitPicture(Picture picture) {
                String newRef = renaming.get(picture.getRef());
                if (newRef != null) {
                    picture.setParameters(picture.getParameters().withRef(newRef));
                }
            }
        };
        for (ModelElement e : elements) {
            e.accept(visitor);
        }
    }
}
