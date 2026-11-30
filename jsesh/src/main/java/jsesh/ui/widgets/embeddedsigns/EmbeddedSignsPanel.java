/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.widgets.embeddedsigns;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.function.Consumer;

import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

import org.qenherkhopeshef.observable.ObservableEventListener;

import jsesh.document.embeddedsigns.EmbeddedSign;
import jsesh.document.embeddedsigns.EmbeddedSignList;
import jsesh.document.embeddedsigns.EmbeddedSignListChangedEvent;
import jsesh.model.HieroglyphicText;
import jsesh.render.draw.MDCIconFactory;
import jsesh.resources.JSeshMessages;

/// The list of the signs embedded in a document, with buttons to add, insert,
/// edit, remove and export them.
///
/// It's the content of [EmbeddedSignsDialog], and can be placed in a larger
/// window (a tab of a "document resources" window, for instance). The list
/// follows the changes of the signs while the panel is displayed.
///
/// The panel must be shown in a modal window, so that it always shows the
/// signs of the document it was built for.
public final class EmbeddedSignsPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    private final EmbeddedSignList signs;
    private final HieroglyphicText text;
    private final Consumer<String> inserter;
    private final MDCIconFactory icons;
    private File directory;

    private final DefaultListModel<EmbeddedSign> model = new DefaultListModel<>();
    private final JList<EmbeddedSign> list = new JList<>(model);
    private final JButton addButton = new JButton(JSeshMessages.getString("embeddedSigns.button.add"));
    private final JButton insertButton = new JButton(JSeshMessages.getString("embeddedSigns.button.insert"));
    private final JButton editButton = new JButton(JSeshMessages.getString("embeddedSigns.button.edit"));
    private final JButton removeButton = new JButton(JSeshMessages.getString("embeddedSigns.button.remove"));
    private final JButton exportButton = new JButton(JSeshMessages.getString("embeddedSigns.button.export"));
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING));

    private final transient ObservableEventListener<EmbeddedSignListChangedEvent> listener = e -> SwingUtilities
            .invokeLater(this::reload);

    /// @param signs     the signs of the document.
    /// @param text      the text of the document, to count the uses of a
    ///                  sign before removing it.
    /// @param inserter  inserts a sign code in the text. It's up to the caller
    ///                  to close the window first, if needed.
    /// @param directory the directory file dialogs start from, or `null`.
    /// @param icons     the factory for the icons of the signs. It must draw
    ///                  with shapes which include the embedded signs.
    public EmbeddedSignsPanel(EmbeddedSignList signs, HieroglyphicText text, Consumer<String> inserter,
            File directory, MDCIconFactory icons) {
        super(new BorderLayout(4, 4));
        this.signs = signs;
        this.text = text;
        this.inserter = inserter;
        this.icons = icons;
        this.directory = directory;
        buildContent();
        reload();
    }

    /// The directory last used by the file dialogs.
    public File getDirectory() {
        return directory;
    }

    /// The "Insert" button, which can be made the default button of the window.
    public JButton getInsertButton() {
        return insertButton;
    }

    /// Adds a button after the others (e.g. "Close" in [EmbeddedSignsDialog]).
    ///
    /// @param button the button.
    public void addButton(JButton button) {
        buttons.add(button);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        reload();
        signs.addListener(listener);
    }

    @Override
    public void removeNotify() {
        signs.removeListener(listener);
        super.removeNotify();
    }

    private void buildContent() {
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setVisibleRowCount(8);
        list.setCellRenderer(new SignRenderer());
        list.addListSelectionListener(e -> updateButtons());
        list.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && list.getSelectedValue() != null) {
                    insert();
                }
            }
        });

        addButton.addActionListener(e -> add());
        insertButton.addActionListener(e -> insert());
        editButton.addActionListener(e -> edit());
        removeButton.addActionListener(e -> remove());
        exportButton.addActionListener(e -> export());

        buttons.add(addButton);
        buttons.add(insertButton);
        buttons.add(editButton);
        buttons.add(removeButton);
        buttons.add(exportButton);

        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(460, 300));
        add(scroll, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    private void reload() {
        String selected = list.getSelectedValue() == null ? null : list.getSelectedValue().code();
        model.clear();
        for (EmbeddedSign s : signs.asList()) {
            model.addElement(s);
            if (s.code().equals(selected)) {
                list.setSelectedIndex(model.size() - 1);
            }
        }
        if (list.getSelectedIndex() < 0 && !model.isEmpty()) {
            list.setSelectedIndex(0);
        }
        updateButtons();
    }

    private void updateButtons() {
        boolean hasSelection = list.getSelectedValue() != null;
        insertButton.setEnabled(hasSelection);
        editButton.setEnabled(hasSelection);
        removeButton.setEnabled(hasSelection);
        exportButton.setEnabled(!signs.isEmpty());
    }

    /// The window of the panel, as parent of the dialogs it opens.
    private Component owner() {
        Component window = SwingUtilities.getWindowAncestor(this);
        return window == null ? this : window;
    }

    private void add() {
        EmbeddedSignOperations.addFromSvgFile(owner(), signs, directory).ifPresent(s -> {
            reload();
            list.setSelectedValue(s, true);
        });
    }

    private void insert() {
        EmbeddedSign s = list.getSelectedValue();
        if (s != null) {
            inserter.accept(s.code());
        }
    }

    private void edit() {
        EmbeddedSign s = list.getSelectedValue();
        if (s != null) {
            EmbeddedSignOperations.editProperties(owner(), signs, s.code());
            reload();
        }
    }

    private void remove() {
        EmbeddedSign s = list.getSelectedValue();
        if (s != null) {
            EmbeddedSignOperations.remove(owner(), signs, text, s.code());
            reload();
        }
    }

    private void export() {
        EmbeddedSignOperations.exportSvgFiles(owner(), signs, directory).ifPresent(f -> directory = f);
    }

    /// One line per sign: its picture, code, "variant of" code and description.
    private final class SignRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> l, Object value, int index, boolean isSelected,
                boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(l, value, index, isSelected, cellHasFocus);
            EmbeddedSign s = (EmbeddedSign) value;
            StringBuilder b = new StringBuilder("<html><b>").append(s.code()).append("</b>");
            if (s.hasVariantOf()) {
                b.append(" — ").append(JSeshMessages.format("embeddedSigns.variantOf.short", escape(s.variantOf())));
            }
            if (!s.description().isEmpty()) {
                b.append("<br>").append(escape(s.description()));
            }
            label.setText(b.append("</html>").toString());
            label.setIcon(icons.buildGlyphImage(s.code()));
            label.setIconTextGap(12);
            return label;
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }
}
