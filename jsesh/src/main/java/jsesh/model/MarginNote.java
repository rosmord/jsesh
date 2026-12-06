/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.model;

/// A margin note, `%inmargin[options](content)`: a text written outside
/// the line (or column), next to the point where it stands.
///
/// It takes no room in the line. The lines (or columns) are only moved apart
/// when the configured space between them is too small for it. Its content is
/// an editing scope, and inherits the orientation and direction of the text.
public class MarginNote extends TopItem implements TextBlock {

    private static final long serialVersionUID = -4130956093411583021L;

    private final MarginNoteParameters parameters;

    /// Creates an empty margin note with default parameters.
    public MarginNote() {
        this(MarginNoteParameters.DEFAULT, new ZoneContent());
    }

    /// @param parameters the settings.
    /// @param content the content, used as it is.
    public MarginNote(MarginNoteParameters parameters, ZoneContent content) {
        this.parameters = parameters;
        addChildAt(0, content);
    }

    @Override
    public ZoneContent getContent() {
        return (ZoneContent) getChildAt(0);
    }

    public MarginNoteParameters getMarginNoteParameters() {
        return parameters;
    }

    /// The content is laid out as the one of a zone which only has a scale.
    @Override
    public ZoneParameters getParameters() {
        return ZoneParameters.DEFAULT.withScale(parameters.scale());
    }

    @Override
    public void accept(ModelElementVisitor v) {
        v.visitMarginNote(this);
    }

    @Override
    public String toString() {
        return "(marginNote " + parameters + " " + getChildrenAsString() + ")";
    }

    @Override
    public int compareToAux(ModelElement e) {
        int result = parameters.compareTo(((MarginNote) e).parameters);
        if (result == 0) {
            result = compareContents(e);
        }
        return result;
    }

    @Override
    protected boolean equalsIgnoreIdAux(ModelElement other) {
        return parameters.equals(((MarginNote) other).parameters);
    }

    @Override
    public MarginNote deepCopy() {
        MarginNote result = new MarginNote(parameters, getContent().deepCopy());
        copyStateTo(result);
        return result;
    }

    /// A margin note can't be part of a quadrat.
    @Override
    public HorizontalListElement buildHorizontalListElement() {
        return null;
    }

    @Override
    public boolean isNavigable() {
        return true;
    }

    /// It structures the line, and keeps the direction of the text.
    @Override
    public boolean followsQuadratDirection() {
        return false;
    }
}
