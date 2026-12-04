/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.jhotdraw.commands;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import jsesh.resources.JSeshMessages;

/// The *Edit ▸ Find Command…* window: a field, and the list of the commands
/// which match what is typed ([CommandMatcher]).
///
/// Up and Down move in the list, Enter (or a double-click) runs the selected
/// command, Escape closes the window. The window closes before the command
/// runs, so that the command works on the document, not on this window.
public final class FindCommandDialog {

    /// What was typed the last time, offered (selected) the next time.
    private static String lastQuery = "";

    private final List<Command> commands;
    private final Object source;
    private final JDialog dialog;
    private final JTextField field = new JTextField(30);
    private final DefaultListModel<CommandMatcher.Match> model = new DefaultListModel<>();
    private final JList<CommandMatcher.Match> list = new JList<>(model);
    private final JLabel status = new JLabel(" ");

    /// @param owner    the document window.
    /// @param commands the commands of this window.
    /// @param source   the source of the events sent to the commands which
    ///                 aren't menu items.
    public FindCommandDialog(Window owner, List<Command> commands, Object source) {
        this.commands = commands;
        this.source = source;
        dialog = new JDialog(owner, JSeshMessages.getString("findCommand.title"),
                java.awt.Dialog.ModalityType.APPLICATION_MODAL);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new MatchRenderer());
        // All the cells have two lines: with a fixed size, the list only
        // renders the visible ones (rendering HTML is slow).
        if (!commands.isEmpty()) {
            list.setPrototypeCellValue(new CommandMatcher.Match(commands.get(0), 0, null));
            list.setFixedCellWidth(560);
        }
        list.setFocusable(false);
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    runSelected();
                }
            }
        });

        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refresh();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refresh();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refresh();
            }
        });
        bind(field, KeyEvent.VK_DOWN, () -> move(1));
        bind(field, KeyEvent.VK_UP, () -> move(-1));
        bind(field, KeyEvent.VK_PAGE_DOWN, () -> move(10));
        bind(field, KeyEvent.VK_PAGE_UP, () -> move(-10));
        bind(field, KeyEvent.VK_ENTER, this::runSelected);
        dialog.getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "close");
        dialog.getRootPane().getActionMap().put("close", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                close();
            }
        });

        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.add(new JLabel(JSeshMessages.getString("findCommand.prompt")), BorderLayout.NORTH);
        top.add(field, BorderLayout.CENTER);
        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(600, 400));
        status.setForeground(UIManager.getColor("Label.disabledForeground"));

        JPanel content = new JPanel(new BorderLayout(0, 6));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(top, BorderLayout.NORTH);
        content.add(scroll, BorderLayout.CENTER);
        content.add(status, BorderLayout.SOUTH);
        dialog.setContentPane(content);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);

        field.setText(lastQuery);
        field.selectAll();
        refresh();
    }

    /// Shows the window (modal). Returns when it is closed.
    public void show() {
        dialog.setVisible(true);
    }

    private static void bind(JComponent c, int key, Runnable r) {
        String name = "findCommand." + key;
        c.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(key, 0), name);
        c.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                r.run();
            }
        });
    }

    private void refresh() {
        model.clear();
        List<CommandMatcher.Match> matches = CommandMatcher.match(commands, field.getText());
        // All at once: with one addElement per match, the list recomputes the
        // size of all its (HTML) cells each time, which is quadratic.
        model.addAll(matches);
        int first = 0;
        while (first < matches.size() && !matches.get(first).command().isEnabled()) {
            first++;
        }
        if (!matches.isEmpty()) {
            list.setSelectedIndex(first < matches.size() ? first : 0);
            list.ensureIndexIsVisible(list.getSelectedIndex());
        }
        status.setText(matches.isEmpty() ? JSeshMessages.getString("findCommand.nothing") : " ");
    }

    private void move(int delta) {
        if (model.isEmpty()) {
            return;
        }
        int i = Math.max(0, Math.min(model.size() - 1, list.getSelectedIndex() + delta));
        list.setSelectedIndex(i);
        list.ensureIndexIsVisible(i);
    }

    private void runSelected() {
        CommandMatcher.Match m = list.getSelectedValue();
        if (m == null) {
            return;
        }
        if (!m.command().isEnabled()) {
            Toolkit.getDefaultToolkit().beep();
            status.setText(JSeshMessages.getString("findCommand.disabled"));
            return;
        }
        lastQuery = field.getText();
        close();
        SwingUtilities.invokeLater(() -> m.command().run(source));
    }

    private void close() {
        lastQuery = field.getText();
        dialog.dispose();
    }

    /// The text of a shortcut, as the menus show it ("⇧⌘K", "Ctrl+Shift+K").
    public static String shortcutText(KeyStroke k) {
        if (k == null) {
            return "";
        }
        String modifiers = InputEvent.getModifiersExText(k.getModifiers());
        String key = KeyEvent.getKeyText(k.getKeyCode());
        if (modifiers.isEmpty()) {
            return key;
        }
        boolean mac = System.getProperty("os.name", "").toLowerCase().startsWith("mac");
        return mac ? modifiers.replace("+", "") + key : modifiers + "+" + key;
    }

    /// Two lines: the label (and the shortcut, on the right), then where the
    /// command is, and where it was if this is why it was found.
    private static final class MatchRenderer extends JPanel implements ListCellRenderer<CommandMatcher.Match> {
        private final JLabel text = new JLabel();
        private final JLabel shortcut = new JLabel();

        MatchRenderer() {
            super(new BorderLayout(12, 0));
            setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
            add(text, BorderLayout.CENTER);
            add(shortcut, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends CommandMatcher.Match> list,
                CommandMatcher.Match value, int index, boolean isSelected, boolean cellHasFocus) {
            Command c = value.command();
            Color fg = isSelected ? list.getSelectionForeground() : list.getForeground();
            if (!c.isEnabled()) {
                Color disabled = UIManager.getColor("Label.disabledForeground");
                if (disabled != null && !isSelected) {
                    fg = disabled;
                }
            }
            setBackground(isSelected ? list.getSelectionBackground() : list.getBackground());
            setOpaque(true);
            StringBuilder html = new StringBuilder("<html><b>").append(escape(c.label())).append("</b><br><small>")
                    .append(escape(c.location()));
            if (value.formerPath() != null) {
                html.append(" &nbsp;—&nbsp; <i>")
                        .append(escape(JSeshMessages.format("findCommand.formerly", value.formerPath())))
                        .append("</i>");
            }
            html.append("</small></html>");
            text.setText(html.toString());
            text.setForeground(fg);
            shortcut.setText(shortcutText(c.accelerator()));
            shortcut.setForeground(fg);
            return this;
        }

        private static String escape(String s) {
            return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }
}
