package jsesh.ui.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import jsesh.model.constants.TextDirection;
import jsesh.model.constants.TextOrientation;
import jsesh.ui.editor.arrows.ArrowKeyMode;
import jsesh.ui.editor.arrows.ArrowKeyPolicies;
import jsesh.ui.editor.arrows.LogicalArrowKeyPolicy;

class JMDCEditorArrowModeTest {

    private static ArrowKeyMode mode(JMDCEditor editor) {
        return ((LogicalArrowKeyPolicy) editor.getArrowKeyPolicy()).mode();
    }

    @Test
    void switchableArrowsFollowTheDocumentLayout() {
        JMDCEditor editor = new JMDCEditor();
        editor.setArrowKeyPolicy(ArrowKeyPolicies.LOGICAL_SWITCHABLE.create(TextDirection.LEFT_TO_RIGHT));
        editor.setTextOrientation(TextOrientation.VERTICAL);
        editor.setTextDirection(TextDirection.RIGHT_TO_LEFT);
        assertEquals(new ArrowKeyMode(TextDirection.RIGHT_TO_LEFT, TextOrientation.VERTICAL), mode(editor));

        // A manual choice is kept while the document layout does not change.
        ArrowKeyMode manual = ArrowKeyMode.defaultMode();
        editor.setArrowKeyPolicy(((LogicalArrowKeyPolicy) editor.getArrowKeyPolicy()).withMode(manual));
        editor.setJSeshStyle(editor.getJSeshStyle().copy().build());
        assertEquals(manual, mode(editor));
    }

    @Test
    void fixedArrowsDoNotFollowTheDocument() {
        JMDCEditor editor = new JMDCEditor();
        editor.setArrowKeyPolicy(ArrowKeyPolicies.LOGICAL_FIXED.create(TextDirection.LEFT_TO_RIGHT));
        editor.setTextDirection(TextDirection.RIGHT_TO_LEFT);
        assertEquals(ArrowKeyMode.defaultMode(), mode(editor));
    }
}
