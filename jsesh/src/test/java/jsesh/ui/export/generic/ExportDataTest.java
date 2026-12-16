package jsesh.ui.export.generic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import jsesh.document.HieroglyphicTextModel;
import jsesh.document.caret.MDCCaret;
import jsesh.model.MDCPosition;
import jsesh.ui.editor.JMDCEditorWorkflow;

/// The part of the text exported, from the caret.
class ExportDataTest {

    private static JMDCEditorWorkflow workflow(String mdc) throws Exception {
        HieroglyphicTextModel model = new HieroglyphicTextModel();
        model.setMDCCode(mdc);
        return new JMDCEditorWorkflow(model, code -> null);
    }

    private static ExportData exportData(JMDCEditorWorkflow w) {
        MDCCaret caret = w.getCaret();
        return new ExportData(null, caret, w.getHieroglyphicTextModel().getHieroglyphicText(), 1.0);
    }

    private static void assertRange(int start, int end, ExportData data) {
        assertEquals(new MDCPosition(start), data.getStart());
        assertEquals(new MDCPosition(end), data.getEnd());
    }

    @Test
    void topLevelSelection() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(B1-B2)-A2");
        w.moves().setCursor(MDCPosition.of(2));
        w.getCaret().setMarkPosition(MDCPosition.of(0));
        assertRange(0, 2, exportData(w));
    }

    /// A caret inside a zone used to give an empty export: both ends were
    /// the top-level position before the zone.
    @Test
    void pageInsideAZoneExportsTheZone() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(B1-B2)-A2");
        w.moves().setCursor(MDCPosition.of(1, 0, 0));
        w.moves().selectCurrentPage();
        assertRange(1, 2, exportData(w));
    }

    /// What the export action selects when nothing is: the page of the
    /// whole text, not the zone's.
    @Test
    void textPageAroundACaretInAZone() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-!!B1-%zone(C1-!!C2)-B2-!!D1");
        // 0 |A1| 1 |!!| 2 |B1| 3 |zone| 4 |B2| 5 |!!| 6 |D1| 7
        w.moves().setCursor(MDCPosition.of(3, 0, 0));
        w.moves().selectCurrentTextPage();
        assertRange(2, 5, exportData(w));
    }

    @Test
    void selectionFromOutsideToInsideAZone() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%zone(B1-B2)-A2");
        w.moves().setCursor(MDCPosition.of(0));
        w.getCaret().setMarkPosition(MDCPosition.of(1, 0, 1));
        assertRange(0, 2, exportData(w));
    }

    @Test
    void selectionInsideACartouche() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-<-B1-B2->-A2");
        w.moves().setCursor(MDCPosition.of(1, 0, 0, 0));
        w.getCaret().setMarkPosition(MDCPosition.of(1, 0, 0, 1));
        assertRange(1, 2, exportData(w));
    }
}
