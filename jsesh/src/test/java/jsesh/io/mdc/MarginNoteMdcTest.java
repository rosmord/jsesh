/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.io.mdc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.model.HieroglyphicText;
import jsesh.model.MarginNote;
import jsesh.model.MarginNoteParameters;
import jsesh.model.MarginNotePosition;
import jsesh.parser.MDCSyntaxError;

/// MarginNote (`%inmargin[pos=...,scale=...,sep=...](...)`): model, writing
/// back, copying.
public class MarginNoteMdcTest {

    private HieroglyphicText parse(String mdc) throws MDCSyntaxError {
        return new MDCParserModelGenerator().parse(mdc);
    }

    private String write(HieroglyphicText text) {
        return new MdCModelWriter().toMdC(text);
    }

    private MarginNote marginNote(String mdc) throws MDCSyntaxError {
        return assertInstanceOf(MarginNote.class, parse(mdc).getTopItemAt(1));
    }

    @Test
    public void defaults() throws MDCSyntaxError {
        MarginNote m = marginNote("A1-%inmargin(B1)-C1");
        assertEquals(MarginNoteParameters.DEFAULT, m.getMarginNoteParameters());
        assertEquals(1, m.getContent().getNumberOfChildren());
    }

    @Test
    public void optionsAreRead() throws MDCSyntaxError {
        assertEquals(new MarginNoteParameters(MarginNotePosition.END, 80, 15),
                marginNote("A1-%inmargin[pos=end,scale=80,sep=15](+lAn example text+s)").getMarginNoteParameters());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "A1-%inmargin(B1)-C1",
        "A1-%inmargin[pos=end,scale=80,sep=0](+lAn example text+s)-C1",
        "%inmargin()",
        "A1-%zone(%inmargin(B1-%inmargin[pos=end](C1))-A1)"
    })
    public void writingBackIsStable(String mdc) throws MDCSyntaxError {
        String written = write(parse(mdc));
        assertEquals(parse(mdc).toString(), parse(written).toString());
        assertEquals(written, write(parse(written)));
    }

    @Test
    public void copyKeepsEverything() throws MDCSyntaxError {
        MarginNote m = marginNote("A1-%inmargin[pos=end](B1)");
        assertEquals(m.toString(), m.deepCopy().toString());
    }
}
