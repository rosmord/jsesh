package jsesh.jhotdraw.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.ActionEvent;
import java.util.List;
import java.util.Optional;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.JMenu;
import javax.swing.JMenuBar;

import org.junit.jupiter.api.Test;

import jsesh.jhotdraw.actions.edit.NumberSignsAction;
import jsesh.jhotdraw.actions.file.DocumentResourcesAction;
import jsesh.jhotdraw.actions.file.DocumentSettingsAction;
import jsesh.ui.editor.ActionsID;
import jsesh.ui.editor.actions.sign.EditorSignSizeAction;

class CommandsTest {

    private static final class Counting extends AbstractAction {
        int runs;

        Counting(String name) {
            super(name);
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            runs++;
        }
    }

    private static final String SIZE_A = EditorSignSizeAction.actionNames[0];
    private static final String SIZE_B = EditorSignSizeAction.actionNames[1];

    private final ActionMap map = new ActionMap();

    private Counting action(String id, String name) {
        Counting a = new Counting(name);
        map.put(id, a);
        return a;
    }

    /// File (Document Settings…, Document Resources…), Format ▸ Size (two
    /// sizes), Group (Group Horizontally).
    private JMenuBar menuBar() {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("File");
        file.add(action(DocumentSettingsAction.ID, "Document Settings…"));
        file.add(action(DocumentResourcesAction.ID, "Document Resources…"));
        bar.add(file);
        JMenu format = new JMenu("Format");
        JMenu size = new JMenu("Size");
        size.add(action(SIZE_A, "50%"));
        size.add(action(SIZE_B, "100%"));
        format.add(size);
        bar.add(format);
        JMenu group = new JMenu("Group");
        group.add(action(ActionsID.GROUP_HORIZONTAL, "Group Horizontally"));
        bar.add(group);
        return bar;
    }

    /// The menu bar is built first: it fills the action map.
    private CommandCollector collector() {
        JMenuBar bar = menuBar();
        return new CommandCollector(CommandCollector.idsOf(map)).addMenuBar(bar);
    }

    @Test
    void menuItemsGetTheirPathAndId() {
        CommandCollector c = collector();
        Command half = c.find(SIZE_A).orElseThrow();
        assertEquals("Format ▸ Size", half.location());
        assertEquals("Format ▸ Size ▸ 50%", half.fullPath());
        assertTrue(half.isInMenus());
        assertEquals(5, c.commands().size());
    }

    @Test
    void actionsOutOfTheMenusAreUnderTheirDialog() {
        Counting number = action(NumberSignsAction.ID, "Number Signs");
        CommandCollector c = MenuHistory.collect(menuBar(), map);
        Command command = c.find(NumberSignsAction.ID).orElseThrow();
        assertFalse(command.isInMenus());
        assertEquals("File ▸ Document Resources…", command.location());
        command.run(this);
        assertEquals(1, number.runs);
    }

    @Test
    void menuItemsAreRunByAClick() {
        CommandCollector c = collector();
        c.find(ActionsID.GROUP_HORIZONTAL).orElseThrow().run(this);
        assertEquals(1, ((Counting) map.get(ActionsID.GROUP_HORIZONTAL)).runs);
    }

    @Test
    void disabledCommandsDontRun() {
        CommandCollector c = collector();
        Action a = map.get(ActionsID.GROUP_HORIZONTAL);
        a.setEnabled(false);
        c.find(ActionsID.GROUP_HORIZONTAL).orElseThrow().run(this);
        assertEquals(0, ((Counting) a).runs);
    }

    @Test
    void wordsCanBeInAnyOrderAndWithoutAccents() {
        CommandCollector c = collector();
        List<CommandMatcher.Match> m = CommandMatcher.match(c.commands(), "horizontally GROUP");
        assertEquals(ActionsID.GROUP_HORIZONTAL, m.get(0).command().id());
        assertEquals(1, CommandMatcher.match(List.of(c.find(ActionsID.GROUP_HORIZONTAL).get()), "gróup").size());
    }

    @Test
    void labelMatchesComeBeforePathMatches() {
        CommandCollector c = collector();
        // "size" is in the path of the sizes; nothing has it in its label.
        List<CommandMatcher.Match> m = CommandMatcher.match(c.commands(), "size");
        assertEquals(2, m.size());
        assertEquals(1, m.get(0).rank());
        // "document" is in two labels.
        assertEquals(0, CommandMatcher.match(c.commands(), "document").get(0).rank());
    }

    @Test
    void formerPathsFindTheNewPlaces() {
        CommandCollector c = MenuHistory.collect(menuBar(), map);
        // The former "Sign ▸ Size" menu: "sign size" finds the sizes, which
        // don't have "sign" anywhere in their current label or path.
        String sign = MenuHistory.moves().stream().filter(mv -> mv.key().equals("signSize")).findFirst()
                .orElseThrow().formerPath();
        String firstWord = sign.split(" ")[0];
        List<CommandMatcher.Match> m = CommandMatcher.match(c.commands(), firstWord + " 50");
        assertEquals(SIZE_A, m.get(0).command().id());
        assertEquals(2, m.get(0).rank());
        assertEquals(sign, m.get(0).formerPath());
    }

    @Test
    void movesIntoADialogGiveTheDialogAndTab() {
        CommandCollector c = MenuHistory.collect(menuBar(), map);
        MenuHistory.Move pagination = MenuHistory.moves().stream().filter(mv -> mv.key().equals("pagination"))
                .findFirst().orElseThrow();
        Optional<String> place = MenuHistory.currentPlace(pagination, c);
        assertTrue(place.orElseThrow().startsWith("File ▸ Document Settings… ▸ "));
        // And Find Command finds Document Settings by the former path.
        assertTrue(c.find(DocumentSettingsAction.ID).orElseThrow().formerPaths().contains(pagination.formerPath()));
    }

    @Test
    void perItemLinesNameEachCommand() {
        List<MenuHistory.Line> lines = MenuHistory.lines(MenuHistory.collect(menuBar(), map));
        MenuHistory.Line group = lines.stream().filter(l -> l.now() != null && l.now().equals("Group ▸ Group Horizontally"))
                .findFirst().orElseThrow();
        assertTrue(group.formerPath().endsWith(" ▸ Group Horizontally"));
        // A group of commands: the menu which holds them.
        assertTrue(lines.stream().anyMatch(l -> "Format ▸ Size".equals(l.now())));
    }

    @Test
    void everyFormerPathHasALabel() {
        for (MenuHistory.Move move : MenuHistory.moves()) {
            assertFalse(move.formerPath().startsWith("!"), "missing label menuHistory." + move.key());
        }
        assertNotNull(MenuChangesPage.html(List.of(new MenuHistory.Line("a < b", null)), "⇧⌘K"));
        assertTrue(MenuChangesPage.html(List.of(new MenuHistory.Line("a < b", null)), "").contains("a &lt; b"));
    }
}
