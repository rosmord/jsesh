/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.appli.dialogs;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.Window;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowEvent;
import java.awt.event.WindowFocusListener;
import java.lang.System.Logger.Level;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import jsesh.jseshtexts.JSeshTextLibrary;
import jsesh.resources.JSeshMessages;

/// Browser for the JSesh text library: a search field above an alphabetical list of titles.
///
/// Double-click or Enter opens the selected text; Up/Down in the search field move the selection.
///
/// The keys, the filtering (with its duration), the selection and the focus
/// changes are logged at `TRACE` (`FINER`): set `jsesh.appli.dialogs.level = FINER`
/// in the logging configuration to follow them.
public class TextLibraryFrame extends JFrame {

    private static final System.Logger LOGGER = System.getLogger(TextLibraryFrame.class.getName());

    private final List<JSeshTextLibrary.Entry> allEntries;
    private final Consumer<JSeshTextLibrary.Entry> opener;
    /// The texts which match the search; its model is replaced at each search.
    private final JList<JSeshTextLibrary.Entry> list = new JList<>();
    private final JTextField searchField = new JTextField();

    /// Depth of the nested calls of [#applyFilter(String)]; more than 1 means
    /// that filtering has triggered itself.
    private int filterDepth;
    private boolean reentranceReported;
    /// Number of list selection events received during the current filtering.
    private int selectionEventsDuringFilter;

