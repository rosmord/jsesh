package jsesh.ui.export.svg;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import jsesh.glyphs.fonts.PredefinedFonts;
import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.model.HieroglyphicText;
import jsesh.model.MDCPosition;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.draw.SvgSignAnnotationOptions;
import jsesh.render.style.JSeshStyle;
import jsesh.ui.export.generic.ExportData;

/// The sign groups and the embedded MdC of the SVG export.
class SVGExporterTest {

    private static final String SVG_NS = "http://www.w3.org/2000/svg";

    @TempDir
    Path tmp;

    private Document export(String mdc, SVGExporter exporter) throws Exception {
        HieroglyphicText text = new MDCParserModelGenerator().parse(mdc);
        JSeshRenderContext context = new JSeshRenderContext(JSeshStyle.DEFAULT,
                PredefinedFonts.buildAllEmbeddedFonts());
        ExportData data = new ExportData(context, new MDCPosition(0), text.getLastPosition(), text, 1.0);
        File out = tmp.resolve("out.svg").toFile();
        exporter.setExportFile(out);
        exporter.export(data);
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        return f.newDocumentBuilder().parse(out);
    }

    private static List<Element> groups(Document doc) {
        NodeList l = doc.getElementsByTagNameNS(SVG_NS, "g");
        List<Element> result = new ArrayList<>();
        for (int i = 0; i < l.getLength(); i++) {
            result.add((Element) l.item(i));
        }
        return result;
    }

    @Test
    void defaultExport() throws Exception {
        Document doc = export("A1\\sid3-r-<-ra->", new SVGExporter(null));
        List<Element> groups = groups(doc);
        // Three signs; the cartouche frame is not in a group.
        assertEquals(3, groups.size());
        assertEquals("3", groups.get(0).getAttribute("data-jsesh-sid"));
        assertEquals("A1", groups.get(0).getAttribute("data-jsesh-code"));
        assertEquals("D21", groups.get(1).getAttribute("data-jsesh-code"));
        assertFalse(groups.get(1).hasAttribute("data-jsesh-sid"));
        for (Element g : groups) {
            assertTrue(g.getElementsByTagNameNS(SVG_NS, "path").getLength() > 0);
        }
        // The embedded MdC, escaped in the file, is read back as is.
        NodeList mdc = doc.getElementsByTagNameNS(SVGExporter.JSESH_SVG_NAMESPACE, "mdc");
        assertEquals(1, mdc.getLength());
        String text = mdc.item(0).getTextContent();
        assertTrue(text.contains("A1\\sid3"), text);
        assertTrue(text.contains("<"), text);
        assertEquals("metadata", mdc.item(0).getParentNode().getLocalName());
    }

    @Test
    void allOptions() throws Exception {
        SVGExporter exporter = new SVGExporter(null);
        exporter.setAnnotationOptions(new SvgSignAnnotationOptions(true, true, true, true, true, "det"));
        List<Element> groups = groups(export("A1\\sid3\\det-=n_G17", exporter));
        assertEquals(3, groups.size());
        Element a1 = groups.get(0);
        assertEquals("3", a1.getAttribute("data-jsesh-sid"));
        assertEquals("A1", a1.getAttribute("data-jsesh-code"));
        assertEquals("true", a1.getAttribute("data-jsesh-det"));
        Element n = groups.get(1);
        assertEquals("N35", n.getAttribute("data-jsesh-code"));
        assertEquals("true", n.getAttribute("data-jsesh-grammar"));
        assertEquals("word", n.getAttribute("data-jsesh-ending"));
    }

    @Test
    void noAnnotationNoMdC() throws Exception {
        SVGExporter exporter = new SVGExporter(null);
        exporter.setAnnotationOptions(SvgSignAnnotationOptions.NONE);
        exporter.setIncludeMdC(false);
        Document doc = export("A1-ra", exporter);
        assertEquals(0, groups(doc).size());
        assertEquals(0, doc.getElementsByTagNameNS(SVG_NS, "metadata").getLength());
        assertTrue(doc.getElementsByTagNameNS(SVG_NS, "path").getLength() > 0);
    }

    /// The direct children of an element which are groups.
    private static List<Element> childGroups(Element e) {
        List<Element> result = new ArrayList<>();
        for (int i = 0; i < e.getChildNodes().getLength(); i++) {
            if (e.getChildNodes().item(i) instanceof Element c && c.getLocalName().equals("g")) {
                result.add(c);
            }
        }
        return result;
    }

    @Test
    void zonesAreGroups() throws Exception {
        Document doc = export("A1-%zone[layout=columns](B1-<-ra->)-A2", new SVGExporter(null));
        List<Element> top = childGroups(doc.getDocumentElement());
        assertEquals(3, top.size());
        assertEquals("A1", top.get(0).getAttribute("data-jsesh-code"));
        Element zone = top.get(1);
        assertEquals("layout=columns", zone.getAttribute("data-jsesh-zone"));
        List<Element> inZone = childGroups(zone);
        assertEquals(2, inZone.size());
        assertEquals("B1", inZone.get(0).getAttribute("data-jsesh-code"));
        assertEquals("N5", inZone.get(1).getAttribute("data-jsesh-code"));
        // The cartouche's frame is in the zone, outside the signs' groups.
        assertTrue(zone.getElementsByTagNameNS(SVG_NS, "path").getLength()
                > inZone.get(0).getElementsByTagNameNS(SVG_NS, "path").getLength()
                + inZone.get(1).getElementsByTagNameNS(SVG_NS, "path").getLength());
        assertEquals("A2", top.get(2).getAttribute("data-jsesh-code"));
    }

    @Test
    void picturesAndZonesCarryTheirIds() throws Exception {
        Document doc = export("%zone[sid=5](A1\\sid6)-%picture[ref=missing,width=400,sid=7]", new SVGExporter(null));
        List<Element> top = childGroups(doc.getDocumentElement());
        assertEquals(2, top.size());
        assertEquals("5", top.get(0).getAttribute("data-jsesh-sid"));
        assertEquals("6", childGroups(top.get(0)).get(0).getAttribute("data-jsesh-sid"));
        assertEquals("7", top.get(1).getAttribute("data-jsesh-sid"));
        assertEquals("missing", top.get(1).getAttribute("data-jsesh-picture"));
        assertTrue(top.get(1).getElementsByTagNameNS(SVG_NS, "path").getLength() > 0);
    }

    @Test
    void zonesWithoutOptions() throws Exception {
        SVGExporter exporter = new SVGExporter(null);
        exporter.setAnnotationOptions(new SvgSignAnnotationOptions(true, false, false, false, false, ""));
        Document doc = export("%zone(B1)", exporter);
        List<Element> top = childGroups(doc.getDocumentElement());
        assertEquals(1, top.size());
        assertEquals("B1", top.get(0).getAttribute("data-jsesh-code"));
        // With the option, an empty value for a zone without options.
        Document doc2 = export("%zone(B1)", new SVGExporter(null));
        Element zone = childGroups(doc2.getDocumentElement()).get(0);
        assertTrue(zone.hasAttribute("data-jsesh-zone"));
        assertEquals("", zone.getAttribute("data-jsesh-zone"));
    }
}
