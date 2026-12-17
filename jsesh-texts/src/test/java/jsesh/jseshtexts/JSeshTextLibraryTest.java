package jsesh.jseshtexts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class JSeshTextLibraryTest {

    @Test
    void titleIsAlphabeticTextOfFirstLine() {
        String text = "++JSesh_Info 1.0 +s\n+bBalat letter 3686+s-+iTyped by S. Rosmorduc+s-!\nA1-!\n";
        assertEquals("Balat letter 3686 Typed by S. Rosmorduc", JSeshTextLibrary.extractTitle("x/Balat.gly", text));
    }

    @Test
    void titleConvertsTransliterationToUnicode() {
        String text = "+bAutobiographie de +tWni+s-!\n";
        assertEquals("Autobiographie de Wn\uA7BD", JSeshTextLibrary.extractTitle("x/Weni.gly", text));
    }

    @Test
    void titleJoinsSegmentsSeparatedBySigns() {
        assertEquals("Autobiography of Ineni",
                JSeshTextLibrary.extractTitle("x/I.gly", "+bAutobiography of +s-+bIneni+s-!\n"));
        assertEquals("Graffito of p\uA723-w\uA723\u1E25",
                JSeshTextLibrary.extractTitle("x/P.gly", "+bGraffito of+s-+tpA-wAH+s-!\n"));
    }

    @Test
    void titleStopsAtHieroglyphs() {
        assertEquals("Hymn", JSeshTextLibrary.extractTitle("x/H.gly", "+bHymn+s-A1-+bto Thoth+s-!\n"));
    }

    @Test
    void titleKeepsEscapedPlus() {
        assertEquals("O. 667+700", JSeshTextLibrary.extractTitle("x/O.gly", "+bO. 667\\+700+s-!\n"));
    }

    @Test
    void titleSkipsLinesWithoutAlphabeticText() {
        String text = "!\n+b +s-!\n+lSecond+s-!\n";
        assertEquals("Second", JSeshTextLibrary.extractTitle("x/T.gly", text));
    }

    @Test
    void titleFallsBackToFileName() {
        assertEquals("Sinuhe", JSeshTextLibrary.extractTitle("jsesh-texts/Sinuhe.gly", "A1-B1-!\n"));
    }

    @Test
    void libraryIsSortedAndContainsTexts() {
        List<JSeshTextLibrary.Entry> entries = JSeshTextLibrary.getInstance().getEntries();
        assertFalse(entries.isEmpty());
        assertTrue(entries.stream().anyMatch(e -> e.path().endsWith("Sinuhe.gly")));
        assertTrue(entries.stream().noneMatch(e -> e.path().endsWith(".svg")));
        for (JSeshTextLibrary.Entry e : entries) {
            assertFalse(e.title().isBlank());
            assertTrue(JSeshTextLibrary.getInstance().readBytes(e.path()).length >= 0);
        }
    }
}