    public TextLibraryFrame(List<JSeshTextLibrary.Entry> entries, Consumer<JSeshTextLibrary.Entry> opener) {
        super(JSeshMessages.getString("file.textLibrary.title"));
        this.allEntries = entries;
        this.opener = opener;
        setDefaultCloseOperation(HIDE_ON_CLOSE);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public java.awt.Component getListCellRendererComponent(JList<?> l, Object value, int index,
                    boolean selected, boolean focus) {
                String text = value instanceof JSeshTextLibrary.Entry e ? e.title() : String.valueOf(value);
                return super.getListCellRendererComponent(l, text, index, selected, focus);
            }
        });
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    LOGGER.log(Level.TRACE, "List: double-click");
                    openSelected();
                }
            }
        });
        list.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                traceKey("List", e);
                if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                    openSelected();
                }
            }
        });
        list.addListSelectionListener(e -> {
            if (filterDepth > 0) {
                // Filtering resets the selection; those events are only counted.
                selectionEventsDuringFilter++;
            } else {
                LOGGER.log(Level.TRACE, () -> "List: selection " + list.getSelectedIndex()
                        + (e.getValueIsAdjusting() ? " (adjusting)" : ""));
            }
        });

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter("insertion");
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter("removal");
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter("change");
            }
        });
        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                traceKey("Search field", e);
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_ENTER -> openSelected();
                    case KeyEvent.VK_DOWN -> moveSelection(1);
                    case KeyEvent.VK_UP -> moveSelection(-1);
                    default -> {
                    }
                }
            }
        });

        FocusListener focusTracer = new FocusListener() {
            @Override
            public void focusGained(FocusEvent e) {
                LOGGER.log(Level.TRACE, () -> describe(e.getComponent()) + " gained the focus, from "
                        + describe(e.getOppositeComponent()) + (e.isTemporary() ? " (temporary)" : ""));
            }

            @Override
            public void focusLost(FocusEvent e) {
                LOGGER.log(Level.TRACE, () -> describe(e.getComponent()) + " lost the focus, to "
                        + describe(e.getOppositeComponent()) + (e.isTemporary() ? " (temporary)" : ""));
            }
        };
        searchField.addFocusListener(focusTracer);
        list.addFocusListener(focusTracer);
        addWindowFocusListener(new WindowFocusListener() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                LOGGER.log(Level.TRACE, () -> "Window gained the focus, from "
                        + describe(e.getOppositeWindow()));
            }

            @Override
            public void windowLostFocus(WindowEvent e) {
                LOGGER.log(Level.TRACE, () -> "Window lost the focus, to "
                        + describe(e.getOppositeWindow()));
            }
        });

        JPanel top = new JPanel(new BorderLayout(6, 0));
        top.setBorder(BorderFactory.createEmptyBorder(8, 8, 4, 8));
        top.add(new JLabel(JSeshMessages.getString("file.textLibrary.search")), BorderLayout.WEST);
        top.add(searchField, BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder(4, 8, 8, 8));

        setLayout(new BorderLayout());
        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        setPreferredSize(new Dimension(520, 520));
        applyFilter("creation");
        pack();
        setLocationByPlatform(true);
        LOGGER.log(Level.DEBUG, () -> "Text library browser created, " + allEntries.size() + " texts");
    }

    public void focusSearchField() {
        LOGGER.log(Level.TRACE, "Focus requested for the search field");
        searchField.requestFocusInWindow();
        searchField.selectAll();
    }

    /// Keeps the texts whose title or file name contain the search text.
    ///
    /// The matching texts are put in a new model, which replaces the old one
    /// in a single change. Emptying and refilling the list's model would send
    /// a data event and a selection event per text, at each keystroke.
    ///
    /// @param cause what triggered the filtering, for the log.
    private void applyFilter(String cause) {
        filterDepth++;
        try {
            if (filterDepth > 1 && !reentranceReported) {
                reentranceReported = true;
                LOGGER.log(Level.WARNING, "Text library: filtering (" + cause
                        + ") called while already filtering, depth " + filterDepth,
                        new Throwable("Re-entrant call"));
            }
            long start = System.nanoTime();
            if (filterDepth == 1) {
                selectionEventsDuringFilter = 0;
            }
            String query = SearchText.normalize(searchField.getText());
            // No listener yet: filling it sends no event.
            DefaultListModel<JSeshTextLibrary.Entry> matches = new DefaultListModel<>();
            for (JSeshTextLibrary.Entry entry : allEntries) {
                if (query.isEmpty() || SearchText.normalize(entry.title()).contains(query)
                        || SearchText.normalize(fileName(entry)).contains(query)) {
                    matches.addElement(entry);
                }
            }
            list.setModel(matches);
            if (!matches.isEmpty()) {
                list.setSelectedIndex(0);
                list.ensureIndexIsVisible(0);
            }
            long micros = (System.nanoTime() - start) / 1000;
            int selectionEvents = selectionEventsDuringFilter;
            LOGGER.log(Level.TRACE, () -> "Filter \"" + query + "\" (" + cause + "): "
                    + matches.getSize() + "/" + allEntries.size() + " texts, "
                    + selectionEvents + " selection events, " + micros + " µs");
        } finally {
            filterDepth--;
        }
    }

    /// The file name of a text, without its folders: they are the same for all the
    /// texts (`jsesh-texts/`), so searching them would match every text.
    private static String fileName(JSeshTextLibrary.Entry entry) {
        String path = entry.path();
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private void moveSelection(int delta) {
        int size = list.getModel().getSize();
        if (size == 0) {
            return;
        }
        int index = Math.max(0, Math.min(size - 1, list.getSelectedIndex() + delta));
        list.setSelectedIndex(index);
        list.ensureIndexIsVisible(index);
    }

    private void openSelected() {
        JSeshTextLibrary.Entry entry = list.getSelectedValue();
        if (entry != null) {
            LOGGER.log(Level.DEBUG, () -> "Opening library text " + entry.path());
            opener.accept(entry);
        } else {
            LOGGER.log(Level.TRACE, "Nothing selected, nothing to open");
        }
    }

    private static void traceKey(String where, KeyEvent e) {
        LOGGER.log(Level.TRACE, () -> {
            String modifiers = KeyEvent.getModifiersExText(e.getModifiersEx());
            return where + ": key pressed " + (modifiers.isEmpty() ? "" : modifiers + "+")
                    + KeyEvent.getKeyText(e.getKeyCode())
                    + (e.isConsumed() ? " (consumed)" : "");
        });
    }

    /// @return a short description of a component or window, for the log.
    private static String describe(Component c) {
        if (c == null) {
            return "none";
        }
        String title = c instanceof Frame f ? f.getTitle() : c instanceof Dialog d ? d.getTitle() : null;
        String name = c.getClass().getSimpleName().isEmpty() ? c.getClass().getName() : c.getClass().getSimpleName();
        if (title != null) {
            return name + " \"" + title + "\"";
        }
        Window window = c instanceof Window w ? w : SwingUtilities.getWindowAncestor(c);
        return window == null || window == c ? name : name + " in " + describe(window);
    }
}
