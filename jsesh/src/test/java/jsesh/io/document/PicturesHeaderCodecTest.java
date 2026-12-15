/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.io.document;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import jsesh.document.MDCDocument;
import jsesh.document.pictures.EmbeddedPicture;
import jsesh.document.pictures.EmbeddedPictureList;
import jsesh.model.constants.Dialect;
import jsesh.parser.MDCSyntaxError;

/// Pictures in the document header.
public class PicturesHeaderCodecTest {

    /// An SVG file as a user might give it: Latin-1, with an accented comment.
    private static final byte[] SVG = ("<?xml version='1.0' encoding='ISO-8859-1'?>\n<!-- plan du mur, côté est -->\n"
            + "<svg xmlns='http://www.w3.org/2000/svg' width='200' height='100'>\n"
            + "<rect x='0' y='0' width='200' height='100' fill='#c0a080'/>\n</svg>\n")
            .getBytes(StandardCharsets.ISO_8859_1);

    private static final byte[] OTHER_SVG = ("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 50 80'>"
            + "<circle cx='25' cy='40' r='20' fill='blue'/></svg>").getBytes(StandardCharsets.UTF_8);

    private static EmbeddedPictureList sampleList() {
        EmbeddedPictureList list = new EmbeddedPictureList();
        list.add(SVG, "Le mur est, d’après « Lepsius »");
        list.add(OTHER_SVG, null);
        list.add(SVG, "removed");
        list.remove("pic3");
        return list;
    }

    private static String unbase64(String base64) {
        return new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
    }

    @Test
    public void roundTripKeepsTheOriginalFile() {
        Map<String, String> header = PicturesHeaderCodec.toHeader(sampleList());
        assertEquals("3", header.get("JSesh_max_picture_id"));
        assertTrue(header.get("JSesh_picture_pic2").startsWith("v0 - "));
        assertFalse(header.containsKey("JSesh_picture_pic3"));
        header.values().forEach(v -> assertFalse(v.contains("\n")));

        EmbeddedPictureList read = PicturesHeaderCodec.fromHeader(header);
        assertEquals(3, read.getMaxId());
        assertEquals(2, read.size());
        EmbeddedPicture p1 = read.get("pic1").orElseThrow();
        assertArrayEquals(SVG, p1.svg());
        assertEquals("Le mur est, d’après « Lepsius »", p1.description());
        assertEquals("", read.get("pic2").orElseThrow().description());
    }

    @Test
    public void theRenderingDataIsTheSizeOfThePicture() {
        Map<String, String> header = PicturesHeaderCodec.toHeader(sampleList());
        String[] parts = header.get("JSesh_picture_pic1").split(" ");
        assertEquals(4, parts.length);
        assertArrayEquals(SVG, Base64.getDecoder().decode(parts[2]));
        assertEquals("{\"w\":200,\"h\":100}", unbase64(parts[3]));
        // Without width and height, the viewBox gives the size.
        String[] other = header.get("JSesh_picture_pic2").split(" ");
        assertEquals("{\"w\":50,\"h\":80}", unbase64(other[3]));
    }

    @Test
    public void emptyListWritesNothing() {
        assertTrue(PicturesHeaderCodec.toHeader(new EmbeddedPictureList()).isEmpty());
    }

    @Test
    public void malformedPicturesAreSkipped() {
        String good = PicturesHeaderCodec.toHeader(sampleList()).get("JSesh_picture_pic2");
        Map<String, String> header = new HashMap<>();
        header.put("JSesh_picture_pic1", "v0 -");
        header.put("JSesh_picture_pic3", "v0 - PHN2Zy8@ PHN2Zy8+"); // not base64
        header.put("JSesh_picture_pic4", good.replace("v0 ", "v1 ")); // unknown version
        header.put("JSesh_picture_FOO", good);
        header.put("JSesh_picture_pic2", good);
        EmbeddedPictureList read = PicturesHeaderCodec.fromHeader(header);
        assertEquals(1, read.size());
        assertArrayEquals(OTHER_SVG, read.get("pic2").orElseThrow().svg());
    }

    @Test
    public void documentRoundTripKeepsOnlyThePicturesUsed() throws MDCSyntaxError {
        MDCDocument doc = new MDCDocument();
        doc.setFile(new File("test.gly"));
        doc.setPictures(sampleList());
        doc.setHieroglyphicText(new MDCDocumentReader()
                .readString("%zone[layout=free](%picture[ref=pic2,x=10,y=20,width=500]-%zone[x=100,y=100](A1))",
                        new File("x.gly"))
                .getHieroglyphicText());
        String mdc = new MDCDocumentWriter().toMdC(doc);
        assertFalse(mdc.contains("JSesh_picture_pic1"), "pic1 is not used");
        assertTrue(mdc.contains("JSesh_picture_pic2"));

        MDCDocument read = new MDCDocumentReader().readString(mdc, new File("test.gly"));
        assertEquals(Dialect.JSESH1, read.getDialect());
        assertEquals(3, read.getPictures().getMaxId(), "numbers are never reused");
        assertEquals(1, read.getPictures().size());
        assertArrayEquals(OTHER_SVG, read.getPictures().get("pic2").orElseThrow().svg());
        assertEquals(mdc, new MDCDocumentWriter().toMdC(read));
    }

    @Test
    public void picturesForceTheGlyFormat() throws MDCSyntaxError {
        MDCDocument doc = new MDCDocument();
        doc.setFile(new File("test.hie"));
        doc.setPhilologyIsSign(false);
        new MDCDocumentWriter().prepareForSaving(doc);
        assertTrue(doc.getFile().getName().endsWith(".hie"));

        doc.getPictures().add(SVG, null);
        doc.setHieroglyphicText(new MDCDocumentReader().readString("A1-%picture[ref=pic1]", new File("x.gly"))
                .getHieroglyphicText());
        new MDCDocumentWriter().prepareForSaving(doc);
        assertEquals(Dialect.JSESH1, doc.getDialect());
        assertTrue(doc.getFile().getName().endsWith(".gly"));
    }
}
