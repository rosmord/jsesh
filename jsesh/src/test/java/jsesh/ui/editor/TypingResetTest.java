package jsesh.ui.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jsesh.document.HieroglyphicTextModel;
import jsesh.glyphs.possibilities.PossibilitiesList;
import jsesh.glyphs.possibilities.PossibilityRepository;
import jsesh.model.MDCPosition;

/// The end of the typing in progress ([Typing]): any change of the text or of
/// the caret not made by the typing itself ends it (possibilities forgotten,
/// separator reset), whoever makes it.
class TypingResetTest {

    private JMDCEditorWorkflow w;

    @BeforeEach
    void setUp() {
        Map<String, PossibilitiesList> lists = Map.of(
                "m", PossibilitiesList.ofSigns("m", List.of("G17", "U1", "Aa15")));
        PossibilityRepository repository = code -> lists.getOrDefault(code, PossibilitiesList.empty(code));
        w = new JMDCEditorWorkflow(new HieroglyphicTextModel(), repository);
    }

    private void type(String keys) {
        for (char c : keys.toCharArray()) {
            w.typing().keyTyped(c);
        }
    }

    private String mdc() {
        return w.getMDCCode().replaceAll("[\\s-]", "");
    }

    @Test
    void theTypingDoesNotEndItself() {
        type("A1:B1 m  ");
        assertEquals("A1:B1U1", mdc());
    }

    @Test
    void anUndoForgetsThePossibilities() {
        // Formerly, the space after the undo called nextPossibility, which
        // undid once more (removing A1).
        type("A1 m ");
        w.undo();
        assertEquals("A1", mdc());
        type(" ");
        assertEquals("A1", mdc());
    }

    @Test
    void anUndoEndsTheGrouping() {
        type("A1 B1:");
        assertEquals(':', w.typing().getCurrentSeparator());
        w.undo();
        assertEquals(' ', w.typing().getCurrentSeparator());
    }

    @Test
    void aDirectMoveOfTheCaretForgetsThePossibilities() {
        type("m ");
        w.getCaret().setInsertPosition(new MDCPosition(0));
        type(" ");
        assertEquals("G17", mdc());
    }

    @Test
    void anInsertionFromOutsideEndsTheGrouping() {
        // e.g. a sign from the palette.
        type("A1:");
        w.typing().addSign("C1");
        type("B1 ");
        assertEquals("A1C1B1", mdc());
    }

    @Test
    void theCodeBeingTypedIsKept() {
        type("A1:B");
        w.moves().previous();
        assertEquals("B", w.typing().getCurrentCode());
        assertEquals(' ', w.typing().getCurrentSeparator());
    }

    @Test
    void aLineBreakCommitsTheSignBeingTyped() {
        type("A1:B1");
        w.lines().insertLineBreak();
        assertEquals("A1:B1!", mdc());
        assertEquals(' ', w.typing().getCurrentSeparator());
    }
}
