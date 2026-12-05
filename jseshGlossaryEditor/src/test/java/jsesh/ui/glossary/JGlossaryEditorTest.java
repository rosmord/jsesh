package jsesh.ui.glossary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import javax.swing.JButton;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.TableColumn;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.qenherkhopeshef.observable.ObservableEventListener;

import jsesh.defaults.HieroglyphResources;
import jsesh.defaults.HieroglyphResourcesBuilder;
import jsesh.glyphs.fonts.HieroglyphShapeRepository;
import jsesh.glyphs.fonts.HieroglyphShapeRepositoryChangedEvent;
import jsesh.glyphs.shape.ShapeChar;
import jsesh.render.draw.MDCIconFactory;
import jsesh.render.style.JSeshStyle;
import jsesh.signcodes.CanonicalCode;
import jsesh.ui.editor.JMDCField;
import jsesh.ui.editor.JSeshStyleReference;
import jsesh.ui.widgets.renderers.MdCTableCellRenderer;

/// Headless tests of the editor: the widgets are driven through the component
/// tree, as the user would.
class JGlossaryEditorTest {

    private static HieroglyphResources embedded;

    private UnsavedGlossaryManager manager;
    private ListeningRepository repository;
    private JGlossaryEditor editor;

    @BeforeAll
    static void loadResources() {
        embedded = HieroglyphResourcesBuilder.buildEmbedded();
    }

    @BeforeEach
    void setUp() {
        manager = new UnsavedGlossaryManager();
        repository = new ListeningRepository(embedded.hieroglyphShapeRepository());
        HieroglyphResources resources = new HieroglyphResources(repository,
                embedded.database(), embedded.possibilityRepository());
        editor = new JGlossaryEditor(manager, JSeshStyle.DEFAULT, resources);
    }

    @Test
    void addButtonAddsTheEntryAndClearsTheFields() {
        mdcField().setMDCText("F35");
        codeField().setText("nfr");

        addButton().doClick();

        assertEquals(1, table().getRowCount());
        assertEquals("nfr", table().getValueAt(0, 0));
        assertEquals("F35", table().getValueAt(0, 1));
        assertEquals("", codeField().getText());
        assertEquals("", mdcField().getMDCText());
        assertEquals(1, manager.saveCount());
    }

    @Test
    void charactersWhichAreNotLettersOrDigitsAreRemovedFromTheKey() {
        mdcField().setMDCText("F35");
        codeField().setText(" n-f.r 2 ");

        editor.addEntry();

        assertEquals("nfr2", table().getValueAt(0, 0));
    }

    @Test
    void nothingIsAddedWithoutAKey() {
        mdcField().setMDCText("F35");
        codeField().setText("- .");

        editor.addEntry();

        assertEquals(0, table().getRowCount());
        assertEquals(0, manager.saveCount());
        assertEquals("F35", mdcField().getMDCText());
    }

    @Test
    void nothingIsAddedWithoutAText() {
        codeField().setText("nfr");

        editor.addEntry();

        assertEquals(0, table().getRowCount());
        assertEquals(0, manager.saveCount());
        assertEquals("nfr", codeField().getText());
    }

    @Test
    void prepareToAddFillsTheHieroglyphicField() {
        editor.prepareToAdd("S34");

        assertEquals("S34", mdcField().getMDCText());
        assertEquals(0, table().getRowCount());
    }

    @Test
    void theHieroglyphicFieldHasAUsableWidth() {
        assertEquals(100, mdcField().getPreferredSize().width);
    }

    @Test
    void theAddButtonIsTheDefaultFocusComponent() {
        assertSame(addButton(), editor.getFocusTraversalPolicy().getDefaultComponent(editor));
    }

    /// Adding an entry resets the table columns, which must be set up again.
    @Test
    void columnsKeepTheirSetUpAfterAnAddition() {
        add("nfr", "F35");

        assertEquals(MdCTableCellRenderer.class,
                table().getColumnModel().getColumn(1).getCellRenderer().getClass());
        TableColumn removeColumn = table().getColumnModel().getColumn(2);
        assertEquals(JRemoveButtonCell.class, removeColumn.getCellRenderer().getClass());
        assertEquals(JRemoveButtonCell.class, removeColumn.getCellEditor().getClass());
        assertEquals(removeColumn.getMinWidth(), removeColumn.getMaxWidth());
    }

