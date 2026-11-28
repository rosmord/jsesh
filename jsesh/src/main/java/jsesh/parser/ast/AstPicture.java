/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.parser.ast;

/// A picture, `%picture[ref=pic1,x=0,y=0,width=2000]`.
///
/// The picture itself (an SVG file) is stored in the document header; `ref`
/// names it.
///
/// @param options the raw options given between braces (possibly none).
/// @see jsesh.model.Picture
public record AstPicture(AstOptionList options) implements AstTopItem {

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visitPicture(this);
    }
}
