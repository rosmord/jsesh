package jsesh.appli.dialogs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import jsesh.document.HieroglyphicTextModel;

class ReplaceSignDialogTest {

    private static Optional<String> lone(String mdc) throws Exception {
        HieroglyphicTextModel m = new HieroglyphicTextModel();
        m.setMDCCode(mdc);
        return ReplaceSignDialog.loneSignCode(m.getHieroglyphicText());
    }

    @Test
    void acceptsOnePlainSign() throws Exception {
        assertEquals(Optional.of("A1"), lone("A1"));
        assertEquals(Optional.of("w"), lone("w"));
    }

    @Test
    void rejectsAnythingElse() throws Exception {
        for (String mdc : new String[] {"", "A1-B1", "A1:B1", "A1*B1", "<-A1->", "A1\\R90", "A1\\50", "A1#12", "..",
                "!"}) {
            assertEquals(Optional.empty(), lone(mdc), mdc);
        }
    }
}
