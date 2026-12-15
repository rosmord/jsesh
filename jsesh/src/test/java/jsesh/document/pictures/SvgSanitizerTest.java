/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.document.pictures;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/// The SVG of pictures is untrusted: what [SvgSanitizer] keeps and drops,
/// and what [SvgPicture] makes of it.
class SvgSanitizerTest {

    private static String clean(String svg) throws IOException {
        return new String(SvgSanitizer.sanitize(svg.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8);
    }

    private static final String START = "<svg xmlns='http://www.w3.org/2000/svg' "
            + "xmlns:xlink='http://www.w3.org/1999/xlink' width='10' height='10'>";

    @Test
    public void shapesAreKept() throws IOException {
        String result = clean(START + "<g transform='translate(1,1)'><rect width='5' height='5' fill='red'/>"
                + "<text x='1' y='5'>Ḥr &amp; Stš</text></g></svg>");
        assertTrue(result.contains("<rect width=\"5\" height=\"5\" fill=\"red\">"), result);
        assertTrue(result.contains("Ḥr &amp; Stš"), result);
        assertTrue(result.startsWith("<svg xmlns=\"http://www.w3.org/2000/svg\""), result);
    }

    @Test
    public void scriptsAndForeignContentAreDropped() throws IOException {
        String result = clean(START + "<script>alert(1)</script><foreignObject><div>x</div></foreignObject>"
                + "<rect onclick='alert(2)' onload='alert(3)' width='5' height='5'/></svg>");
        assertFalse(result.contains("script"), result);
        assertFalse(result.contains("alert"), result);
        assertFalse(result.contains("foreignObject"), result);
        assertTrue(result.contains("<rect width=\"5\" height=\"5\">"), result);
    }

    @Test
    public void onlyLocalLinksAndEmbeddedBitmapsAreKept() throws IOException {
        String result = clean(START
                + "<defs><linearGradient id='g'><stop offset='0' stop-color='red'/></linearGradient></defs>"
                + "<use xlink:href='#g'/><use href='http://example.com/x.svg#a'/>"
                + "<image href='file:///etc/passwd' width='1' height='1'/>"
                + "<image xlink:href='data:image/png;base64,iVBORw0KGgo=' width='1' height='1'/>"
                + "<rect fill='url(#g)' width='1' height='1'/><rect fill='url(http://example.com/a)' width='2' height='2'/>"
                + "<rect style='fill:url(file:///x)' width='3' height='3'/></svg>");
        assertTrue(result.contains("xlink:href=\"#g\""), result);
        assertFalse(result.contains("example.com"), result);
        assertFalse(result.contains("file:"), result);
        assertTrue(result.contains("data:image/png"), result);
        assertTrue(result.contains("fill=\"url(#g)\""), result);
    }

    @Test
    public void unsafeStylesAreDropped() throws IOException {
        String result = clean(START + "<style>@import url(http://example.com/a.css); rect {fill: red}</style>"
                + "<style>circle &gt; x {fill: blue}</style></svg>");
        assertFalse(result.contains("import"), result);
        assertTrue(result.contains("circle &gt; x {fill: blue}"), result);
    }

    @Test
    public void otherNamespacesAreDropped() throws IOException {
        String result = clean("<svg xmlns='http://www.w3.org/2000/svg' "
                + "xmlns:inkscape='http://www.inkscape.org/namespaces/inkscape' width='10' height='10'>"
                + "<inkscape:grid/><g inkscape:label='Layer 1'><path d='M0 0L1 1'/></g></svg>");
        assertFalse(result.contains("inkscape"), result);
        assertTrue(result.contains("<path d=\"M0 0L1 1\">"), result);
    }

    @Test
    public void externalEntitiesAreNotRead(@TempDir File dir) throws IOException {
        File secret = new File(dir, "secret.txt");
        Files.writeString(secret.toPath(), "TOP-SECRET");
        String result = clean("<?xml version='1.0'?><!DOCTYPE svg [<!ENTITY x SYSTEM '"
                + secret.toURI() + "'>]>" + START + "<text>&x;</text></svg>");
        assertFalse(result.contains("TOP-SECRET"), result);
    }

    @Test
    public void notSvgIsRefused() {
        assertThrows(IOException.class, () -> clean("<html><body/></html>"));
        assertThrows(IOException.class, () -> clean("not xml at all"));
    }

    @Test
    public void aPictureIsDrawnAtTheRequestedSize() throws IOException {
        SvgPicture picture = SvgPicture.read((START.replace("width='10' height='10'", "width='20' height='10'")
                + "<rect width='20' height='10' fill='#ff0000'/></svg>").getBytes(StandardCharsets.UTF_8));
        assertEquals(20, picture.getWidth(), 1e-6);
        assertEquals(10, picture.getHeight(), 1e-6);
        BufferedImage image = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 100, 100);
        // A 2:1 picture in a 100×100 box: fitted to 100×50, centred.
        picture.draw(g, 100, 100);
        g.dispose();
        assertEquals(Color.RED.getRGB(), image.getRGB(50, 50));
        assertEquals(Color.RED.getRGB(), image.getRGB(5, 30));
        assertEquals(Color.WHITE.getRGB(), image.getRGB(50, 10));
        assertEquals(Color.WHITE.getRGB(), image.getRGB(50, 90));
    }
}
