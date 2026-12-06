/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.parser.ast;

import java.util.List;

/// A margin note, `%inmargin[...](...)`.
///
/// @param options the raw options given between brackets.
/// @param list the content, as a list of top items.
public record AstMarginNote(AstOptionList options, AstTopItemList list) implements AstTopItem {

    public AstMarginNote(AstOptionList options, List<AstTopItem> list) {
        this(options, new AstTopItemList(list));
    }

    @Override
    public void accept(AstVisitor visitor) {
        visitor.visitMarginNote(this);
    }
}
