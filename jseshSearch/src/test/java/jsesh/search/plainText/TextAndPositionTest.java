/*
 * Copyright ou © ou Copr. Serge Rosmorduc (2004-2020) 
 * serge.rosmorduc@cnam.fr

 * Ce logiciel est régi par la licence CeCILL-C soumise au droit français et
 * respectant les principes de diffusion des logiciels libres : "http://www.cecill.info".

 * This software is governed by the CeCILL-C license 
 * under French law : "http://www.cecill.info". 
 */
package jsesh.search.plainText;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jsesh.model.MDCPosition;


/**
 *
 * @author rosmord
 */
public class TextAndPositionTest {

    TextAndPosition textAndPosition;

    /// Chunks placed at positions 10, 11...
    private static TextAndPosition build(String... chunks) {
        TextAndPosition.Builder builder = TextAndPosition.builder();
        for (int i = 0; i < chunks.length; i++) {
            builder.add(chunks[i], new MDCPosition(10 + i));
        }
        return builder.build();
    }

    private static List<MDCPosition> positions(Integer... indexes) {
        return Arrays.stream(indexes).map(MDCPosition::new).toList();
    }

    @BeforeEach    
    public void prepare() {
        textAndPosition = build("abcde", "fg", "hi");
    }

    @Test
    public void testMatchFirst() {
        List<MDCPosition> res = textAndPosition.match("bc");
        assertEquals(positions(10), res);
    }

    @Test
    public void testMatchSecondA() {
        List<MDCPosition> res = textAndPosition.match("f");
        assertEquals(positions(11), res);
    }

    @Test
    public void testMatchSecondB() {
        List<MDCPosition> res = textAndPosition.match("fg");
        assertEquals(positions(11), res);
    }

    @Test
    public void testMatchSecondC() {
        List<MDCPosition> res = textAndPosition.match("g");
        assertEquals(positions(11), res);
    }

    @Test
    public void testMatchLastA() {
        List<MDCPosition> res = textAndPosition.match("hi");
        assertEquals(positions(12), res);
    }

    @Test
    public void testMatchLastB() {
        List<MDCPosition> res = textAndPosition.match("h");
        assertEquals(positions(12), res);
    }

    @Test
    public void testMatchLastC() {
        List<MDCPosition> res = textAndPosition.match("i");
        assertEquals(positions(12), res);
    }

    @Test
    public void testMatchOverlap() {
        List<MDCPosition> res = textAndPosition.match("ghi");
        assertEquals(positions(11), res);
    }

    @Test
    public void testMatchOverlapA() {
        List<MDCPosition> res = textAndPosition.match("efghi");
        assertEquals(positions(10), res);
    }

    @Test
    public void testMatchOverlapAll() {
        List<MDCPosition> res = textAndPosition.match("abcdefghi");
        assertEquals(positions(10), res);
    }

    @Test
    public void testMatchMultiple() {
        TextAndPosition textAndPosition = build("un un", "pour ", "un autre");

        assertEquals(positions(10,10, 12), textAndPosition.match("un"));
    }

   
}
