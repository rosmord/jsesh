package jsesh.appli.documentview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import javax.swing.AbstractButton;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;

import org.junit.jupiter.api.Test;

import jsesh.ui.editor.InputMode;
import jsesh.ui.editor.JMDCEditor;

/// The commands of the document toolbar.
class DocumentToolBarTest {

    @Test
    void theToolBarGetsTheCommandsAroundWhatIsThere() {
        JMDCEditor editor = new JMDCEditor();
        JToolBar editing = new JToolBar();
        JToolBar layout = new JToolBar();
        JLabel existing = new JLabel("alignment");
        layout.add(existing);
        layout.add(Box.createHorizontalGlue());
        DocumentToolBar.install(editing, layout, editor.getActionMap(), editor);
        long buttons = Arrays.stream(editing.getComponents()).filter(c -> c instanceof AbstractButton).count();
        assertTrue(buttons >= 10, "input modes (line numbers included) and editing commands: " + buttons);
        // What was there stays first in the second part.
        List<Component> parts = Arrays.asList(layout.getComponents());
        assertEquals(0, parts.indexOf(existing));
        assertTrue(Stream.concat(Arrays.stream(editing.getComponents()), parts.stream())
                .noneMatch(c -> c instanceof AbstractButton b && b.isFocusable()),
                "no button takes the focus");
    }

    @Test
    void theFreeZonePartHasNoFocusableButtons() {
        JMDCEditor editor = new JMDCEditor();
        JToolBar freeZones = new JToolBar();
        // Without the application actions, only the actions of the editor exist:
        // the part must simply not fail.
        DocumentToolBar.installFreeZoneTools(freeZones, editor.getActionMap());
        assertTrue(Arrays.stream(freeZones.getComponents())
                .noneMatch(c -> c instanceof AbstractButton b && b.isFocusable()));
    }

    @Test
    void theInputModeButtonsFollowTheEditor() {
        JMDCEditor editor = new JMDCEditor();
        JToolBar editing = new JToolBar();
        JToolBar layout = new JToolBar();
        layout.add(Box.createHorizontalGlue());
        DocumentToolBar.install(editing, layout, editor.getActionMap(), editor);
        JToggleButton first = (JToggleButton) editing.getComponent(0);
        // The line numbers come right after the transliteration.
        JToggleButton lineNumbers = (JToggleButton) editing.getComponent(5);
        assertEquals(InputMode.HIEROGLYPHS, editor.getWorkflow().typing().getMode());
        assertTrue(first.isSelected());
        editor.getWorkflow().typing().setMode(InputMode.LATIN);
        assertFalse(first.isSelected());
        assertTrue(((JToggleButton) editing.getComponent(1)).isSelected());
        editor.getWorkflow().typing().setMode(InputMode.LINE_NUMBER);
        assertTrue(lineNumbers.isSelected());
        assertFalse(((JToggleButton) editing.getComponent(1)).isSelected());
    }

    @Test
    void theSecondPartGoesUnderTheFirstInANarrowWindow() {
        JPanel panel = new JPanel(new FoldingToolBarLayout());
        JButton first = new JButton("first part");
        JButton second = new JButton("second part");
        panel.add(first);
        panel.add(second);
        int oneRow = first.getPreferredSize().width + second.getPreferredSize().width + 8;
        int rowHeight = Math.max(first.getPreferredSize().height, second.getPreferredSize().height);

        panel.setSize(oneRow + 100, 100);
        panel.doLayout();
        assertEquals(first.getY(), second.getY());
        assertTrue(second.getX() > first.getX());
        assertEquals(panel.getWidth(), second.getX() + second.getWidth(), "the last part takes the rest");
        assertEquals(rowHeight, panel.getPreferredSize().height);

        panel.setSize(oneRow - 1, 100);
        panel.doLayout();
        assertEquals(0, second.getX());
        assertEquals(first.getY() + first.getHeight(), second.getY());
        assertEquals(first.getPreferredSize().height + second.getPreferredSize().height,
                panel.getPreferredSize().height);
    }
}
