/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.model;

/// A picture, `%picture[ref=pic1,x=0,y=0,width=2000]`: an SVG drawing,
/// stored in the header of the document, and named by its `ref`.
///
/// - in a *free zone* (`%zone[layout=free]`), the picture is placed at its
///   `x`, `y` position, and drawn behind the zones of the free zone;
/// - elsewhere, it sits in its line like a large quadrat.
///
/// The model only knows the name of the picture. The SVG itself belongs to
/// the document (`jsesh.document.pictures`), and is found by the layout and
/// the drawing code through the render context.
public class Picture extends TopItem {

    private static final long serialVersionUID = 3870158409122706471L;

    private PictureParameters parameters;

    /// @param parameters the reference of the picture, its position and size.
    public Picture(PictureParameters parameters) {
        this.parameters = parameters;
    }

    public PictureParameters getParameters() {
        return parameters;
    }

    /// Changes the parameters, in place. Meant for copies which are not yet in
    /// a text model (see [jsesh.model.tools.PictureRefRenamer]); in a text,
    /// replace the picture by [#withParameters(PictureParameters)], so that the
    /// change can be undone.
    public void setParameters(PictureParameters parameters) {
        this.parameters = parameters;
    }

    /// @return the code of the picture (`pic1`...).
    public String getRef() {
        return parameters.ref();
    }

    /// A copy of this picture, with other parameters.
    public Picture withParameters(PictureParameters parameters) {
        Picture p = new Picture(parameters);
        copyStateTo(p);
        copySidTo(p);
        return p;
    }

    @Override
    public void accept(ModelElementVisitor v) {
        v.visitPicture(this);
    }

    @Override
    public int compareToAux(ModelElement e) {
        Picture p = (Picture) e;
        int result = parameters.compareTo(p.parameters);
        if (result == 0) {
            result = getState().compareTo(p.getState());
        }
        return result;
    }

    @Override
    protected boolean equalsIgnoreIdAux(ModelElement other) {
        return parameters.equals(((Picture) other).parameters);
    }

    @Override
    public Picture deepCopy() {
        return withParameters(parameters);
    }

    /// A picture can't be part of a quadrat.
    @Override
    public HorizontalListElement buildHorizontalListElement() {
        return null;
    }

    @Override
    public String toString() {
        return "(%picture " + parameters + ")";
    }

    /// It keeps the direction of the text.
    @Override
    public boolean followsQuadratDirection() {
        return false;
    }
}
