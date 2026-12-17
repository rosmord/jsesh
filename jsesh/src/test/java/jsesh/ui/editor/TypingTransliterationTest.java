package jsesh.ui.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jsesh.document.HieroglyphicTextModel;
import jsesh.glyphs.possibilities.PossibilitiesList;
import jsesh.model.AlphabeticCharacter;
import jsesh.model.HieroglyphicText;

/// Typing transliteration: Shift chooses the letter (Manuel de Codage), and
/// Caps-Lock gives capitals, as in the transliteration keyboards of JSesh.
class TypingTransliterationTest {

    private JMDCEditorWorkflow w;

    @BeforeEach
    void setUp() {
        w = new JMDCEditorWorkflow(new HieroglyphicTextModel(), PossibilitiesList::empty);
        w.typing().setMode(InputMode.TRANSLITERATION);
    }

    /// The characters of the text, as `x` (small) or `^x` (capital).
    private List<String> letters() {
        HieroglyphicText text = w.getHieroglyphicTextModel().getHieroglyphicText();
        List<String> result = new ArrayList<>();
        for (int i = 0; i < text.getNumberOfChildren(); i++) {
            AlphabeticCharacter c = (AlphabeticCharacter) text.getTopItemAt(i);
            result.add((c.isUppercase() ? "^" : "") + Character.toString(c.getCodePoint()));
        }
        return result;
    }

    @Test
    void shiftChoosesTheLetter() {
        w.typing().keyTyped('x', false, false);
        w.typing().keyTyped('X', true, false);
        assertEquals(List.of("x", "X"), letters());
    }

    @Test
    void capsLockGivesACapital() {
        // macOS and Windows both give 'X' for Caps-Lock alone.
        w.typing().keyTyped('X', false, true);
        assertEquals(List.of("^x"), letters());
    }

    @Test
    void capsLockAndShiftGiveTheCapitalOfTheShiftedLetter() {
        w.typing().keyTyped('X', true, true); // macOS
        w.typing().keyTyped('x', true, true); // Windows
        assertEquals(List.of("^X", "^X"), letters());
    }

    @Test
    void theCaretHasNoEffect() {
        w.typing().keyTyped('^');
        w.typing().keyTyped('x');
        assertEquals(List.of("x"), letters());
        assertEquals(InputMode.TRANSLITERATION, w.typing().getMode());
    }

    @Test
    void theUppercaseModeGivesOneCapital() {
        w.typing().setMode(InputMode.UPPERCASE_TRANSLITERATION);
        w.typing().keyTyped('x');
        w.typing().keyTyped('x');
        assertEquals(List.of("^x", "x"), letters());
        assertEquals(InputMode.TRANSLITERATION, w.typing().getMode());
    }

    @Test
    void capsLockDoesNothingSpecialInLatin() {
        w.typing().setMode(InputMode.LATIN);
        w.typing().keyTyped('X', false, true);
        assertEquals(List.of("X"), letters());
    }
}
