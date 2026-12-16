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

import java.awt.font.FontRenderContext;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jsesh.document.HieroglyphicTextModel;
import jsesh.glyphs.fonts.PredefinedFonts;
import jsesh.io.mdc.MdcTextHelper;
import jsesh.model.HieroglyphicText;
import jsesh.model.Insert;
import jsesh.sharedvocabulary.InsertionDirection;
import jsesh.parser.MDCSyntaxError;
import jsesh.ui.editor.workflow.InsertionChoice;
import jsesh.render.context.JSeshRenderContext;
import jsesh.render.context.JSeshTechRenderContext;
import jsesh.render.layout.insert.InsertionRanker;
import jsesh.render.style.JSeshStyle;

/// Building insertions (`%insert`) from the editor, and choosing among the ways of inserting.
class JMDCEditorWorkflowInsertionTest {

    private JMDCEditorWorkflow workflow;
    private InsertionRanker ranker;

    @BeforeEach
    void setUp() {
        workflow = new JMDCEditorWorkflow(new HieroglyphicTextModel(), code -> null);
        JSeshRenderContext renderContext = new JSeshRenderContext(JSeshStyle.DEFAULT,
                PredefinedFonts.buildAllEmbeddedFonts());
        ranker = new InsertionRanker(renderContext,
                new JSeshTechRenderContext(new FontRenderContext(null, true, true), 1.0));
    }

    private void text(String mdc) throws MDCSyntaxError {
        workflow.setMDCCode(mdc);
        workflow.moves().toLineEnd();
    }

    private static String mdc(InsertionChoice choice) {
        HieroglyphicText text = new HieroglyphicText();
        text.addTopItem(choice.insert().deepCopy().buildTopItem());
        return MdcTextHelper.toMdc(text);
    }

    @Test
    void groupsTheTwoItemsBeforeTheCursor() throws MDCSyntaxError {
        text("A1-D36-t");
        assertTrue(workflow.insertions().group(ranker));
        String result = workflow.getMDCCode();
        assertTrue(result.startsWith("A1-%insert[dir="), result);
        assertTrue(result.contains("D36") && result.contains("t"), result);
        assertTrue(workflow.insertions().hasInsertionBeforeCaret());
    }

    @Test
    void needsTwoItems() throws MDCSyntaxError {
        text("D36");
        assertFalse(workflow.insertions().group(ranker));
        assertEquals("D36", workflow.getMDCCode());
    }

    @Test
    void theAutomaticChoiceIsTheBestRanked() throws MDCSyntaxError {
        text("D36-t");
        workflow.insertions().group(ranker);
        assertTrue(workflow.insertions().prepareChoice(ranker));
        assertEquals(0, workflow.insertions().getSelectedIndex());
        assertEquals(mdc(workflow.insertions().getChoices().get(0)), workflow.getMDCCode());
    }

    @Test
    void selectingReplacesTheInsertion() throws MDCSyntaxError {
        text("D36-t");
        workflow.insertions().group(ranker);
        workflow.insertions().prepareChoice(ranker);
        List<InsertionChoice> choices = workflow.insertions().getChoices();
        assertTrue(choices.size() >= 9, "at least the 9 directions with the current main group");
        workflow.insertions().select(3);
        assertEquals(mdc(choices.get(3)), workflow.getMDCCode());
        workflow.insertions().select(5);
        assertEquals(mdc(choices.get(5)), workflow.getMDCCode());
        assertTrue(workflow.insertions().hasInsertionBeforeCaret());
    }

    @Test
    void choicesLeaveASingleStepInTheUndoHistory() throws MDCSyntaxError {
        text("D36-t");
        workflow.insertions().group(ranker);
        workflow.insertions().prepareChoice(ranker);
        workflow.insertions().select(3);
        workflow.insertions().select(5);
        workflow.undo();
        assertEquals(mdc(workflow.insertions().getChoices().get(0)), workflow.getMDCCode());
        workflow.undo();
        assertEquals("D36-t", workflow.getMDCCode());
    }

    @Test
    void comingBackToTheOriginalLeavesNoTrace() throws MDCSyntaxError {
        text("D36-t");
        workflow.insertions().group(ranker);
        workflow.insertions().prepareChoice(ranker);
        workflow.insertions().select(3);
        workflow.insertions().select(0);
        workflow.undo();
        assertEquals("D36-t", workflow.getMDCCode());
    }

    @Test
    void nothingToChooseWithoutAnInsertion() throws MDCSyntaxError {
        text("D36-t");
        assertFalse(workflow.insertions().hasInsertionBeforeCaret());
        assertFalse(workflow.insertions().prepareChoice(ranker));
    }

    private Insert currentInsert() {
        return workflow.insertions().getSelected().insert();
    }

