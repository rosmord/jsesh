/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.util.List;

import jsesh.document.HieroglyphicTextModel;
import jsesh.glyphs.possibilities.PossibilitiesList;

/// The line commands insert their item *after* the sign being typed: the code
/// typed so far becomes a sign first (`EditingSession#commitTyping()`), as if
/// a space had been typed.
///
/// (`-` is a code character for the workflow: signs typed one after the other
/// are separated by spaces, not by `-`.)
class JMDCEditorLinesTypingTest {

    private static JMDCEditorWorkflow workflow(String mdc) throws Exception {
        HieroglyphicTextModel model = new HieroglyphicTextModel();
        model.setMDCCode(mdc);
        // Each code typed stands for the sign with this code.
        JMDCEditorWorkflow w = new JMDCEditorWorkflow(model,
                code -> PossibilitiesList.ofSigns(code, List.of(code)));
        w.moves().toLineEnd();
        return w;
    }

    private static void type(JMDCEditorWorkflow w, String keys) {
        for (char c : keys.toCharArray()) {
            w.typing().keyTyped(c);
        }
    }

    private static String code(JMDCEditorWorkflow w) {
        return w.getMDCCode().replaceAll("\\s", "");
    }

    @Test
    void lineBreakAfterTheSignBeingTyped() throws Exception {
        JMDCEditorWorkflow w = workflow("A1");
        type(w, "B1");
        w.lines().insertLineBreak();
        assertEquals("A1-B1-!", code(w));
        assertEquals(0, w.typing().getCurrentCode().length());
    }

    @Test
    void pageBreakAfterTheSignBeingTyped() throws Exception {
        JMDCEditorWorkflow w = workflow("A1");
        type(w, "B1");
        w.lines().insertPageBreak();
        assertEquals("A1-B1-!!", code(w));
    }

    @Test
    void tabAfterTheSignBeingTyped() throws Exception {
        JMDCEditorWorkflow w = workflow("A1");
        type(w, "B1");
        assertTrue(w.lines().insertTab());
        assertEquals("A1-B1-%tab", code(w));
    }

    @Test
    void sameResultAsTypingASpace() throws Exception {
        JMDCEditorWorkflow typed = workflow("A1");
        type(typed, "B1 ");
        JMDCEditorWorkflow committed = workflow("A1");
        type(committed, "B1");
        committed.lines().insertLineBreak();
        assertEquals(code(typed) + "-!", code(committed));
    }

    @Test
    void groupingSeparatorIsHonoured() throws Exception {
        JMDCEditorWorkflow w = workflow("A1");
        type(w, ":B1");
        w.lines().insertLineBreak();
        assertEquals("A1:B1-!", code(w));
    }
}
