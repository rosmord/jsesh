/*
 * Copyright (c) 2026 Serge Rosmorduc/Conservatoire National des Arts et Métiers, Paris, France
 * SPDX-License-Identifier: CECILL-C
 *
 * This file is licensed under the CeCILL-C Free Software License, version 1.1.
 * Full text available at: https://cecill.info/licences/Licence_CeCILL-C_V1-en.html
 */
package jsesh.ui.widgets.pictures;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

import org.qenherkhopeshef.observable.ObservableEventListener;

import jsesh.document.pictures.EmbeddedPicture;
import jsesh.document.pictures.EmbeddedPictureList;
import jsesh.document.pictures.EmbeddedPictureListChangedEvent;
import jsesh.model.HieroglyphicText;
import jsesh.resources.JSeshMessages;

/// The list of the pictures stored in a document, with buttons to add, insert,
/// replace, describe, remove and export them.
///
/// It's the content of [PicturesDialog], and can be placed in a larger window
/// (a tab of a "document resources" window, for instance). The list follows the
/// changes of the pictures while the panel is displayed.
///
/// The panel must be shown in a modal window, so that it always shows the
/// pictures of the document it was built for.
public final class PicturesPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /// The size of the thumbnails, in pixels.
    private static final int THUMBNAIL_SIZE = 64;

    private final EmbeddedPictureList pictures;
    private final HieroglyphicText text;
    private final Consumer<String> inserter;
    private File directory;
    /// The thumbnails, by picture (the record compares the SVG).
    private final Map<EmbeddedPicture, Icon> thumbnails = new HashMap<>();

    private final DefaultListModel<EmbeddedPicture> model = new DefaultListModel<>();
    private final JList<EmbeddedPicture> list = new JList<>(model);
    private final JButton addButton = new JButton(JSeshMessages.getString("pictures.button.add"));
    private final JButton insertButton = new JButton(JSeshMessages.getString("pictures.button.insert"));
    private final JButton replaceButton = new JButton(JSeshMessages.getString("pictures.button.replace"));
    private final JButton editButton = new JButton(JSeshMessages.getString("pictures.button.edit"));
    private final JButton removeButton = new JButton(JSeshMessages.getString("pictures.button.remove"));
    private final JButton exportButton = new JButton(JSeshMessages.getString("pictures.button.export"));
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING));

    private final transient ObservableEventListener<EmbeddedPictureListChangedEvent> listener = e -> SwingUtilities
            .invokeLater(this::reload);

    /// @param pictures  the pictures of the document.
    /// @param text      the text of the document, to count the uses of a
    ///                  picture before removing it.
    /// @param inserter  inserts a picture in the text, from its code. It's up
    ///                  to the caller to close the window first, if needed.
    /// @param directory the directory file dialogs start from, or `null`.
    public PicturesPanel(EmbeddedPictureList pictures, HieroglyphicText text, Consumer<String> inserter,
            File directory) {
        super(new BorderLayout(4, 4));
        this.pictures = pictures;
        this.text = text;
        this.inserter = inserter;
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

    /// Adds a button after the others (e.g. "Close" in [PicturesDialog]).
    ///
    /// @param button the button.
    public void addButton(JButton button) {
        buttons.add(button);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        reload();
        pictures.addListener(listener);
    }

    @Override
    public void removeNotify() {
        pictures.removeListener(listener);
        super.removeNotify();
    }

    private void buildContent() {
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setVisibleRowCount(5);
        list.setCellRenderer(new PictureRenderer());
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
        replaceButton.addActionListener(e -> replace());
        editButton.addActionListener(e -> edit());
        removeButton.addActionListener(e -> remove());
        exportButton.addActionListener(e -> export());

        buttons.add(addButton);
        buttons.add(insertButton);
        buttons.add(replaceButton);
        buttons.add(editButton);
        buttons.add(removeButton);
        buttons.add(exportButton);

        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(520, 300));
        add(scroll, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    private void reload() {
        String selected = list.getSelectedValue() == null ? null : list.getSelectedValue().code();
        model.clear();
        for (EmbeddedPicture p : pictures.asList()) {
            model.addElement(p);
            if (p.code().equals(selected)) {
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
        replaceButton.setEnabled(hasSelection);
        editButton.setEnabled(hasSelection);
        removeButton.setEnabled(hasSelection);
        exportButton.setEnabled(!pictures.isEmpty());
    }

    /// The window of the panel, as parent of the dialogs it opens.
    private Component owner() {
        Component window = SwingUtilities.getWindowAncestor(this);
        return window == null ? this : window;
    }

    private void add() {
        PictureOperations.addFromSvgFile(owner(), pictures, directory).ifPresent(p -> {
            reload();
            list.setSelectedValue(p, true);
        });
    }

    private void insert() {
        EmbeddedPicture p = list.getSelectedValue();
        if (p != null) {
            inserter.accept(p.code());
        }
    }

    private void replace() {
        EmbeddedPicture p = list.getSelectedValue();
        if (p != null) {
            PictureOperations.replaceSvg(owner(), pictures, p.code(), directory);
            reload();
        }
    }

    private void edit() {
        EmbeddedPicture p = list.getSelectedValue();
        if (p != null) {
            PictureOperations.editDescription(owner(), pictures, p.code());
            reload();
        }
    }

    private void remove() {
        EmbeddedPicture p = list.getSelectedValue();
        if (p != null) {
            PictureOperations.remove(owner(), pictures, text, p.code());
            reload();
        }
    }

    private void export() {
        PictureOperations.exportSvgFiles(owner(), pictures, directory).ifPresent(f -> directory = f);
    }

    /// One line per picture: a thumbnail, its code, the number of uses and
    /// the description.
    private final class PictureRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> l, Object value, int index, boolean isSelected,
                boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(l, value, index, isSelected, cellHasFocus);
            EmbeddedPicture p = (EmbeddedPicture) value;
            int uses = PictureOperations.countUses(text, p.code());
            StringBuilder b = new StringBuilder("<html><b>").append(p.code()).append("</b> — ")
                    .append(JSeshMessages.format("pictures.uses", Integer.toString(uses)));
            if (!p.description().isEmpty()) {
                b.append("<br>").append(escape(p.description()));
            }
            label.setText(b.append("</html>").toString());
            label.setIcon(thumbnails.computeIfAbsent(p, q -> PictureOperations.thumbnail(q, THUMBNAIL_SIZE)));
            label.setIconTextGap(12);
            return label;
        }
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }
}
