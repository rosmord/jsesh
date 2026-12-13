package jsesh.ui.glossary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import javax.swing.event.TableModelEvent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jsesh.glossary.BadGlossaryEntryException;

class GlossaryTableModelTest {

    private UnsavedGlossaryManager manager;
    private GlossaryTableModel model;
    private final List<TableModelEvent> events = new ArrayList<>();

    @BeforeEach
    void setUp() {
        manager = new UnsavedGlossaryManager();
        model = new GlossaryTableModel(manager);
        model.addTableModelListener(events::add);
    }

    @Test
    void emptyGlossary() {
        assertEquals(0, model.getRowCount());
        assertEquals(3, model.getColumnCount());
        assertNull(model.getValueAt(0, 0));
    }

    @Test
    void entriesAreShownSortedByKey() {
        model.addEntry("nfr", "F35");
        model.addEntry("anx", "S34");

        assertEquals(2, model.getRowCount());
        assertEquals("anx", model.getValueAt(0, 0));
        assertEquals("S34", model.getValueAt(0, 1));
        assertEquals("", model.getValueAt(0, 2));
        assertEquals("nfr", model.getValueAt(1, 0));
    }

    @Test
    void valuesOutsideTheTableAreNull() {
        model.addEntry("nfr", "F35");

        assertNull(model.getValueAt(-1, 0));
        assertNull(model.getValueAt(1, 0));
        assertNull(model.getValueAt(0, 3));
    }

    @Test
    void onlyTheRemoveColumnIsEditable() {
        assertFalse(model.isCellEditable(0, 0));
        assertFalse(model.isCellEditable(0, 1));
        assertTrue(model.isCellEditable(0, 2));
    }

    @Test
    void addingSavesAndSignalsAStructureChange() {
        model.addEntry("nfr", "F35");

        assertEquals(1, manager.saveCount());
        assertEquals(1, events.size());
        assertEquals(TableModelEvent.HEADER_ROW, events.get(0).getFirstRow());
    }

    @Test
    void addingTheSameEntryTwiceKeepsOne() {
        model.addEntry("nfr", "F35");
        model.addEntry("nfr", "F35");

        assertEquals(1, model.getRowCount());
    }

    @Test
    void oneKeyMayHaveSeveralTexts() {
        model.addEntry("nfr", "F35");
        model.addEntry("nfr", "F35-I9-D21");

        assertEquals(2, model.getRowCount());
    }

    @Test
    void incorrectKeyIsRejectedAndNothingIsSaved() {
        assertThrows(BadGlossaryEntryException.class, () -> model.addEntry("two words", "F35"));

        assertEquals(0, model.getRowCount());
        assertEquals(0, manager.saveCount());
    }

    @Test
    void deleteRemovesTheRowSavesAndSignalsIt() {
        model.addEntry("anx", "S34");
        model.addEntry("nfr", "F35");
        events.clear();

        model.delete(0);

        assertEquals(1, model.getRowCount());
        assertEquals("nfr", model.getValueAt(0, 0));
        assertEquals(3, manager.saveCount());
        assertEquals(1, events.size());
        assertEquals(TableModelEvent.DELETE, events.get(0).getType());
        assertEquals(0, events.get(0).getFirstRow());
    }

    @Test
    void deleteOutsideTheTableDoesNothing() {
        model.addEntry("nfr", "F35");
        events.clear();

        model.delete(-1);
        model.delete(1);

        assertEquals(1, model.getRowCount());
        assertEquals(1, manager.saveCount());
        assertTrue(events.isEmpty());
    }
}
