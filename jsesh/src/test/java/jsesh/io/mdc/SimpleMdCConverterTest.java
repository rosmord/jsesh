/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.io.mdc;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import jsesh.document.embeddedsigns.EmbeddedSignList;
import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.model.HieroglyphicText;
import jsesh.parser.MDCSyntaxError;

/// The "simple MdC" export: basic constructs only, no sign lost.
public class SimpleMdCConverterTest {

    private static String simple(String mdc) throws MDCSyntaxError {
        return simple(mdc, new EmbeddedSignList());
    }

    private static String simple(String mdc, EmbeddedSignList signs) throws MDCSyntaxError {
        HieroglyphicText text = new MDCParserModelGenerator().parse(mdc);
        String before = new MdCModelWriter().toMdC(text);
        String result = new SimpleMdCConverter(signs).toSimpleMdC(text);
        // The source text is left alone, and the result can be read again.
        assertEquals(before, new MdCModelWriter().toMdC(text));
        new MDCParserModelGenerator().parse(result);
        return result;
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "i-w-r | i-w-r",
            "t&w&t | t&w&t",
            "t&w | t&w",
            "a:b*c | a:b*c",
            "i-(mn:n)*t | i-(mn:n)*t",
            "<-ra->-i | <-ra->-i",
    })
    void simpleTextIsKept(String mdc, String expected) throws MDCSyntaxError {
        assertEquals(expected.trim(), simple(mdc.trim()));
    }

    @Test
    void longLigatureBecomesASequence() throws MDCSyntaxError {
        assertEquals("i-t-w-t-n-x", simple("i-t&w&t&n&x"));
    }

    @Test
    void stackAndInsertAreFlattened() throws MDCSyntaxError {
        assertEquals("i-O1-n-t*w", simple("i-%stack(O1,n)-t*w"));
        assertEquals("a&b&c-d", simple("%insert[dir=s](a:b,c)-d"));
        assertEquals("a-b-c-d-e", simple("%insert[dir=s](a:b,%insert[dir=s](c,d))-e"));
    }

    @Test
    void lineBreaksAreKept() throws MDCSyntaxError {
        assertEquals("i-!\nw", simple("i-!-w"));
    }

    @Test
    void simpleInsertsBecomeLigatures() throws MDCSyntaxError {
        assertEquals("i-a&b-w", simple("i-%insert[dir=s](a,b)-w"));
        assertEquals("a&b&c", simple("%insert[dir=s](a,%insert[dir=s](b,c))"));
        // reading order, not target order.
        assertEquals("a&b", simple("%insert[dir=s,target=2](a,b)"));
        // within a row.
        assertEquals("x*a&b", simple("x*%insert[dir=s](a,b)"));
    }

    @Test
    void simpleComplexLigaturesBecomeLigatures() throws MDCSyntaxError {
        assertEquals("a&b&c", simple("a^^^b&&&c"));
        assertEquals("i-b&c-w", simple("i-b&&&c-w"));
        // four signs: too many for a ligature.
        assertEquals("a-b-c-d-e", simple("a^^^b&&&(c:d)-e"));
    }

    @Test
    void zonesAreReplacedByTheirContent() throws MDCSyntaxError {
        assertEquals("i-w-r-n", simple("i-%zone(w-r)-n"));
    }

    @Test
    void tabsAreDropped() throws MDCSyntaxError {
        assertEquals("i-w", simple("i-%tab-w"));
    }

    @Test
    void embeddedSignsUseTheirGardinerEquivalentWhenKnown() throws MDCSyntaxError {
        EmbeddedSignList signs = new EmbeddedSignList();
        signs.add("<svg/>".getBytes(StandardCharsets.UTF_8), "A5", "");
        signs.add("<svg id='b'/>".getBytes(StandardCharsets.UTF_8), null, "");
        assertEquals("i-A5-sign2", simple("i-sign1-sign2", signs));
    }
}
