/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import jsesh.document.HieroglyphicTextModel;
import jsesh.glyphs.possibilities.PossibilitiesList;

/// Changing the style (latin, italic, bold) of the selected text
/// ([Typing#restyleSelection(InputMode)]).
class TypingRestyleTest {

    private static JMDCEditorWorkflow workflow(String mdc) throws Exception {
        HieroglyphicTextModel model = new HieroglyphicTextModel();
        model.setMDCCode(mdc);
        JMDCEditorWorkflow w = new JMDCEditorWorkflow(model,
                code -> PossibilitiesList.ofSigns(code, List.of(code)));
        w.moves().toLineEnd();
        return w;
    }

    private static String code(JMDCEditorWorkflow w) {
        return w.getMDCCode().replaceAll("\\s", "");
    }

    @Test
    void latinBecomesItalic() throws Exception {
        JMDCEditorWorkflow w = workflow("+lsome+s");
        w.moves().selectAll();
        assertTrue(w.typing().canRestyleSelection(InputMode.ITALIC));
        w.typing().restyleSelection(InputMode.ITALIC);
        assertEquals("+isome+s", code(w));
    }

    @Test
    void onlyTextChanges() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-+iab+s-B1-+tx+s-+bc+s");
        w.moves().selectAll();
        w.typing().restyleSelection(InputMode.LATIN);
        assertEquals("A1-+lab+s-B1-+tx+s-+lc+s", code(w));
    }

    @Test
    void nothingToRestyle() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-+tx+s");
        w.moves().selectAll();
        assertFalse(w.typing().canRestyleSelection(InputMode.BOLD));
        assertFalse(w.typing().canRestyleSelection(InputMode.TRANSLITERATION));
    }

    @Test
    void withoutSelectionNothingChanges() throws Exception {
        JMDCEditorWorkflow w = workflow("+lab+s");
        assertFalse(w.typing().canRestyleSelection(InputMode.BOLD));
        w.typing().restyleSelection(InputMode.BOLD);
        assertEquals("+lab+s", code(w));
    }

    @Test
    void oneUndo() throws Exception {
        JMDCEditorWorkflow w = workflow("+lab+s");
        w.moves().selectAll();
        w.typing().restyleSelection(InputMode.BOLD);
        w.undo();
        assertEquals("+lab+s", code(w));
    }
}