    @Test
    void removeButtonDeletesItsOwnRow() {
        add("anx", "S34");
        add("nfr", "F35");
        add("sn", "T22");

        table().editCellAt(1, 2);
        JButton remove = (JButton) table().getEditorComponent();
        assertNotNull(remove);
        remove.doClick();

        assertEquals(2, table().getRowCount());
        assertEquals("anx", table().getValueAt(0, 0));
        assertEquals("sn", table().getValueAt(1, 0));
        assertFalse(table().isEditing());
        assertEquals(4, manager.saveCount());
    }

    @Test
    void theEditorListensToTheFontsOnlyWhileDisplayed() {
        assertTrue(repository.listeners.isEmpty());

        // The editor and its hieroglyphic field both listen.
        editor.addNotify();
        assertFalse(repository.listeners.isEmpty());

        editor.removeNotify();
        assertTrue(repository.listeners.isEmpty());
    }

    @Test
    void aChangeInTheFontsClearsTheIconsAndRedrawsTheTable() throws Exception {
        int[] cleared = { 0 };
        MDCIconFactory factory = new MDCIconFactory(repository) {
            @Override
            public void clearCache() {
                cleared[0]++;
                super.clearCache();
            }
        };
        editor = new JGlossaryEditor(manager,
                new JSeshStyleReference(JSeshStyle.DEFAULT),
                new HieroglyphResources(repository, embedded.database(),
                        embedded.possibilityRepository()),
                factory);
        int[] redrawn = { 0 };
        table().getModel().addTableModelListener(e -> redrawn[0]++);
        editor.addNotify();

        repository.fireChange();
        // The editor reacts later, on the event dispatch thread.
        SwingUtilities.invokeAndWait(() -> {
        });

        assertEquals(1, cleared[0]);
        assertEquals(1, redrawn[0]);
        editor.removeNotify();
    }

    private void add(String key, String mdc) {
        mdcField().setMDCText(mdc);
        codeField().setText(key);
        editor.addEntry();
    }

    private JTextField codeField() {
        return find(JTextField.class);
    }

    private JMDCField mdcField() {
        return find(JMDCField.class);
    }

    private JTable table() {
        return find(JTable.class);
    }

    private JButton addButton() {
        return find(JButton.class);
    }

    private <T extends Component> T find(Class<T> type) {
        return descendants(editor).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    private static Stream<Component> descendants(Container container) {
        return Stream.of(container.getComponents()).flatMap(c -> c instanceof Container child
                ? Stream.concat(Stream.of(c), descendants(child))
                : Stream.of(c));
    }

    /// The embedded shapes, plus a record of the registered listeners.
    private static class ListeningRepository implements HieroglyphShapeRepository {
        private final HieroglyphShapeRepository delegate;
        final List<ObservableEventListener<HieroglyphShapeRepositoryChangedEvent>> listeners = new ArrayList<>();

        ListeningRepository(HieroglyphShapeRepository delegate) {
            this.delegate = delegate;
        }

        @Override
        public ShapeChar get(CanonicalCode code) {
            return delegate.get(code);
        }

        @Override
        public ShapeChar getSmallBody(CanonicalCode code) {
            return delegate.getSmallBody(code);
        }

        @Override
        public boolean hasNewSigns() {
            return delegate.hasNewSigns();
        }

        @Override
        public Set<String> getCodes() {
            return delegate.getCodes();
        }

        @Override
        public void addListener(ObservableEventListener<HieroglyphShapeRepositoryChangedEvent> listener) {
            listeners.add(listener);
        }

        @Override
        public void removeListener(ObservableEventListener<HieroglyphShapeRepositoryChangedEvent> listener) {
            listeners.remove(listener);
        }

        void fireChange() {
            listeners.forEach(l -> l.eventOccurred(new HieroglyphShapeRepositoryChangedEvent()));
        }
    }
}