    @Test
    void choosingADirectionKeepsTheGroups() throws MDCSyntaxError {
        text("D36-t");
        workflow.insertions().group(ranker);
        workflow.insertions().prepareChoice(ranker);
        Insert before = currentInsert();
        workflow.insertions().selectDirection(InsertionDirection.BOTTOM_END);
        Insert after = currentInsert();
        assertEquals(InsertionDirection.BOTTOM_END, after.getDirection());
        assertTrue(after.getMain().equalsIgnoreId(before.getMain()));
        assertEquals(mdc(workflow.insertions().getSelected()), workflow.getMDCCode());
    }

    @Test
    void choicesKeepTheReadingOrderOfTheGroups() throws MDCSyntaxError {
        text("D36-t");
        workflow.insertions().group(ranker);
        workflow.insertions().prepareChoice(ranker);
        Insert original = currentInsert();
        boolean sawSecondTarget = false;
        for (InsertionChoice choice : workflow.insertions().getChoices()) {
            Insert insert = choice.insert();
            assertTrue(insert.getFirst().equalsIgnoreId(original.getFirst()), mdc(choice));
            assertTrue(insert.getSecond().equalsIgnoreId(original.getSecond()), mdc(choice));
            sawSecondTarget |= insert.getTarget() == Insert.TARGET_SECOND;
        }
        assertTrue(sawSecondTarget, "the second group can also be the target");
    }

    @Test
    void anInsertionWithTheSecondArgumentAsTargetKeepsItsTarget() throws MDCSyntaxError {
        text("%insert[dir=bs,target=2](t,D36)");
        assertTrue(workflow.insertions().prepareChoice(ranker));
        Insert before = currentInsert();
        assertEquals(Insert.TARGET_SECOND, before.getTarget());
        workflow.insertions().selectDirection(InsertionDirection.TOP_END);
        Insert after = currentInsert();
        assertEquals(Insert.TARGET_SECOND, after.getTarget());
        assertTrue(after.getFirst().equalsIgnoreId(before.getFirst()));
        assertTrue(workflow.getMDCCode().startsWith("%insert[dir=te,target=2]"), workflow.getMDCCode());
    }

    @Test
    void enlargementOnlyAppliesWhereItHasAnEffect() throws MDCSyntaxError {
        text("D36-t");
        workflow.insertions().group(ranker);
        workflow.insertions().prepareChoice(ranker);
        workflow.insertions().selectDirection(InsertionDirection.TOP_END);
        workflow.insertions().changeEnlargement(10, 5);
        assertEquals(10, workflow.insertions().getDw());
        assertEquals(5, workflow.insertions().getDh());
        assertTrue(workflow.getMDCCode().startsWith("%insert[dir=te,dw=10,dh=5]"), workflow.getMDCCode());
        // dw has no effect from the top: it is not written, but it is kept.
        workflow.insertions().selectDirection(InsertionDirection.TOP);
        assertTrue(workflow.getMDCCode().startsWith("%insert[dir=t,dh=5]"), workflow.getMDCCode());
        workflow.insertions().selectDirection(InsertionDirection.TOP_END);
        assertTrue(workflow.getMDCCode().startsWith("%insert[dir=te,dw=10,dh=5]"), workflow.getMDCCode());
    }

    @Test
    void enlargementIsNeverNegative() throws MDCSyntaxError {
        text("D36-t");
        workflow.insertions().group(ranker);
        workflow.insertions().prepareChoice(ranker);
        workflow.insertions().changeEnlargement(-5, -5);
        assertEquals(0, workflow.insertions().getDw());
        assertEquals(0, workflow.insertions().getDh());
    }

    @Test
    void enlargementLeavesASingleStepInTheUndoHistory() throws MDCSyntaxError {
        text("D36-t");
        workflow.insertions().group(ranker);
        String grouped = workflow.getMDCCode();
        workflow.insertions().prepareChoice(ranker);
        workflow.insertions().selectDirection(InsertionDirection.CENTER);
        workflow.insertions().changeEnlargement(5, 0);
        workflow.insertions().changeEnlargement(5, 0);
        assertTrue(workflow.getMDCCode().startsWith("%insert[dir=c,dw=10]"), workflow.getMDCCode());
        workflow.undo();
        assertEquals(grouped, workflow.getMDCCode());
    }

    @Test
    void cancellingPutsBackTheOriginal() throws MDCSyntaxError {
        text("D36-t");
        workflow.insertions().group(ranker);
        String grouped = workflow.getMDCCode();
        workflow.insertions().prepareChoice(ranker);
        workflow.insertions().selectDirection(InsertionDirection.CENTER);
        workflow.insertions().changeEnlargement(5, 5);
        workflow.insertions().cancelChoice();
        assertEquals(grouped, workflow.getMDCCode());
        workflow.undo();
        assertEquals("D36-t", workflow.getMDCCode());
    }

    @Test
    void anExistingEnlargementIsKept() throws MDCSyntaxError {
        text("%insert[dir=te,dw=20](D36,t)");
        assertTrue(workflow.insertions().prepareChoice(ranker));
        assertEquals(20, workflow.insertions().getDw());
        assertEquals(InsertionDirection.TOP_END, currentInsert().getDirection());
        assertEquals(20, currentInsert().getDw());
    }
}
