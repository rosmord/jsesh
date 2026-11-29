package jsesh.jhotdraw.documentview;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.util.Arrays;

import javax.swing.AbstractButton;
import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;

import org.junit.jupiter.api.Test;

import jsesh.ui.editor.InputMode;
import jsesh.ui.editor.JMDCEditor;

/// The toolbar commands, and the tabs of the inspector when the palette is
/// docked.
class ToolBarAndDockTest {

    @Test
    void theToolBarGetsTheCommandsAroundWhatIsThere() {
        JMDCEditor editor = new JMDCEditor();
        JToolBar toolBar = new JToolBar();
        JLabel existing = new JLabel("alignment");
        toolBar.add(existing);
        toolBar.add(Box.createHorizontalGlue());
        DocumentToolBar.install(toolBar, editor.getActionMap(), null, editor);
        Component[] parts = toolBar.getComponents();
        long buttons = Arrays.stream(parts).filter(c -> c instanceof AbstractButton).count();
        assertTrue(buttons >= 9, "input modes and editing commands: " + buttons);
        // What was there stays, after the new commands on the left.
        int alignment = Arrays.asList(parts).indexOf(existing);
        assertTrue(alignment > 5);
        assertTrue(Arrays.stream(parts).noneMatch(c -> c instanceof AbstractButton b && b.isFocusable()),
                "no button takes the focus");
    }

    @Test
    void theInputModeButtonsFollowTheEditor() {
        JMDCEditor editor = new JMDCEditor();
        JToolBar toolBar = new JToolBar();
        toolBar.add(Box.createHorizontalGlue());
        DocumentToolBar.install(toolBar, editor.getActionMap(), null, editor);
        JToggleButton first = (JToggleButton) toolBar.getComponent(0);
        assertEquals(InputMode.HIEROGLYPHS, editor.getWorkflow().getMode());
        assertTrue(first.isSelected());
        editor.getWorkflow().setMode(InputMode.LATIN);
        assertFalse(first.isSelected());
        assertTrue(((JToggleButton) toolBar.getComponent(1)).isSelected());
    }

    @Test
    void dockingAddsTheSignsTab() {
        JPanel inspector = new JPanel();
        InspectorContainer container = new InspectorContainer(inspector);
        assertSame(inspector, container.getComponent(0));
        container.setDocked(true);
        JTabbedPane tabs = (JTabbedPane) container.getComponent(0);
        assertEquals(2, tabs.getTabCount());
        JPanel palette = new JPanel();
        container.holdPalette(palette);
        container.showSigns();
        assertEquals(1, tabs.getSelectedIndex());
        container.releasePalette();
        assertFalse(palette.getParent() != null && palette.getParent().getParent() == tabs);
        container.setDocked(false);
        assertSame(inspector, container.getComponent(0));
    }
}
