package jsesh.render.draw;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import jsesh.mdcreader.MDCParserModelGenerator;
import jsesh.model.Hieroglyph;
import jsesh.model.ModelElement;
import jsesh.model.Zone;
import jsesh.parser.MDCSyntaxError;

/// The annotations computed for the signs in the SVG export.
class ConfigurableSignAnnotatorTest {

    private static final SvgSignAnnotationOptions ALL = new SvgSignAnnotationOptions(true, true, true, true, true, "");

    /// The hieroglyphs of a text, in order.
    static List<Hieroglyph> signs(String mdc) throws MDCSyntaxError {
        List<Hieroglyph> result = new ArrayList<>();
        collect(new MDCParserModelGenerator().parse(mdc), result);
        return result;
    }

    private static void collect(ModelElement e, List<Hieroglyph> result) {
        if (e instanceof Hieroglyph h) {
            result.add(h);
        }
        for (int i = 0; i < e.getNumberOfChildren(); i++) {
            collect(e.getChildAt(i), result);
        }
    }

    private static Map<String, String> annotate(SvgSignAnnotationOptions options, String mdc, int i)
            throws MDCSyntaxError {
        return new ConfigurableSignAnnotator(options).annotate(signs(mdc).get(i));
    }

    private static SvgSignAnnotationOptions modifiers(String list) {
        return new SvgSignAnnotationOptions(false, false, false, false, false, list);
    }

    @Test
    void nothingWhenNoOption() throws MDCSyntaxError {
        assertTrue(annotate(SvgSignAnnotationOptions.NONE, "A1\\sid3\\det", 0).isEmpty());
        assertTrue(SvgSignAnnotationOptions.NONE.isEmpty());
    }

    @Test
    void codeIsCanonical() throws MDCSyntaxError {
        assertEquals(Map.of("data-jsesh-code", "D21"), annotate(SvgSignAnnotationOptions.DEFAULT, "r", 0));
    }

    @Test
    void sid() throws MDCSyntaxError {
        assertEquals(Map.of("data-jsesh-code", "A1", "data-jsesh-sid", "345"),
                annotate(SvgSignAnnotationOptions.DEFAULT, "A1\\sid345", 0));
    }

    @Test
    void wordAndSentenceEnds() throws MDCSyntaxError {
        String mdc = "n_G17  A1";
        assertEquals("word", annotate(ALL, mdc, 0).get("data-jsesh-ending"));
        assertEquals("sentence", annotate(ALL, mdc, 1).get("data-jsesh-ending"));
        assertNull(annotate(ALL, mdc, 2).get("data-jsesh-ending"));
    }

    @Test
    void grammar() throws MDCSyntaxError {
        assertEquals("true", annotate(ALL, "A1-=n", 1).get("data-jsesh-grammar"));
        assertNull(annotate(ALL, "A1-=n", 0).get("data-jsesh-grammar"));
    }

    @Test
    void listedModifiersOnly() throws MDCSyntaxError {
        assertEquals(Map.of("data-jsesh-det", "true"), annotate(modifiers("det"), "A1\\det\\red", 0));
        assertTrue(annotate(modifiers("phon"), "A1\\det", 0).isEmpty());
        assertEquals(Map.of("data-jsesh-col", "50"), annotate(modifiers("col"), "A1\\col50", 0));
    }

    @Test
    void renamedModifiers() throws MDCSyntaxError {
        assertEquals(Map.of("data-jsesh-doubtful", "true"), annotate(modifiers("?=doubtful"), "A1\\?", 0));
        assertEquals(Map.of("data-jsesh-det", "true"), annotate(modifiers("Det"), "A1\\Det", 0));
    }

    @Test
    void freeZonesAndTheirPositions() throws MDCSyntaxError {
        Zone free = (Zone) new MDCParserModelGenerator()
                .parse("%zone[layout=free](%zone[x=600,y=300](A1))").getChildAt(0);
        Zone placed = (Zone) free.getContent().getItemAt(0);
        ConfigurableSignAnnotator annotator = new ConfigurableSignAnnotator(SvgSignAnnotationOptions.DEFAULT);
        assertEquals(Map.of("data-jsesh-zone", "layout=free"), annotator.annotateZone(free));
        assertEquals(Map.of("data-jsesh-zone", "x=600,y=300"), annotator.annotateZone(placed));
    }

    @Test
    void incorrectLists() {
        assertNull(ConfigurableSignAnnotator.checkModifierList(" det , phon,?=doubtful "));
        assertNull(ConfigurableSignAnnotator.checkModifierList(""));
        // Reserved names.
        assertNotNull(ConfigurableSignAnnotator.checkModifierList("code"));
        assertNotNull(ConfigurableSignAnnotator.checkModifierList("sid"));
        assertNotNull(ConfigurableSignAnnotator.checkModifierList("x=grammar"));
        assertNotNull(ConfigurableSignAnnotator.checkModifierList("zone"));
        // Unusable attribute names.
        assertNotNull(ConfigurableSignAnnotator.checkModifierList("?"));
        assertNotNull(ConfigurableSignAnnotator.checkModifierList("x=Bad"));
        assertNotNull(ConfigurableSignAnnotator.checkModifierList("=x"));
        // Two entries, same attribute.
        assertNotNull(ConfigurableSignAnnotator.checkModifierList("det, Det"));
        assertNotNull(ConfigurableSignAnnotator.checkModifierList("det, x=det"));
        assertThrows(IllegalArgumentException.class,
                () -> new ConfigurableSignAnnotator(modifiers("code")));
    }
}
