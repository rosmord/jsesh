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

import java.util.Optional;

import org.junit.jupiter.api.Test;

import jsesh.document.HieroglyphicTextModel;
import jsesh.model.MDCPosition;
import jsesh.model.PictureParameters;
import jsesh.model.ZoneParameters;

/// Editing free zones and pictures: creating a free zone, turning a zone into
/// a free one, inserting and changing pictures, moving a zone.
class JMDCEditorPictureTest {

    private static JMDCEditorWorkflow workflow(String mdc) throws Exception {
        HieroglyphicTextModel model = new HieroglyphicTextModel();
        model.setMDCCode(mdc);
        return new JMDCEditorWorkflow(model, code -> null);
    }

    private static MDCPosition pos(int... path) {
        return MDCPosition.of(path);
    }

    private static String code(JMDCEditorWorkflow w) {
        return w.getMDCCode().replaceAll("\\s", "");
    }

    @Test
    void aFreeZoneWrapsTheSelectedQuadratsInAZone() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-B1-%picture[ref=pic1]-C1");
        w.moves().setCursor(pos(0));
        w.moves().setMark(pos(4));
        assertTrue(w.zones().addFree());
        assertEquals("%zone[layout=free](%zone(A1-B1)-%picture[ref=pic1]-%zone(C1))", code(w).replaceAll("-$", ""));
        // The cursor is in the free zone, after its last item.
        assertEquals(pos(0, 0, 3), w.getCaret().getInsertExactPosition());
        assertTrue(w.zones().isCaretInFreeZone());
        w.undo();
        assertEquals("A1-B1-%picture[ref=pic1]-C1", code(w).replaceAll("-$", ""));
    }

    @Test
    void anEmptyFreeZoneCanBeInserted() throws Exception {
        JMDCEditorWorkflow w = workflow("A1");
        w.moves().setCursor(pos(1));
        assertTrue(w.zones().addFree());
        assertTrue(code(w).startsWith("A1-%zone[layout=free]()"), code(w));
    }

    @Test
    void aZoneWhichBecomesFreeHasItsContentWrapped() throws Exception {
        JMDCEditorWorkflow w = workflow("%zone(A1-B1)-C1");
        w.moves().setCursor(pos(0, 0, 1));
        ZoneParameters p = w.zones().getParametersAtCaret().orElseThrow();
        assertTrue(w.zones().setParametersAtCaret(p.withFree(true)));
        assertEquals("%zone[layout=free](%zone(A1-B1))-C1", code(w).replaceAll("-$", ""));
        assertEquals(pos(0, 0, 1), w.getCaret().getInsertExactPosition());
        w.undo();
        assertEquals("%zone(A1-B1)-C1", code(w).replaceAll("-$", ""));
    }

    @Test
    void aZoneInAFreeZoneCanBeMoved() throws Exception {
        JMDCEditorWorkflow w = workflow("%zone[layout=free](%zone[x=10,y=20](A1-B1))");
        w.moves().setCursor(pos(0, 0, 0, 0, 1));
        assertTrue(w.zones().isCurrentZoneInFreeZone());
        ZoneParameters p = w.zones().getParametersAtCaret().orElseThrow();
        w.zones().setParametersAtCaret(p.withPosition(300, 400));
        assertEquals("%zone[layout=free](%zone[x=300,y=400](A1-B1))", code(w).replaceAll("-$", ""));
        assertEquals(pos(0, 0, 0, 0, 1), w.getCaret().getInsertExactPosition());
        // The free zone itself is not in a free zone.
        w.moves().setCursor(pos(0, 0, 0));
        assertFalse(w.zones().isCurrentZoneInFreeZone());
    }

    @Test
    void aPictureIsInsertedAtTheCursor() throws Exception {
        JMDCEditorWorkflow w = workflow("%zone[layout=free](%zone(A1))-B1");
        w.moves().setCursor(pos(0, 0, 1));
        assertTrue(w.pictures().insert(new PictureParameters("pic1", 100, 200, 1000, PictureParameters.UNSET)));
        assertEquals("%zone[layout=free](%zone(A1)-%picture[ref=pic1,x=100,y=200,width=1000])-B1",
                code(w).replaceAll("-$", ""));
        // Outside a free zone, the position is not written.
        w.moves().setCursor(pos(2));
        assertTrue(w.pictures().insert(new PictureParameters("pic1", 100, 200, 300, PictureParameters.UNSET)));
        assertTrue(code(w).endsWith("B1-%picture[ref=pic1,width=300]"), code(w));
    }

    @Test
    void aPictureCantGoInACartouche() throws Exception {
        JMDCEditorWorkflow w = workflow("<-ra-mn->");
        w.moves().setCursor(pos(0, 0, 0, 0, 1));
        assertFalse(w.pictures().insert(new PictureParameters("pic1")));
        assertEquals("<-ra-mn->", code(w).replaceAll("-$", ""));
    }

    @Test
    void thePictureAtTheCursorIsTheSelectionOrANeighbour() throws Exception {
        JMDCEditorWorkflow w = workflow("A1-%picture[ref=pic1]-B1-%picture[ref=pic2]");
        // Just after pic1.
        w.moves().setCursor(pos(2));
        assertEquals("pic1", w.pictures().getParametersAtCaret().map(PictureParameters::ref).orElse(null));
        // Just before pic2 (B1 is before the cursor).
        w.moves().setCursor(pos(3));
        assertEquals("pic2", w.pictures().getParametersAtCaret().map(PictureParameters::ref).orElse(null));
        // Between A1 and the start: none.
        w.moves().setCursor(pos(0));
        assertEquals(Optional.empty(), w.pictures().getParametersAtCaret());
        // A selection of one picture.
        w.moves().setCursor(pos(1));
        w.moves().setMark(pos(2));
        assertEquals("pic1", w.pictures().getParametersAtCaret().map(PictureParameters::ref).orElse(null));
        // A larger selection: none.
        w.moves().setMark(pos(3));
        assertEquals(Optional.empty(), w.pictures().getParametersAtCaret());
    }

    @Test
    void thePictureAtTheCursorCanBeChangedAndTheChangeUndone() throws Exception {
        JMDCEditorWorkflow w = workflow("%zone[layout=free](%picture[ref=pic1,x=0,y=0,width=500]-%zone(A1))");
        w.moves().setCursor(pos(0, 0, 1));
        assertTrue(w.pictures().isInFreeZone());
        PictureParameters p = w.pictures().getParametersAtCaret().orElseThrow();
        assertTrue(w.pictures().setParametersAtCaret(p.withPosition(50, 60).withRef("pic2")));
        assertEquals("%zone[layout=free](%picture[ref=pic2,x=50,y=60,width=500]-%zone(A1))",
                code(w).replaceAll("-$", ""));
        assertEquals(pos(0, 0, 1), w.getCaret().getInsertExactPosition());
        w.undo();
        assertEquals("%zone[layout=free](%picture[ref=pic1,x=0,y=0,width=500]-%zone(A1))",
                code(w).replaceAll("-$", ""));
    }

    @Test
    void typingDirectlyInAFreeZoneDoesNothing() throws Exception {
        JMDCEditorWorkflow w = workflow("%zone[layout=free](%zone(A1))");
        w.moves().setCursor(pos(0, 0, 1));
        w.typing().addSign("B1");
        assertEquals("%zone[layout=free](%zone(A1))", code(w).replaceAll("-$", ""));
    }
}
