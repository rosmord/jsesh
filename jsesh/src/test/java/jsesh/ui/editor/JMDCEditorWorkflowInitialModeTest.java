package jsesh.ui.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import jsesh.document.HieroglyphicTextModel;

/// A new workflow starts in the mode suggested by the text at the caret.
class JMDCEditorWorkflowInitialModeTest {

    private static JMDCEditorWorkflow workflow(String mdc) throws Exception {
        HieroglyphicTextModel model = new HieroglyphicTextModel();
        model.setMDCCode(mdc);
        return new JMDCEditorWorkflow(model, code -> null);
    }

    @Test
    void textStartingWithLatinStartsInLatinMode() throws Exception {
        assertEquals(InputMode.LATIN, workflow("+lab cd+s-A1").typing().getMode());
    }

    @Test
    void textStartingWithHieroglyphsStartsInHieroglyphMode() throws Exception {
        assertEquals(InputMode.HIEROGLYPHS, workflow("A1-B1").typing().getMode());
    }

    @Test
    void emptyTextStartsInHieroglyphMode() throws Exception {
        assertEquals(InputMode.HIEROGLYPHS, workflow("").typing().getMode());
    }
}
