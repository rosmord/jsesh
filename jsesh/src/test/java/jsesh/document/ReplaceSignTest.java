package jsesh.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import jsesh.io.mdc.MdCModelWriter;

class ReplaceSignTest {

    private static HieroglyphicTextModel model(String mdc) throws Exception {
        HieroglyphicTextModel m = new HieroglyphicTextModel();
        m.setMDCCode(mdc);
        m.setClean();
        return m;
    }

    private static String mdc(HieroglyphicTextModel m) {
        return new MdCModelWriter().toMdC(m.getHieroglyphicText());
    }

    @Test
    void replacesAtAnyDepthAndIsUndoneInOneStep() throws Exception {
        HieroglyphicTextModel m = model("p-A1:t-<-A1*B1->-A1\\R90-n");
        String before = mdc(m);
        assertEquals(3, m.replaceSign("A1", "A2"));
        assertEquals(mdc(model("p-A2:t-<-A2*B1->-A2\\R90-n")), mdc(m));
        m.undo();
        assertEquals(before, mdc(m));
        assertFalse(m.canUndo());
    }

    @Test
    void comparesCanonicalCodes() throws Exception {
        HieroglyphicTextModel m = model("w-G43");
        assertEquals(2, m.replaceSign("G43", "Z7"));
        assertEquals("Z7-Z7", mdc(m));
    }

    @Test
    void doesNothingWithoutOccurrence() throws Exception {
        HieroglyphicTextModel m = model("p-t");
        assertEquals(0, m.replaceSign("A1", "A2"));
        assertFalse(m.canUndo());
    }

    @Test
    void keepsSignIds() throws Exception {
        HieroglyphicTextModel m = model("A1\\sid2-t\\sid3");
        m.getSignIds().setPolicy(SignIdManager.Policy.NUMBERED);
        m.getSignIds().adopt(m.getHieroglyphicText());
        m.replaceSign("A1", "A2");
        assertEquals("A2\\sid2-t\\sid3", mdc(m));
    }
}
