package jsesh.jhotdraw.documentview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import jsesh.model.MDCPosition;
import jsesh.model.TextScope;
import jsesh.ui.editor.JMDCEditor;

/// The sections of the inspector follow the cursor. The buttons use the
/// editor's own actions here (in JSesh, those of the view's action map).
class InspectorPanelTest {

    private final JMDCEditor editor = new JMDCEditor();

    private InspectorPanel inspector(String mdc) {
        editor.setMDCText(mdc);
        return new InspectorPanel(editor.getActionMap(), editor);
    }

    @Test
    void signSectionsNeedASign() {
        InspectorPanel inspector = inspector("A1-G17");
        editor.getWorkflow().setCursor(new MDCPosition(2));
        inspector.refresh();
        assertTrue(inspector.isShown("inspector.sign"));
        assertTrue(inspector.isShown("inspector.group"));
        editor.getWorkflow().setCursor(new MDCPosition(0));
        inspector.refresh();
        assertFalse(inspector.isShown("inspector.sign"));
        assertFalse(inspector.isShown("inspector.group"));
    }

    @Test
    void insertionGridsAreAlwaysThere() {
        InspectorPanel inspector = inspector("");
        assertTrue(inspector.isShown("inspector.cartouches"));
        assertTrue(inspector.isShown("inspector.philology"));
        assertFalse(inspector.isShown("inspector.zone"));
    }

    @Test
    void theZoneSectionShowsTheSettingsOfTheZone() {
        InspectorPanel inspector = inspector("A1-%zone[frame](B1-B2)-A2");
        editor.getWorkflow().setCursor(TextScope.of(1, 0).positionAt(1));
        inspector.refresh();
        assertTrue(inspector.isShown("inspector.zone"));
        assertEquals(editor.getWorkflow().getZoneParametersAtCaret().orElseThrow(),
                inspector.shownZoneParameters());
        assertTrue(inspector.shownZoneParameters().frame());
    }

    @Test
    void anotherZoneIsLoadedEvenAfterAnEdit() {
        InspectorPanel inspector = inspector("%zone[frame](B1)-%zone(C1)");
        editor.getWorkflow().setCursor(TextScope.of(0, 0).positionAt(1));
        inspector.refresh();
        assertTrue(inspector.shownZoneParameters().frame());
        editor.getWorkflow().setCursor(TextScope.of(1, 0).positionAt(1));
        inspector.refresh();
        assertFalse(inspector.shownZoneParameters().frame());
    }
}
